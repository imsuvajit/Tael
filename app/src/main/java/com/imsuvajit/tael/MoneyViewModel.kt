package com.imsuvajit.tael

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.imsuvajit.tael.data.BackupImporter
import com.imsuvajit.tael.data.BudgetEntity
import com.imsuvajit.tael.data.CategoryEntity
import com.imsuvajit.tael.data.ImportFormat
import com.imsuvajit.tael.data.LoanDirection
import com.imsuvajit.tael.data.LoanEntity
import com.imsuvajit.tael.data.LoanPaymentEntity
import com.imsuvajit.tael.data.MediaManager
import com.imsuvajit.tael.data.MoneyDatabase
import com.imsuvajit.tael.data.RecurringFrequency
import com.imsuvajit.tael.data.RecurringProcessor
import com.imsuvajit.tael.data.RecurringRuleEntity
import com.imsuvajit.tael.data.TagEntity
import com.imsuvajit.tael.data.TransactionEntity
import com.imsuvajit.tael.data.TransactionTagCrossRef
import com.imsuvajit.tael.data.TransactionTypes
import com.imsuvajit.tael.sync.CloudBackupEntry
import com.imsuvajit.tael.sync.CloudBackupManager
import com.imsuvajit.tael.sync.CloudCrypto
import com.imsuvajit.tael.sync.SyncConfig
import com.imsuvajit.tael.sync.SyncConfigStore
import com.imsuvajit.tael.sync.SyncManager
import com.imsuvajit.tael.sync.SyncProviderType
import com.imsuvajit.tael.sync.SyncScheduler
import com.imsuvajit.tael.sync.SyncStatusInfo
import com.imsuvajit.tael.ui.AppDarkMode
import com.imsuvajit.tael.ui.AppThemePreset
import com.imsuvajit.tael.ui.ThemeSettings
import com.imsuvajit.tael.widget.QuickAddWidgetProvider
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MoneyViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val MAX_IMPORT_BYTES = 25L * 1024L * 1024L // 25 MB safety cap
    }

    private val db = MoneyDatabase.getInstance(application)
    private val dao = db.moneyDao()
    private val prefs = application.getSharedPreferences("tael_prefs", Context.MODE_PRIVATE)

    private val initialOnboardingCompleted: Boolean = run {
        if (prefs.contains("onboarding_completed")) {
            prefs.getBoolean("onboarding_completed", false)
        } else {
            val isExistingUser = prefs.getBoolean("defaults_seeded", false)
            prefs.edit().putBoolean("onboarding_completed", isExistingUser).apply()
            isExistingUser
        }
    }
    private val _onboardingCompleted = MutableStateFlow(initialOnboardingCompleted)
    val onboardingCompleted: StateFlow<Boolean> = _onboardingCompleted.asStateFlow()

    private val initialCurrencySymbol = prefs.getString("currency_symbol", "₹") ?: "₹"
    private val currencyFlow = MutableStateFlow(initialCurrencySymbol)
    private val currencyCodeFlow = MutableStateFlow(
        prefs.getString("currency_code", inferCurrencyCode(initialCurrencySymbol))
            ?: inferCurrencyCode(initialCurrencySymbol)
    )
    private val privacyFlow = MutableStateFlow(prefs.getBoolean("privacy_mode", false))
    private val appLockFlow = MutableStateFlow(prefs.getBoolean("app_lock_enabled", false))
    private val themeFlow = MutableStateFlow(loadThemeSettings())
    private val formConfigFlow = MutableStateFlow(loadFormConfig())
    private val dateZoneFlow = MutableStateFlow(
        DateZoneContext(today = LocalDate.now(), zone = ZoneId.systemDefault())
    )

    private val syncStore = SyncConfigStore(application)
    val syncConfig = MutableStateFlow(SyncConfig())
    val syncStatus = MutableStateFlow(SyncStatusInfo())
    val isSyncing = MutableStateFlow(false)
    val isBackingUp = MutableStateFlow(false)
    @Volatile private var hasUserSavedSyncConfig = false
    private var debouncedSyncJob: Job? = null

    private val coreDbFlow = combine(
        dao.observeActiveCategories(),
        dao.observeActiveTransactions(),
        dao.observeActiveTags(),
        dao.observeActiveTransactionTags(),
        dao.observeActiveBudgets()
    ) { categories, transactions, tags, crossRefs, budgets ->
        CoreDbSnapshot(categories, transactions, tags, crossRefs, budgets)
    }

    private val loansDbFlow = combine(
        dao.observeActiveLoans(),
        dao.observeActiveLoanPayments()
    ) { loans, payments ->
        LoansDbSnapshot(loans, payments)
    }

    private val displayPrefsFlow = combine(
        currencyFlow,
        currencyCodeFlow,
        privacyFlow,
        appLockFlow,
        themeFlow
    ) { symbol, code, privacy, lock, theme ->
        DisplayPrefsSnapshot(symbol, code, privacy, lock, theme)
    }

    private val hydratedLedgerFlow = combine(
        coreDbFlow,
        dateZoneFlow,
        dao.observeActiveRecurringRules(),
        loansDbFlow
    ) { core, dateZone, recurringRules, loansDb ->
        hydrateLedgerSnapshot(core, dateZone, recurringRules, loansDb)
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<MoneyUiState> = combine(
        hydratedLedgerFlow,
        displayPrefsFlow,
        formConfigFlow
    ) { ledger, display, formConfig ->
        MoneyUiState(
            categories = ledger.categories,
            tags = ledger.tags,
            transactions = ledger.transactions,
            budgets = ledger.budgets,
            recurringRules = ledger.recurringRules,
            loans = ledger.loans,
            recentCategoryIds = ledger.recentCategoryIds,
            frequentCategoryIds = ledger.frequentCategoryIds,
            frequentTagIds = ledger.frequentTagIds,
            frequentNotes = ledger.frequentNotes,
            currencySymbol = display.currencySymbol,
            currencyCode = display.currencyCode,
            privacyMode = display.privacyMode,
            appLockEnabled = display.appLockEnabled,
            themeSettings = display.themeSettings,
            formConfig = formConfig,
            currentDate = ledger.currentDate
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MoneyUiState(
            currencySymbol = currencyFlow.value,
            currencyCode = currencyCodeFlow.value,
            privacyMode = privacyFlow.value,
            appLockEnabled = appLockFlow.value,
            themeSettings = themeFlow.value,
            formConfig = formConfigFlow.value,
            currentDate = dateZoneFlow.value.today
        )
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val loadedConfig = syncStore.loadConfig()
            val loadedStatus = syncStore.loadStatus()
            if (!hasUserSavedSyncConfig) {
                syncConfig.value = loadedConfig
                syncStatus.value = loadedStatus
            }

            if (!prefs.getBoolean("defaults_seeded", false)) {
                db.seedDefaultsIfEmpty()
                prefs.edit().putBoolean("defaults_seeded", true).apply()
            }

            // Let Overview finish its initial Room queries before running background maintenance
            delay(1_000L)
            val postedAny = processDueAutoPostRules()
            QuickAddWidgetProvider.requestRefresh(getApplication())

            val cfg = syncConfig.value
            if (cfg.provider != SyncProviderType.NONE && cfg.syncOnLaunch) {
                withContext(Dispatchers.Main) {
                    triggerManualSync()
                }
            } else if (postedAny) {
                withContext(Dispatchers.Main) {
                    scheduleSyncAfterChange()
                }
            }
        }
    }

    fun completeOnboarding() {
        prefs.edit().putBoolean("onboarding_completed", true).apply()
        _onboardingCompleted.value = true
    }

    fun refreshTodayDate() {
        val nowZone = ZoneId.systemDefault()
        val nowDate = LocalDate.now(nowZone)
        val current = dateZoneFlow.value
        if (nowDate != current.today || nowZone != current.zone) {
            dateZoneFlow.value = DateZoneContext(today = nowDate, zone = nowZone)
            viewModelScope.launch(Dispatchers.IO) {
                val postedAny = processDueAutoPostRules()
                QuickAddWidgetProvider.requestRefresh(getApplication())
                if (postedAny) {
                    withContext(Dispatchers.Main) {
                        scheduleSyncAfterChange()
                    }
                }
            }
        }
    }

    private fun inferCurrencyCode(symbol: String): String = when (symbol) {
        "₹" -> "INR"
        "$" -> "USD"
        "€" -> "EUR"
        "£" -> "GBP"
        "¥" -> "JPY"
        else -> "CUSTOM"
    }

    private fun loadThemeSettings(): ThemeSettings {
        val presetName = prefs.getString("theme_preset", AppThemePreset.EMERALD.name) ?: AppThemePreset.EMERALD.name
        val darkName = prefs.getString("theme_dark_mode", AppDarkMode.SYSTEM.name) ?: AppDarkMode.SYSTEM.name
        return ThemeSettings(
            preset = runCatching { AppThemePreset.valueOf(presetName) }.getOrDefault(AppThemePreset.EMERALD),
            darkMode = runCatching { AppDarkMode.valueOf(darkName) }.getOrDefault(AppDarkMode.SYSTEM),
            amoledBlack = prefs.getBoolean("theme_amoled", false),
            liquidGlass = prefs.getBoolean("theme_liquid_glass", false)
        )
    }

    private fun loadFormConfig(): TransactionFormConfig {
        val savedOrder = prefs.getString("tx_form_order", null)
            ?.split(",")
            ?.mapNotNull { name -> runCatching { TransactionFormField.valueOf(name) }.getOrNull() }
            .orEmpty()
        val fullOrder = (savedOrder + TransactionFormField.entries).distinct()

        val savedHidden = prefs.getString("tx_form_hidden", null)
            ?.split(",")
            ?.mapNotNull { name -> runCatching { TransactionFormField.valueOf(name) }.getOrNull() }
            ?.filterNot { it.isRequired }
            ?.toSet()
            ?: emptySet()

        return TransactionFormConfig(order = fullOrder, hidden = savedHidden)
    }

    private fun saveFormConfig(config: TransactionFormConfig) {
        val sanitizedOrder = (config.order + TransactionFormField.entries).distinct()
        val sanitizedHidden = config.hidden.filterNot { it.isRequired }.toSet()
        val clean = TransactionFormConfig(order = sanitizedOrder, hidden = sanitizedHidden)
        prefs.edit()
            .putString("tx_form_order", clean.order.joinToString(",") { it.name })
            .putString("tx_form_hidden", clean.hidden.joinToString(",") { it.name })
            .apply()
        formConfigFlow.value = clean
    }

    fun moveFormField(field: TransactionFormField, moveUp: Boolean) {
        val current = formConfigFlow.value
        val list = current.order.toMutableList()
        val idx = list.indexOf(field)
        val swapIdx = if (moveUp) idx - 1 else idx + 1
        if (idx < 0 || swapIdx !in list.indices) return
        val tmp = list[idx]
        list[idx] = list[swapIdx]
        list[swapIdx] = tmp
        saveFormConfig(current.copy(order = list))
    }

    fun setFormFieldVisible(field: TransactionFormField, visible: Boolean) {
        if (field.isRequired) return
        val current = formConfigFlow.value
        val nextHidden = if (visible) current.hidden - field else current.hidden + field
        saveFormConfig(current.copy(hidden = nextHidden))
    }

    fun resetFormConfig() {
        saveFormConfig(TransactionFormConfig())
    }

    fun updateThemeSettings(updated: ThemeSettings) {
        prefs.edit()
            .putString("theme_preset", updated.preset.name)
            .putString("theme_dark_mode", updated.darkMode.name)
            .putBoolean("theme_amoled", updated.amoledBlack)
            .putBoolean("theme_liquid_glass", updated.liquidGlass)
            .apply()
        themeFlow.value = updated
    }

    fun setCurrency(symbol: String, code: String) {
        val cleanedSymbol = symbol.trim().take(4).ifEmpty { "₹" }
        val cleanedCode = code.trim().ifEmpty { inferCurrencyCode(cleanedSymbol) }
        prefs.edit()
            .putString("currency_symbol", cleanedSymbol)
            .putString("currency_code", cleanedCode)
            .apply()
        currencyFlow.value = cleanedSymbol
        currencyCodeFlow.value = cleanedCode
        QuickAddWidgetProvider.requestRefresh(getApplication())
    }

    fun setPrivacyMode(enabled: Boolean) {
        prefs.edit().putBoolean("privacy_mode", enabled).apply()
        privacyFlow.value = enabled
        QuickAddWidgetProvider.requestRefresh(getApplication())
    }

    fun setAppLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("app_lock_enabled", enabled).apply()
        appLockFlow.value = enabled
    }

    fun saveSyncConfig(config: SyncConfig) {
        hasUserSavedSyncConfig = true
        val res = syncStore.saveConfig(config)
        if (res.isSuccess) {
            val persisted = syncStore.loadConfig()
            val effective = if (persisted.credentialReadError == null) {
                persisted
            } else {
                config.copy(credentialReadError = null)
            }
            syncConfig.value = effective
            if (effective.provider == SyncProviderType.NONE || !effective.syncAfterSave) {
                debouncedSyncJob?.cancel()
            }
            CloudCrypto.clearKeyCache()
            SyncScheduler.applySchedule(getApplication(), effective)
        } else {
            syncStore.saveStatus(
                summary = "Failed to save sync settings",
                error = res.exceptionOrNull()?.message ?: "Android Keystore error"
            )
            syncStatus.value = syncStore.loadStatus()
        }
    }

    suspend fun testSyncConnection(config: SyncConfig): Result<String> =
        SyncManager.testConnection(config)

    fun triggerManualSync(onFinished: ((String) -> Unit)? = null) {
        if (syncConfig.value.provider == SyncProviderType.NONE) {
            onFinished?.invoke("Cloud Sync is off. Configure it in Settings.")
            return
        }
        if (!isSyncing.compareAndSet(false, true)) {
            onFinished?.invoke("Sync is already in progress.")
            return
        }
        viewModelScope.launch {
            var message: String? = null
            try {
                val res = SyncManager.syncNow(getApplication())
                syncStatus.value = syncStore.loadStatus()
                QuickAddWidgetProvider.requestRefresh(getApplication())
                message = res.getOrElse { it.message ?: "Sync failed" }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                syncStatus.value = syncStore.loadStatus()
                message = e.message ?: "Sync failed"
            } finally {
                isSyncing.value = false
            }
            message?.let { onFinished?.invoke(it) }
        }
    }

    fun triggerCloudBackup() {
        if (!isBackingUp.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                CloudBackupManager.createCloudBackup(getApplication())
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Error details are recorded in SyncConfigStore by CloudBackupManager
            } finally {
                syncStatus.value = syncStore.loadStatus()
                isBackingUp.value = false
            }
        }
    }

    suspend fun listCloudBackups(): Result<List<CloudBackupEntry>> =
        CloudBackupManager.listCloudBackups(getApplication())

    suspend fun restoreCloudBackup(entry: CloudBackupEntry): Result<String> {
        val res = CloudBackupManager.restoreCloudBackup(getApplication(), entry)
        syncStatus.value = syncStore.loadStatus()
        if (res.isSuccess) {
            QuickAddWidgetProvider.requestRefresh(getApplication())
            withContext(Dispatchers.Main) { scheduleSyncAfterChange() }
        }
        return res
    }

    private fun scheduleSyncAfterChange() {
        val cfg = syncConfig.value
        if (cfg.provider == SyncProviderType.NONE || !cfg.syncAfterSave) return
        debouncedSyncJob?.cancel()
        debouncedSyncJob = viewModelScope.launch {
            delay(2_500L)
            triggerManualSync()
        }
    }

    private fun openTruncatingOutputStream(uri: Uri) =
        getApplication<Application>().contentResolver.let { resolver ->
            runCatching { resolver.openOutputStream(uri, "wt") }.getOrNull()
                ?: resolver.openOutputStream(uri)
        }

    suspend fun exportBackupToUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val json = BackupImporter.exportJson(getApplication())
            openTruncatingOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: throw IllegalStateException("Could not open file for writing.")
            "JSON backup exported successfully."
        }
    }

    suspend fun exportFilteredCsvToUri(uri: Uri, items: List<TransactionItem>): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val csv = BackupImporter.exportTransactionsCsv(items, currencyFlow.value)
            openTruncatingOutputStream(uri)?.use { out ->
                out.write(csv.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: throw IllegalStateException("Could not open file for writing.")
            "Exported ${items.size} transactions to CSV."
        }
    }

    suspend fun importFromUri(uri: Uri, format: ImportFormat): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0L
                while (true) {
                    val read = input.read(buf)
                    if (read < 0) break
                    if (read == 0) continue
                    total += read
                    if (total > MAX_IMPORT_BYTES) {
                        throw IllegalArgumentException("Selected file is too large to import (max 25 MB).")
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            } ?: throw IllegalStateException("Could not read selected file.")

            val text = String(bytes, Charsets.UTF_8).removePrefix("\uFEFF")
            val result = when (format) {
                ImportFormat.TAEL_JSON -> BackupImporter.importJson(getApplication(), text)
                ImportFormat.CASHEW_CSV, ImportFormat.EXPENSE_MANAGER_CSV ->
                    BackupImporter.importCsv(getApplication(), text, format)
            }
            val msg = result.getOrThrow()
            QuickAddWidgetProvider.requestRefresh(getApplication())
            withContext(Dispatchers.Main) { scheduleSyncAfterChange() }
            msg
        }
    }

    fun saveTransaction(
        existingId: String?,
        amountMinor: Long,
        type: String,
        categoryId: String,
        note: String?,
        timestamp: Long,
        tagIds: List<String>,
        receiptFilename: String? = null
    ) {
        if (amountMinor <= 0L) return
        val safeType = if (type == TransactionTypes.INCOME) {
            TransactionTypes.INCOME
        } else {
            TransactionTypes.EXPENSE
        }
        val cleanReceipt = MediaManager.sanitizeFilename(receiptFilename)
        val cleanTagIds = tagIds.filter { it.isNotBlank() }.distinct()
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val id = existingId ?: UUID.randomUUID().toString()
            db.withTransaction {
                dao.upsertTransaction(
                    TransactionEntity(
                        id = id,
                        amountMinor = amountMinor,
                        type = safeType,
                        categoryId = categoryId,
                        note = note?.trim()?.takeIf { it.isNotEmpty() },
                        receiptFilename = cleanReceipt,
                        timestamp = timestamp,
                        updatedAt = now,
                        isDeleted = false
                    )
                )
                dao.replaceTransactionTags(id, cleanTagIds, now)
            }
            QuickAddWidgetProvider.requestRefresh(getApplication())
            withContext(Dispatchers.Main) { scheduleSyncAfterChange() }
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            db.withTransaction {
                dao.softDeleteTransaction(id, now)
                dao.softDeleteRefsByTransaction(id, now)
            }
            QuickAddWidgetProvider.requestRefresh(getApplication())
            withContext(Dispatchers.Main) { scheduleSyncAfterChange() }
        }
    }

    fun deleteTransactions(ids: Set<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            db.withTransaction {
                ids.chunked(400).forEach { chunk ->
                    dao.softDeleteTransactionsByIds(chunk, now)
                    dao.softDeleteRefsByTransactions(chunk, now)
                }
            }
            QuickAddWidgetProvider.requestRefresh(getApplication())
            withContext(Dispatchers.Main) { scheduleSyncAfterChange() }
        }
    }

    fun bulkEditTransactions(
        ids: Set<String>,
        newType: String?,
        newCategoryId: String?,
        addTagIds: Set<String>,
        removeTagIds: Set<String>
    ) {
        if (ids.isEmpty()) return
        val safeNewType = newType?.takeIf {
            it == TransactionTypes.EXPENSE || it == TransactionTypes.INCOME
        }
        val safeNewCategoryId = newCategoryId?.takeIf { it.isNotBlank() }
        val effectiveAddTags = (addTagIds - removeTagIds).filterTo(HashSet()) { it.isNotBlank() }
        val effectiveRemoveTags = removeTagIds.filterTo(HashSet()) { it.isNotBlank() }
        if (safeNewType == null && safeNewCategoryId == null && effectiveAddTags.isEmpty() && effectiveRemoveTags.isEmpty()) return

        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            var changed = false
            db.withTransaction {
                val targets = ids.chunked(400).flatMap { chunk ->
                    dao.getActiveTransactionsByIds(chunk)
                }
                if (targets.isEmpty()) return@withTransaction

                if (safeNewType != null || safeNewCategoryId != null) {
                    val updatedTxs = targets.map { tx ->
                        tx.copy(
                            type = safeNewType ?: tx.type,
                            categoryId = safeNewCategoryId ?: tx.categoryId,
                            updatedAt = now
                        )
                    }
                    dao.upsertTransactions(updatedTxs)
                    changed = true
                }

                if (effectiveAddTags.isNotEmpty() || effectiveRemoveTags.isNotEmpty()) {
                    val activeIds = targets.map { it.id }
                    val refsToUpsert = mutableListOf<TransactionTagCrossRef>()

                    if (effectiveAddTags.isNotEmpty()) {
                        activeIds.forEach { txId ->
                            effectiveAddTags.forEach { tagId ->
                                refsToUpsert.add(
                                    TransactionTagCrossRef(
                                        transactionId = txId,
                                        tagId = tagId,
                                        updatedAt = now,
                                        isDeleted = false
                                    )
                                )
                            }
                        }
                    }

                    if (effectiveRemoveTags.isNotEmpty()) {
                        val removeList = effectiveRemoveTags.toList()
                        val txChunkSize = (900 - removeList.size).coerceAtLeast(1)
                        val existingRefs = if (removeList.size >= 900) {
                            removeList.chunked(400).flatMap { tagChunk ->
                                activeIds.chunked(400).flatMap { txChunk ->
                                    dao.getActiveTransactionTagsFor(txChunk, tagChunk)
                                }
                            }
                        } else {
                            activeIds.chunked(txChunkSize).flatMap { txChunk ->
                                dao.getActiveTransactionTagsFor(txChunk, removeList)
                            }
                        }
                        existingRefs.forEach { ref ->
                            refsToUpsert.add(ref.copy(updatedAt = now, isDeleted = true))
                        }
                    }

                    if (refsToUpsert.isNotEmpty()) {
                        dao.upsertTransactionTags(refsToUpsert)
                        changed = true
                    }
                }
            }

            if (changed) {
                QuickAddWidgetProvider.requestRefresh(getApplication())
                withContext(Dispatchers.Main) { scheduleSyncAfterChange() }
            }
        }
    }

    fun saveBudget(existingId: String?, categoryId: String?, limitMinor: Long) {
        if (limitMinor <= 0L) return
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            db.withTransaction {
                val sameScope = dao.getActiveBudgets().firstOrNull { it.categoryId == categoryId }
                val resolvedId = existingId ?: sameScope?.id ?: UUID.randomUUID().toString()
                if (existingId != null && sameScope != null && sameScope.id != existingId) {
                    dao.softDeleteBudget(sameScope.id, now)
                }
                dao.upsertBudget(
                    BudgetEntity(
                        id = resolvedId,
                        categoryId = categoryId,
                        limitMinor = limitMinor,
                        updatedAt = now,
                        isDeleted = false
                    )
                )
            }
            withContext(Dispatchers.Main) { scheduleSyncAfterChange() }
        }
    }

    fun deleteBudget(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.softDeleteBudget(id, System.currentTimeMillis())
            withContext(Dispatchers.Main) { scheduleSyncAfterChange() }
        }
    }

    fun saveRecurringRule(
        existingId: String?,
        title: String,
        amountMinor: Long,
        type: String,
        categoryId: String,
        note: String?,
        frequency: String,
        nextDueDate: Long,
        autoPost: Boolean
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty() || amountMinor <= 0L || categoryId.isBlank()) return
        val safeType = if (type == TransactionTypes.INCOME) {
            TransactionTypes.INCOME
        } else {
            TransactionTypes.EXPENSE
        }
        val safeFreq = when (frequency) {
            RecurringFrequency.WEEKLY, RecurringFrequency.MONTHLY, RecurringFrequency.YEARLY -> frequency
            else -> RecurringFrequency.MONTHLY
        }
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertRecurringRule(
                RecurringRuleEntity(
                    id = existingId ?: UUID.randomUUID().toString(),
                    title = cleanTitle,
                    amountMinor = amountMinor,
                    type = safeType,
                    categoryId = categoryId,
                    note = note?.trim()?.takeIf { it.isNotEmpty() },
                    frequency = safeFreq,
                    nextDueDate = nextDueDate,
                    autoPost = autoPost,
                    updatedAt = System.currentTimeMillis(),
                    isDeleted = false
                )
            )
            if (autoPost) {
                processDueAutoPostRules()
            }
            QuickAddWidgetProvider.requestRefresh(getApplication())
            withContext(Dispatchers.Main) { scheduleSyncAfterChange() }
        }
    }

    fun logRecurringRuleNow(ruleId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val logged = RecurringProcessor.logRuleNow(db, ruleId)
            if (logged) {
                QuickAddWidgetProvider.requestRefresh(getApplication())
                withContext(Dispatchers.Main) { scheduleSyncAfterChange() }
            }
        }
    }

    fun skipRecurringRuleOnce(ruleId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val skipped = RecurringProcessor.skipRuleOnce(db, ruleId)
            if (skipped) {
                withContext(Dispatchers.Main) { scheduleSyncAfterChange() }
            }
        }
    }

    fun deleteRecurringRule(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.softDeleteRecurringRule(id, System.currentTimeMillis())
            withContext(Dispatchers.Main) { scheduleSyncAfterChange() }
        }
    }

    private suspend fun processDueAutoPostRules(): Boolean =
        RecurringProcessor.processDueAutoPostRules(db)

    fun saveLoan(
        existingId: String?,
        personName: String,
        direction: String,
        principalMinor: Long,
        timestamp: Long,
        dueDate: Long?,
        note: String?
    ) {
        val cleanPerson = personName.trim()
        if (cleanPerson.isEmpty() || principalMinor <= 0L) return
        val safeDirection = if (direction == LoanDirection.BORROWED) {
            LoanDirection.BORROWED
        } else {
            LoanDirection.LENT
        }
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertLoan(
                LoanEntity(
                    id = existingId ?: UUID.randomUUID().toString(),
                    personName = cleanPerson,
                    direction = safeDirection,
                    principalMinor = principalMinor,
                    timestamp = timestamp,
                    dueDate = dueDate,
                    note = note?.trim()?.takeIf { it.isNotEmpty() },
                    updatedAt = System.currentTimeMillis(),
                    isDeleted = false
                )
            )
            withContext(Dispatchers.Main) { scheduleSyncAfterChange() }
        }
    }

    fun deleteLoan(loanId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.softDeleteLoanWithPayments(loanId, System.currentTimeMillis())
            withContext(Dispatchers.Main) { scheduleSyncAfterChange() }
        }
    }

    fun addLoanPayment(
        loanId: String,
        amountMinor: Long,
        timestamp: Long,
        note: String?
    ) {
        if (loanId.isBlank() || amountMinor <= 0L) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertLoanPayment(
                LoanPaymentEntity(
                    id = UUID.randomUUID().toString(),
                    loanId = loanId,
                    amountMinor = amountMinor,
                    timestamp = timestamp,
                    note = note?.trim()?.takeIf { it.isNotEmpty() },
                    updatedAt = System.currentTimeMillis(),
                    isDeleted = false
                )
            )
            withContext(Dispatchers.Main) { scheduleSyncAfterChange() }
        }
    }

    fun deleteLoanPayment(paymentId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.softDeleteLoanPayment(paymentId, System.currentTimeMillis())
            withContext(Dispatchers.Main) { scheduleSyncAfterChange() }
        }
    }

    fun saveCategory(
        existingId: String?,
        name: String,
        parentId: String?,
        iconType: String,
        iconValue: String,
        colorArgb: Long?
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            db.withTransaction {
                val activeCats = dao.getActiveCategories()
                val existing = existingId?.let { id -> activeCats.firstOrNull { it.id == id } }
                val hasChildren = existingId != null && activeCats.any { it.parentId == existingId }

                val resolvedParentId = when {
                    parentId.isNullOrBlank() -> null
                    parentId == existingId -> null
                    hasChildren -> null
                    else -> {
                        val candidate = activeCats.firstOrNull { it.id == parentId }
                        when {
                            candidate == null -> null
                            candidate.parentId == null -> candidate.id
                            candidate.parentId != existingId -> candidate.parentId
                            else -> null
                        }
                    }
                }

                val siblings = activeCats.filter { it.parentId == resolvedParentId }
                val sortOrder = if (existing != null && existing.parentId == resolvedParentId) {
                    existing.sortOrder
                } else {
                    (siblings.maxOfOrNull { it.sortOrder } ?: -1) + 1
                }

                dao.upsertCategory(
                    CategoryEntity(
                        id = existingId ?: UUID.randomUUID().toString(),
                        name = trimmed,
                        parentId = resolvedParentId,
                        iconType = iconType,
                        iconValue = iconValue.ifBlank { "💰" },
                        colorArgb = colorArgb,
                        sortOrder = sortOrder,
                        updatedAt = System.currentTimeMillis(),
                        isDeleted = false
                    )
                )
            }
            withContext(Dispatchers.Main) { scheduleSyncAfterChange() }
        }
    }

    fun moveCategory(categoryId: String, moveUp: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            var moved = false
            db.withTransaction {
                val allActive = dao.getActiveCategories()
                val target = allActive.firstOrNull { it.id == categoryId } ?: return@withTransaction
                val siblings = allActive.filter { it.parentId == target.parentId }.toMutableList()
                val index = siblings.indexOfFirst { it.id == categoryId }
                val swapIndex = if (moveUp) index - 1 else index + 1
                if (index < 0 || swapIndex !in siblings.indices) return@withTransaction

                val temp = siblings[index]
                siblings[index] = siblings[swapIndex]
                siblings[swapIndex] = temp

                val now = System.currentTimeMillis()
                val reindexed = siblings.mapIndexed { idx, cat ->
                    cat.copy(sortOrder = idx, updatedAt = now)
                }
                dao.upsertCategories(reindexed)
                moved = true
            }
            if (moved) {
                withContext(Dispatchers.Main) { scheduleSyncAfterChange() }
            }
        }
    }

    fun mergeCategory(sourceId: String, targetId: String) {
        if (sourceId == targetId) return
        viewModelScope.launch(Dispatchers.IO) {
            var merged = false
            db.withTransaction {
                val allActive = dao.getActiveCategories()
                if (allActive.none { it.id == sourceId }) return@withTransaction
                val target = allActive.firstOrNull { it.id == targetId } ?: return@withTransaction
                if (target.parentId == sourceId) return@withTransaction
                val reparentTarget = target.parentId ?: target.id
                dao.mergeCategoryInto(
                    sourceId = sourceId,
                    targetId = targetId,
                    reparentTargetId = reparentTarget,
                    now = System.currentTimeMillis()
                )
                merged = true
            }
            if (merged) {
                withContext(Dispatchers.Main) { scheduleSyncAfterChange() }
            }
        }
    }

    fun deleteCategory(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.softDeleteCategoryTree(id, System.currentTimeMillis())
            withContext(Dispatchers.Main) { scheduleSyncAfterChange() }
        }
    }

    fun createTag(name: String, onCreated: ((String) -> Unit)? = null) {
        val trimmed = name.trim().trimStart('#').trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            var createdNew = false
            val tagId = db.withTransaction {
                val existing = dao.getActiveTags().firstOrNull { it.name.equals(trimmed, ignoreCase = true) }
                if (existing != null) {
                    existing.id
                } else {
                    createdNew = true
                    val id = UUID.randomUUID().toString()
                    dao.upsertTag(
                        TagEntity(
                            id = id,
                            name = trimmed,
                            updatedAt = System.currentTimeMillis(),
                            isDeleted = false
                        )
                    )
                    id
                }
            }
            withContext(Dispatchers.Main) {
                onCreated?.invoke(tagId)
                if (createdNew) scheduleSyncAfterChange()
            }
        }
    }

    fun deleteTag(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            db.withTransaction {
                dao.softDeleteTag(id, now)
                dao.softDeleteRefsByTag(id, now)
            }
            withContext(Dispatchers.Main) { scheduleSyncAfterChange() }
        }
    }

    suspend fun importCustomIcon(uri: Uri): String? =
        MediaManager.importCustomIcon(getApplication(), uri)

    suspend fun importReceiptImage(uri: Uri): String? =
        MediaManager.importReceiptImage(getApplication(), uri)

    fun deleteLocalReceiptFile(filename: String) {
        if (MediaManager.sanitizeFilename(filename) == null) return
        viewModelScope.launch(Dispatchers.IO) {
            MediaManager.deleteLocalReceiptFile(getApplication(), filename)
        }
    }
}
