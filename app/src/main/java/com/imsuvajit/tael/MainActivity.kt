package com.imsuvajit.tael

import android.app.KeyguardManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.SystemClock
import android.text.format.DateFormat
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.imsuvajit.tael.data.CategoryEntity
import com.imsuvajit.tael.data.ImportFormat
import com.imsuvajit.tael.data.TransactionTypes
import com.imsuvajit.tael.sync.CloudBackupEntry
import com.imsuvajit.tael.sync.CloudCrypto
import com.imsuvajit.tael.sync.SyncConfig
import com.imsuvajit.tael.sync.SyncProviderType
import com.imsuvajit.tael.sync.SyncStatusInfo
import com.imsuvajit.tael.ui.AppDarkMode
import com.imsuvajit.tael.ui.AppPillTextField
import com.imsuvajit.tael.ui.AppThemePreset
import com.imsuvajit.tael.ui.BitmapMemoryCache
import com.imsuvajit.tael.ui.BudgetEditorDialog
import com.imsuvajit.tael.ui.BulkEditTransactionsDialog
import com.imsuvajit.tael.ui.CategoryAvatar
import com.imsuvajit.tael.ui.CategoryEditorDialog
import com.imsuvajit.tael.ui.CategoryPickerDialog
import com.imsuvajit.tael.ui.ChartsTab
import com.imsuvajit.tael.ui.CurrencyPickerDialog
import com.imsuvajit.tael.ui.CurrencyRegistry
import com.imsuvajit.tael.ui.DateFilterDialog
import com.imsuvajit.tael.ui.FilterFunnelIcon
import com.imsuvajit.tael.ui.HistoryDateMode
import com.imsuvajit.tael.ui.HistoryFilterSheet
import com.imsuvajit.tael.ui.LoanDetailDialog
import com.imsuvajit.tael.ui.LoanEditorDialog
import com.imsuvajit.tael.ui.LoanRepaymentDialog
import com.imsuvajit.tael.ui.LoansListDialog
import com.imsuvajit.tael.ui.LoansOverviewCard
import com.imsuvajit.tael.ui.LocalMoneyColors
import com.imsuvajit.tael.ui.TaelTheme
import com.imsuvajit.tael.ui.PrivacyEyeIcon
import com.imsuvajit.tael.ui.ReceiptViewerDialog
import com.imsuvajit.tael.ui.RecurringRuleEditorDialog
import com.imsuvajit.tael.ui.SyncSettingsCard
import com.imsuvajit.tael.ui.ThemeSettings
import com.imsuvajit.tael.ui.TransactionDetailsDialog
import com.imsuvajit.tael.ui.TransactionEditorDialog
import com.imsuvajit.tael.ui.WelcomeScreen
import com.imsuvajit.tael.ui.formatCompactDate
import com.imsuvajit.tael.ui.formatDisplayMoney
import com.imsuvajit.tael.ui.formatMoney
import com.imsuvajit.tael.ui.formatShortDate
import com.imsuvajit.tael.ui.formatShortTime
import com.imsuvajit.tael.ui.formatUtcFullDate
import com.imsuvajit.tael.ui.utcDateMillisToLocalRange
import com.imsuvajit.tael.widget.QuickAddWidgetProvider
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

private fun dayHeaderFormatter(locale: Locale): DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale)

private fun overviewSubtitleFormatter(locale: Locale): DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, d MMM yyyy", locale)

private val StringSetSaver: Saver<Set<String>, Any> = listSaver(
    save = { it.toList() },
    restore = { it.toSet() }
)

@Immutable
private data class DayGroup(
    val date: LocalDate,
    val headerText: String,
    val dayNetMinor: Long,
    val items: List<TransactionItem>
)

private fun formatPillMoney(
    amountMinor: Long,
    currency: String,
    privacyMode: Boolean
): String {
    if (privacyMode) return "${currency}••••"
    val full = formatMoney(amountMinor, currency)
    return if (amountMinor % 100L == 0L && full.endsWith(".00")) {
        full.dropLast(3)
    } else {
        full
    }
}

class MainActivity : ComponentActivity() {

    companion object {
        private const val KEY_PROCESS_TOKEN = "app_lock_process_token"
        private const val KEY_IS_APP_LOCKED = "app_lock_is_locked"
        private const val KEY_IS_LEGACY_AUTH_ACTIVE = "app_lock_legacy_auth_active"
        private const val KEY_EXTERNAL_PICKER_ELAPSED = "app_lock_external_picker_elapsed"
        private const val EXTERNAL_PICKER_GRACE_MS = 120_000L // 2 minutes
        private const val EXTERNAL_PICKER_LAUNCH_WINDOW_MS = 5_000L
        private const val MAX_CRASH_LOG_CHARS = 16_000
        private val PROCESS_TOKEN: String = UUID.randomUUID().toString()
        @Volatile
        private var crashHandlerInstalled = false
    }

    private var pendingQuickAddType by mutableStateOf<String?>(null)
    private var isAppLocked by mutableStateOf(false)
    private var lockErrorText by mutableStateOf<String?>(null)
    private var resumeSignal by mutableIntStateOf(0)

    private var backgroundedAtElapsed = 0L
    private var externalPickerLaunchedAtElapsed = 0L
    private var currentPrivacyMode = false
    private var isAuthPromptActive = false
    private var isLegacyAuthActive = false
    private var authCancellationSignal: CancellationSignal? = null

    private val legacyCredentialLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isAuthPromptActive = false
        isLegacyAuthActive = false
        backgroundedAtElapsed = 0L
        externalPickerLaunchedAtElapsed = 0L
        if (result.resultCode == RESULT_OK) {
            isAppLocked = false
            lockErrorText = null
            updateWindowSecurity()
        } else {
            lockErrorText = "Authentication cancelled. Tap Unlock to try again."
        }
    }

    private fun updateWindowSecurity() {
        val shouldSecure = isAppLocked || currentPrivacyMode || shouldRequireLock()
        if (shouldSecure) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val crashFile = File(filesDir, "last_crash.txt")
        if (!crashHandlerInstalled) {
            crashHandlerInstalled = true
            val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                runCatching {
                    val stack = throwable.stackTraceToString()
                    crashFile.writeText(
                        if (stack.length > MAX_CRASH_LOG_CHARS) {
                            stack.take(MAX_CRASH_LOG_CHARS) + "\n... (truncated)"
                        } else {
                            stack
                        }
                    )
                }
                previousHandler?.uncaughtException(thread, throwable)
            }
        }

        val pendingCrash = runCatching {
            crashFile.takeIf { it.exists() }?.bufferedReader()?.use { reader ->
                val buf = CharArray(MAX_CRASH_LOG_CHARS)
                val read = reader.read(buf)
                if (read <= 0) {
                    null
                } else {
                    val text = String(buf, 0, read)
                    if (reader.read() != -1) "$text\n... (truncated)" else text
                }
            }
        }.getOrNull()
        extractQuickAddIntent(intent, clearIfOther = false)

        val restoredToken = savedInstanceState?.getString(KEY_PROCESS_TOKEN)
        val isSameProcessConfigChange = savedInstanceState != null && restoredToken == PROCESS_TOKEN
        if (isSameProcessConfigChange) {
            isLegacyAuthActive = savedInstanceState.getBoolean(KEY_IS_LEGACY_AUTH_ACTIVE, false)
            isAuthPromptActive = isLegacyAuthActive
            externalPickerLaunchedAtElapsed = savedInstanceState.getLong(KEY_EXTERNAL_PICKER_ELAPSED, 0L)
        }
        if (shouldRequireLock()) {
            isAppLocked = if (isSameProcessConfigChange) {
                savedInstanceState.getBoolean(KEY_IS_APP_LOCKED, true)
            } else {
                true
            }
        }

        currentPrivacyMode = getSharedPreferences("tael_prefs", MODE_PRIVATE)
            .getBoolean("privacy_mode", false)
        updateWindowSecurity()

        enableEdgeToEdge()
        setContent {
            val vm: MoneyViewModel = viewModel()
            val uiState by vm.uiState.collectAsState()
            val onboardingCompleted by vm.onboardingCompleted.collectAsState()
            val deviceSecure = remember(resumeSignal) { isDeviceSecure() }

            LaunchedEffect(resumeSignal) {
                if (resumeSignal > 0) {
                    vm.refreshTodayDate()
                }
            }

            TaelTheme(settings = uiState.themeSettings) {
                var crashLog by remember { mutableStateOf(pendingCrash) }

                LaunchedEffect(isAppLocked, uiState.privacyMode) {
                    currentPrivacyMode = uiState.privacyMode
                    updateWindowSecurity()
                }

                LaunchedEffect(isAppLocked) {
                    if (isAppLocked && !isAuthPromptActive) {
                        requestDeviceUnlock()
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    if (!onboardingCompleted) {
                        val syncConfig by vm.syncConfig.collectAsState()
                        val syncStatus by vm.syncStatus.collectAsState()
                        val isSyncing by vm.isSyncing.collectAsState()
                        val isBackingUp by vm.isBackingUp.collectAsState()

                        WelcomeScreen(
                            currencySymbol = uiState.currencySymbol,
                            currencyCode = uiState.currencyCode,
                            themeSettings = uiState.themeSettings,
                            isCloudConfigured = syncConfig.provider != SyncProviderType.NONE,
                            isCloudBusy = isSyncing || isBackingUp,
                            onCurrencyChange = { symbol, code -> vm.setCurrency(symbol, code) },
                            onThemeChange = { vm.updateThemeSettings(it) },
                            onLaunchingExternalPicker = {
                                externalPickerLaunchedAtElapsed = SystemClock.elapsedRealtime()
                            },
                            onImportBackup = { uri, format -> vm.importFromUri(uri, format) },
                            cloudSyncContent = {
                                SyncSettingsCard(
                                    config = syncConfig,
                                    status = syncStatus,
                                    isSyncing = isSyncing,
                                    isBackingUp = isBackingUp,
                                    onSyncNow = { vm.triggerManualSync() },
                                    onBackupNow = { vm.triggerCloudBackup() },
                                    onListBackups = { vm.listCloudBackups() },
                                    onRestoreBackup = { vm.restoreCloudBackup(it) },
                                    onSaveConfig = { vm.saveSyncConfig(it) },
                                    onTestConnection = { vm.testSyncConnection(it) }
                                )
                            },
                            onFinish = { vm.completeOnboarding() }
                        )
                    } else {
                        TaelApp(
                            vm = vm,
                            resumeSignal = resumeSignal,
                            quickAddType = if (isAppLocked) null else pendingQuickAddType,
                            onQuickAddConsumed = { pendingQuickAddType = null },
                            onLaunchingExternalPicker = {
                                externalPickerLaunchedAtElapsed = SystemClock.elapsedRealtime()
                            },
                            onAppLockChanged = { updateWindowSecurity() },
                            isDeviceSecure = deviceSecure
                        )
                    }

                    if (isAppLocked) {
                        AppLockOverlay(
                            errorText = lockErrorText,
                            onUnlockClick = { requestDeviceUnlock() }
                        )
                    }
                }

                if (!isAppLocked) {
                    crashLog?.let { log ->
                    val context = LocalContext.current
                    AlertDialog(
                        onDismissRequest = {
                            crashFile.delete()
                            crashLog = null
                        },
                        title = { Text("Previous Crash Log") },
                        text = {
                            Text(
                                text = log,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier
                                    .heightIn(max = 320.dp)
                                    .verticalScroll(rememberScrollState())
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                val clipboard = context.getSystemService(ClipboardManager::class.java)
                                clipboard?.setPrimaryClip(ClipData.newPlainText("Crash Log", log))
                                crashFile.delete()
                                crashLog = null
                            }) { Text("Copy & Dismiss") }
                        },
                        dismissButton = {
                            TextButton(onClick = {
                                crashFile.delete()
                                crashLog = null
                            }) { Text("Dismiss") }
                        }
                    )
                    }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_PROCESS_TOKEN, PROCESS_TOKEN)
        outState.putBoolean(KEY_IS_APP_LOCKED, isAppLocked)
        outState.putBoolean(KEY_IS_LEGACY_AUTH_ACTIVE, isLegacyAuthActive)
        outState.putLong(KEY_EXTERNAL_PICKER_ELAPSED, externalPickerLaunchedAtElapsed)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractQuickAddIntent(intent, clearIfOther = true)
    }

    override fun onStop() {
        super.onStop()
        val nowElapsed = SystemClock.elapsedRealtime()
        if (externalPickerLaunchedAtElapsed > 0L &&
            nowElapsed - externalPickerLaunchedAtElapsed > EXTERNAL_PICKER_LAUNCH_WINDOW_MS
        ) {
            externalPickerLaunchedAtElapsed = 0L
        }
        if (!isChangingConfigurations && !isAppLocked && !isAuthPromptActive) {
            backgroundedAtElapsed = nowElapsed
        }
    }

    override fun onStart() {
        super.onStart()
        resumeSignal++
        if (isAppLocked && !isDeviceSecure()) {
            isAppLocked = false
            isAuthPromptActive = false
            isLegacyAuthActive = false
            lockErrorText = null
        }
        updateWindowSecurity()

        val nowElapsed = SystemClock.elapsedRealtime()
        if (externalPickerLaunchedAtElapsed > 0L) {
            val pickerElapsed = nowElapsed - externalPickerLaunchedAtElapsed
            externalPickerLaunchedAtElapsed = 0L
            backgroundedAtElapsed = 0L
            if (!isAppLocked && pickerElapsed >= EXTERNAL_PICKER_GRACE_MS && shouldRequireLock()) {
                isAppLocked = true
                CloudCrypto.clearKeyCache()
                updateWindowSecurity()
            }
            return
        }

        if (backgroundedAtElapsed > 0L) {
            val elapsed = nowElapsed - backgroundedAtElapsed
            backgroundedAtElapsed = 0L
            if (!isAppLocked && elapsed >= 5_000L && shouldRequireLock()) {
                isAppLocked = true
                CloudCrypto.clearKeyCache()
                updateWindowSecurity()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        authCancellationSignal?.let { signal ->
            authCancellationSignal = null
            isAuthPromptActive = false
            runCatching { signal.cancel() }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_BACKGROUND) {
            BitmapMemoryCache.clear()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        BitmapMemoryCache.clear()
    }

    private fun extractQuickAddIntent(intent: Intent?, clearIfOther: Boolean) {
        if (intent?.action == QuickAddWidgetProvider.ACTION_QUICK_ADD) {
            val txType = intent.getStringExtra(QuickAddWidgetProvider.EXTRA_QUICK_ADD_TYPE)
            if (txType == TransactionTypes.EXPENSE || txType == TransactionTypes.INCOME) {
                pendingQuickAddType = txType
            }
        } else if (clearIfOther) {
            pendingQuickAddType = null
        }
    }

    private fun isDeviceSecure(): Boolean {
        val km = getSystemService(KeyguardManager::class.java)
        return km?.isDeviceSecure == true
    }

    private fun shouldRequireLock(): Boolean {
        val prefs = getSharedPreferences("tael_prefs", MODE_PRIVATE)
        return prefs.getBoolean("app_lock_enabled", false) && isDeviceSecure()
    }

    private fun requestDeviceUnlock() {
        if (isAuthPromptActive) return
        lockErrorText = null
        if (!isDeviceSecure()) {
            isAppLocked = false
            updateWindowSecurity()
            return
        }

        isAuthPromptActive = true

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val builder = BiometricPrompt.Builder(this)
                .setTitle("Unlock Tael")
                .setSubtitle("Verify your identity to view your finances")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
            } else {
                @Suppress("DEPRECATION")
                builder.setDeviceCredentialAllowed(true)
            }

            val signal = CancellationSignal()
            authCancellationSignal = signal
            try {
                builder.build().authenticate(
                    signal,
                    mainExecutor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                            authCancellationSignal = null
                            isAuthPromptActive = false
                            backgroundedAtElapsed = 0L
                            externalPickerLaunchedAtElapsed = 0L
                            isAppLocked = false
                            lockErrorText = null
                            updateWindowSecurity()
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                            authCancellationSignal = null
                            isAuthPromptActive = false
                            lockErrorText = errString?.toString() ?: "Authentication required."
                        }
                    }
                )
            } catch (e: Exception) {
                authCancellationSignal = null
                isAuthPromptActive = false
                lockErrorText = e.message ?: "Unable to start authentication. Tap Unlock to retry."
            }
        } else {
            val km = getSystemService(KeyguardManager::class.java)
            @Suppress("DEPRECATION")
            val confirmIntent = km?.createConfirmDeviceCredentialIntent(
                "Unlock Tael",
                "Enter your device PIN, pattern, or password"
            )
            if (confirmIntent != null) {
                isLegacyAuthActive = true
                externalPickerLaunchedAtElapsed = SystemClock.elapsedRealtime()
                runCatching {
                    legacyCredentialLauncher.launch(confirmIntent)
                }.onFailure { e ->
                    isLegacyAuthActive = false
                    isAuthPromptActive = false
                    externalPickerLaunchedAtElapsed = 0L
                    lockErrorText = e.message ?: "Unable to open device lock screen. Tap Unlock to retry."
                }
            } else {
                isAuthPromptActive = false
                isAppLocked = false
                updateWindowSecurity()
            }
        }
    }
}

@Composable
private fun AppLockOverlay(
    errorText: String?,
    onUnlockClick: () -> Unit
) {
    BackHandler(enabled = true) { /* swallow back while locked */ }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            ),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Lock,
                    contentDescription = "Locked",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(Modifier.height(20.dp))
            Text("Tael Locked", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(
                text = errorText ?: "Use fingerprint, face, or device PIN to continue.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
            Button(onClick = onUnlockClick) {
                Text("Unlock")
            }
        }
    }
}

private data class NavTab(val label: String, val icon: ImageVector)

@Composable
private fun HeaderActionPill(
    active: Boolean = false,
    badgeCount: Int = 0,
    onClick: () -> Unit,
    content: @Composable (tint: Color) -> Unit
) {
    val moneyColors = LocalMoneyColors.current
    val bg = if (active) MaterialTheme.colorScheme.primary else moneyColors.pillContainer
    val tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val border = if (active) null else BorderStroke(1.dp, moneyColors.pillBorder)
    Box {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = bg,
            border = border,
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
        ) {
            Box(contentAlignment = Alignment.Center) {
                content(tint)
            }
        }
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 9.sp),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiary
                )
            }
        }
    }
}

@Composable
private fun AppTabHeader(
    title: String,
    subtitle: String,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = actions
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaelApp(
    vm: MoneyViewModel,
    resumeSignal: Int,
    quickAddType: String?,
    onQuickAddConsumed: () -> Unit,
    onLaunchingExternalPicker: () -> Unit,
    onAppLockChanged: () -> Unit,
    isDeviceSecure: Boolean
) {
    val context = LocalContext.current
    val is24Hour = remember(context, resumeSignal) { DateFormat.is24HourFormat(context) }
    val locale = remember(resumeSignal) { Locale.getDefault() }
    val overviewSubtitleFmt = remember(locale) { overviewSubtitleFormatter(locale) }

    val uiState by vm.uiState.collectAsState()
    val syncConfig by vm.syncConfig.collectAsState()
    val syncStatus by vm.syncStatus.collectAsState()
    val isSyncing by vm.isSyncing.collectAsState()
    val isBackingUp by vm.isBackingUp.collectAsState()

    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val pullRefreshState = rememberPullToRefreshState()
    val tabStateHolder = rememberSaveableStateHolder()

    val tabs = listOf(
        NavTab("Overview", Icons.Rounded.Home),
        NavTab("History", Icons.Rounded.DateRange),
        NavTab("Charts", Icons.Rounded.Star),
        NavTab("Settings", Icons.Rounded.Settings)
    )

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var isHistorySelecting by rememberSaveable { mutableStateOf(false) }
    var historySearchExpanded by rememberSaveable { mutableStateOf(false) }
    var historyShowDateDialog by rememberSaveable { mutableStateOf(false) }
    var historyShowFilterSheet by rememberSaveable { mutableStateOf(false) }
    var historyFilteredCount by remember { mutableStateOf<Int?>(null) }
    var historyActiveFilterCount by remember { mutableIntStateOf(0) }
    var historyIsSpecialDateFilter by remember { mutableStateOf(false) }
    var historyHasSearchQuery by remember { mutableStateOf(false) }
    var backupStatusMsg by rememberSaveable { mutableStateOf<String?>(null) }
    var backupStatusError by rememberSaveable { mutableStateOf(false) }
    var isLocalBackupBusy by remember { mutableStateOf(false) }
    var showNewTxDialog by rememberSaveable { mutableStateOf(false) }
    var newTxInitialType by rememberSaveable { mutableStateOf(TransactionTypes.EXPENSE) }
    var editorSessionId by rememberSaveable { mutableIntStateOf(0) }
    var viewingTxId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingTxId by rememberSaveable { mutableStateOf<String?>(null) }
    var startEditorAsDuplicate by rememberSaveable { mutableStateOf(false) }

    var showLoansListDialog by rememberSaveable { mutableStateOf(false) }
    var viewingLoanId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingLoanId by rememberSaveable { mutableStateOf<String?>(null) }
    var showNewLoanDialog by rememberSaveable { mutableStateOf(false) }
    var repayingLoanId by rememberSaveable { mutableStateOf<String?>(null) }

    var showCategoryEditor by rememberSaveable { mutableStateOf(false) }
    var editingCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingCategoryParentId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingBudgetId by rememberSaveable { mutableStateOf<String?>(null) }
    var showNewBudgetDialog by rememberSaveable { mutableStateOf(false) }
    var editingRecurringId by rememberSaveable { mutableStateOf<String?>(null) }
    var showNewRecurringDialog by rememberSaveable { mutableStateOf(false) }
    var viewingReceiptFilename by rememberSaveable { mutableStateOf<String?>(null) }

    val viewingTx = remember(viewingTxId, uiState.transactions) {
        viewingTxId?.let { id -> uiState.transactions.firstOrNull { it.entity.id == id } }
    }
    val editingTx = remember(editingTxId, uiState.transactions) {
        editingTxId?.let { id -> uiState.transactions.firstOrNull { it.entity.id == id } }
    }
    val viewingLoan = remember(viewingLoanId, uiState.loans) {
        viewingLoanId?.let { id -> uiState.loans.firstOrNull { it.entity.id == id } }
    }
    val editingLoan = remember(editingLoanId, uiState.loans) {
        editingLoanId?.let { id -> uiState.loans.firstOrNull { it.entity.id == id } }
    }
    val repayingLoan = remember(repayingLoanId, uiState.loans) {
        repayingLoanId?.let { id -> uiState.loans.firstOrNull { it.entity.id == id } }
    }
    val existingLoanPeople = remember(uiState.loans) {
        uiState.loans.map { it.entity.personName }.distinct()
    }
    val editingCategory = remember(editingCategoryId, uiState.categories) {
        editingCategoryId?.let { id -> uiState.categories.firstOrNull { it.id == id } }
    }
    val editingBudget = remember(editingBudgetId, uiState.budgets) {
        editingBudgetId?.let { id -> uiState.budgets.firstOrNull { it.entity.id == id } }
    }
    val editingRecurring = remember(editingRecurringId, uiState.recurringRules) {
        editingRecurringId?.let { id -> uiState.recurringRules.firstOrNull { it.entity.id == id } }
    }

    val showToastMessage: (String) -> Unit = { msg ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    LaunchedEffect(quickAddType) {
        if (quickAddType != null) {
            viewingTxId = null
            editingTxId = null
            startEditorAsDuplicate = false
            newTxInitialType = quickAddType
            editorSessionId++
            showNewTxDialog = true
            onQuickAddConsumed()
        }
    }

    val pullSyncEnabled = syncConfig.provider != SyncProviderType.NONE && !isHistorySelecting

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            val headerSubtitle = when (selectedTab) {
                0 -> uiState.currentDate.format(overviewSubtitleFmt)
                1 -> when (val count = historyFilteredCount) {
                    null -> ""
                    0 -> "No transactions"
                    1 -> "1 transaction"
                    else -> "$count transactions"
                }
                2 -> "Cash Flow & Breakdown"
                else -> "Preferences, Backup & Sync"
            }
            AppTabHeader(
                title = tabs[selectedTab].label,
                subtitle = headerSubtitle,
                actions = {
                    if (selectedTab == 1) {
                        HeaderActionPill(
                            active = historySearchExpanded || historyHasSearchQuery,
                            onClick = { historySearchExpanded = !historySearchExpanded }
                        ) { tint ->
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search transactions",
                                tint = tint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        HeaderActionPill(
                            active = historyIsSpecialDateFilter,
                            onClick = { historyShowDateDialog = true }
                        ) { tint ->
                            Icon(
                                imageVector = Icons.Rounded.DateRange,
                                contentDescription = "Filter by date",
                                tint = tint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        HeaderActionPill(
                            active = historyActiveFilterCount > 0,
                            badgeCount = historyActiveFilterCount,
                            onClick = { historyShowFilterSheet = true }
                        ) { tint ->
                            FilterFunnelIcon(
                                tint = tint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (selectedTab != 3) {
                        HeaderActionPill(
                            active = uiState.privacyMode,
                            onClick = { vm.setPrivacyMode(!uiState.privacyMode) }
                        ) { tint ->
                            PrivacyEyeIcon(
                                hidden = uiState.privacyMode,
                                tint = tint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if ((selectedTab == 0 || selectedTab == 1) && !isHistorySelecting) {
                FloatingActionButton(
                    onClick = {
                        viewingTxId = null
                        editingTxId = null
                        startEditorAsDuplicate = false
                        newTxInitialType = TransactionTypes.EXPENSE
                        editorSessionId++
                        showNewTxDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add transaction")
                }
            }
        },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = {
                            if (index != 1) {
                                isHistorySelecting = false
                                historyShowDateDialog = false
                                historyShowFilterSheet = false
                            }
                            selectedTab = index
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .pullToRefresh(
                    isRefreshing = isSyncing && pullSyncEnabled,
                    state = pullRefreshState,
                    enabled = pullSyncEnabled,
                    onRefresh = {
                        vm.triggerManualSync { msg -> showToastMessage(msg) }
                    }
                )
        ) {
            tabStateHolder.SaveableStateProvider(key = selectedTab) {
                when (selectedTab) {
                    0 -> OverviewTab(
                        state = uiState,
                        is24Hour = is24Hour,
                        resumeSignal = resumeSignal,
                        modifier = Modifier.fillMaxSize(),
                        onTransactionClick = { viewingTxId = it.entity.id },
                        onSeeAllTransactions = { selectedTab = 1 },
                        onViewReceipt = { viewingReceiptFilename = it },
                        onAddBudget = { showNewBudgetDialog = true },
                        onEditBudget = { editingBudgetId = it.entity.id },
                        onLogRecurring = { id ->
                            vm.logRecurringRuleNow(id)
                            showToastMessage("Logged recurring bill")
                        },
                        onSkipRecurring = { id ->
                            vm.skipRecurringRuleOnce(id)
                            showToastMessage("Skipped recurring bill")
                        },
                        onEditRecurring = { editingRecurringId = it.entity.id },
                        onOpenLoans = { showLoansListDialog = true },
                        onAddLoan = {
                            editingLoanId = null
                            showNewLoanDialog = true
                        }
                    )

                    1 -> HistoryTab(
                        state = uiState,
                        is24Hour = is24Hour,
                        resumeSignal = resumeSignal,
                        searchExpanded = historySearchExpanded,
                        onSearchExpandedChange = { historySearchExpanded = it },
                        showDateDialog = historyShowDateDialog,
                        onShowDateDialogChange = { historyShowDateDialog = it },
                        showFilterSheet = historyShowFilterSheet,
                        onShowFilterSheetChange = { historyShowFilterSheet = it },
                        selectionMode = isHistorySelecting,
                        onSelectionModeChange = { isHistorySelecting = it },
                        onHeaderMetricsChange = { count, activeFilters, specialDate, hasQuery ->
                            historyFilteredCount = count
                            historyActiveFilterCount = activeFilters
                            historyIsSpecialDateFilter = specialDate
                            historyHasSearchQuery = hasQuery
                        },
                        modifier = Modifier.fillMaxSize(),
                        onTransactionClick = { viewingTxId = it.entity.id },
                        onEditTransaction = {
                            viewingTxId = null
                            startEditorAsDuplicate = false
                            editingTxId = it.entity.id
                            editorSessionId++
                        },
                        onViewReceipt = { viewingReceiptFilename = it },
                        onDeleteTransactions = { ids ->
                            vm.deleteTransactions(ids)
                            showToastMessage("Deleted ${ids.size} transaction${if (ids.size == 1) "" else "s"}")
                        },
                        onBulkEditTransactions = { ids, newType, newCategoryId, addTags, removeTags ->
                            vm.bulkEditTransactions(ids, newType, newCategoryId, addTags, removeTags)
                            showToastMessage("Updated ${ids.size} transaction${if (ids.size == 1) "" else "s"}")
                        }
                    )

                    2 -> ChartsTab(
                        state = uiState,
                        modifier = Modifier.fillMaxSize()
                    )

                    3 -> SettingsTab(
                        state = uiState,
                        syncConfig = syncConfig,
                        syncStatus = syncStatus,
                        isSyncing = isSyncing,
                        isBackingUp = isBackingUp,
                        isDeviceSecure = isDeviceSecure,
                        isLocalBackupBusy = isLocalBackupBusy,
                        backupStatusMsg = backupStatusMsg,
                        backupStatusError = backupStatusError,
                        modifier = Modifier.fillMaxSize(),
                        onLaunchingExternalPicker = onLaunchingExternalPicker,
                        onReportBackupError = { msg ->
                            backupStatusError = true
                            backupStatusMsg = msg
                            showToastMessage(msg)
                        },
                        onThemeChange = { vm.updateThemeSettings(it) },
                        onPrivacyChange = { vm.setPrivacyMode(it) },
                        onAppLockChange = {
                            vm.setAppLockEnabled(it)
                            onAppLockChanged()
                        },
                        onCurrencyChange = { sym, code -> vm.setCurrency(sym, code) },
                        onMoveFormField = { field, up -> vm.moveFormField(field, up) },
                        onToggleFormField = { field, visible -> vm.setFormFieldVisible(field, visible) },
                        onResetFormConfig = { vm.resetFormConfig() },
                        onAddBudget = { showNewBudgetDialog = true },
                        onEditBudget = { editingBudgetId = it.entity.id },
                        onAddRecurring = { showNewRecurringDialog = true },
                        onEditRecurring = { editingRecurringId = it.entity.id },
                        onLogRecurring = { id ->
                            vm.logRecurringRuleNow(id)
                            showToastMessage("Logged recurring bill")
                        },
                        onAddCategory = { parentId ->
                            editingCategoryId = null
                            editingCategoryParentId = parentId
                            showCategoryEditor = true
                        },
                        onEditCategory = { cat ->
                            editingCategoryId = cat.id
                            editingCategoryParentId = cat.parentId
                            showCategoryEditor = true
                        },
                        onMoveCategory = { id, up -> vm.moveCategory(id, up) },
                        onMergeCategory = { sourceId, targetId -> vm.mergeCategory(sourceId, targetId) },
                        onDeleteCategory = { vm.deleteCategory(it) },
                        onCreateTag = { vm.createTag(it) },
                        onDeleteTag = { vm.deleteTag(it) },
                        onSyncNow = { vm.triggerManualSync { msg -> showToastMessage(msg) } },
                        onBackupNow = { vm.triggerCloudBackup() },
                        onListCloudBackups = { vm.listCloudBackups() },
                        onRestoreCloudBackup = { vm.restoreCloudBackup(it) },
                        onSaveSyncConfig = { vm.saveSyncConfig(it) },
                        onTestSyncConnection = { vm.testSyncConnection(it) },
                        onExportBackup = { uri ->
                            if (!isLocalBackupBusy) {
                                scope.launch {
                                    isLocalBackupBusy = true
                                    try {
                                        val res = vm.exportBackupToUri(uri)
                                        backupStatusError = res.isFailure
                                        val msg = res.getOrElse { it.message ?: "Export failed" }
                                        backupStatusMsg = msg
                                        showToastMessage(msg)
                                    } finally {
                                        isLocalBackupBusy = false
                                    }
                                }
                            }
                        },
                        onExportCsv = { uri ->
                            if (!isLocalBackupBusy) {
                                val snapshot = uiState.transactions
                                scope.launch {
                                    isLocalBackupBusy = true
                                    try {
                                        val res = vm.exportFilteredCsvToUri(uri, snapshot)
                                        backupStatusError = res.isFailure
                                        val msg = res.getOrElse { it.message ?: "CSV export failed" }
                                        backupStatusMsg = msg
                                        showToastMessage(msg)
                                    } finally {
                                        isLocalBackupBusy = false
                                    }
                                }
                            }
                        },
                        onImportBackup = { uri, format ->
                            if (!isLocalBackupBusy) {
                                scope.launch {
                                    isLocalBackupBusy = true
                                    try {
                                        val res = vm.importFromUri(uri, format)
                                        backupStatusError = res.isFailure
                                        val msg = res.getOrElse { it.message ?: "Import failed" }
                                        backupStatusMsg = msg
                                        showToastMessage(msg)
                                    } finally {
                                        isLocalBackupBusy = false
                                    }
                                }
                            }
                        }
                    )
                }
            }

            if (pullSyncEnabled) {
                PullToRefreshDefaults.Indicator(
                    state = pullRefreshState,
                    isRefreshing = isSyncing,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }
    }

    viewingTx?.let { item ->
        TransactionDetailsDialog(
            item = item,
            currency = uiState.currencySymbol,
            privacyMode = uiState.privacyMode,
            is24Hour = is24Hour,
            onDismiss = { viewingTxId = null },
            onEdit = {
                viewingTxId = null
                startEditorAsDuplicate = false
                editingTxId = item.entity.id
                editorSessionId++
            },
            onDuplicate = {
                viewingTxId = null
                startEditorAsDuplicate = true
                editingTxId = item.entity.id
                editorSessionId++
            },
            onDelete = {
                viewingTxId = null
                vm.deleteTransaction(item.entity.id)
                showToastMessage("Deleted transaction")
            },
            onViewReceipt = { filename -> viewingReceiptFilename = filename }
        )
    }

    if (showNewTxDialog || editingTx != null) {
        key(editingTx?.entity?.id, startEditorAsDuplicate, editorSessionId) {
            TransactionEditorDialog(
                existing = editingTx,
                initialType = newTxInitialType,
                startAsDuplicate = startEditorAsDuplicate,
                categories = uiState.categories,
                recentCategoryIds = uiState.recentCategoryIds,
                frequentCategoryIds = uiState.frequentCategoryIds,
                frequentNotes = uiState.frequentNotes,
                frequentTagIds = uiState.frequentTagIds,
                formConfig = uiState.formConfig,
                tags = uiState.tags,
                currency = uiState.currencySymbol,
                onDismiss = {
                    showNewTxDialog = false
                    editingTxId = null
                    startEditorAsDuplicate = false
                },
                onLaunchingExternalPicker = onLaunchingExternalPicker,
                onCreateTag = { name, cb -> vm.createTag(name, cb) },
                onImportReceipt = { uri -> vm.importReceiptImage(uri) },
                onDiscardTempReceipt = { filename -> vm.deleteLocalReceiptFile(filename) },
                onPreviewReceipt = { filename -> viewingReceiptFilename = filename },
                onSave = { id, amountMinor, type, categoryId, note, timestamp, tagIds, receiptFilename ->
                    vm.saveTransaction(
                        existingId = id,
                        amountMinor = amountMinor,
                        type = type,
                        categoryId = categoryId,
                        note = note,
                        timestamp = timestamp,
                        tagIds = tagIds,
                        receiptFilename = receiptFilename
                    )
                },
                onDelete = {
                    vm.deleteTransaction(it)
                    editingTxId = null
                    startEditorAsDuplicate = false
                    showToastMessage("Deleted transaction")
                }
            )
        }
    }

    if (showCategoryEditor && (editingCategoryId == null || editingCategory != null)) {
        val cat = editingCategory
        val hasSubs = cat != null && uiState.subcategoriesOf(cat.id).isNotEmpty()
        CategoryEditorDialog(
            existing = cat,
            initialParentId = editingCategoryParentId,
            parentOptions = uiState.parentCategories,
            hasSubcategories = hasSubs,
            onLaunchingExternalPicker = onLaunchingExternalPicker,
            onImportCustomIcon = { uri -> vm.importCustomIcon(uri) },
            onDismiss = {
                showCategoryEditor = false
                editingCategoryId = null
                editingCategoryParentId = null
            },
            onSave = { id, name, parentId, iconType, iconValue, colorArgb ->
                vm.saveCategory(id, name, parentId, iconType, iconValue, colorArgb)
            }
        )
    }

    if (showNewBudgetDialog || editingBudget != null) {
        BudgetEditorDialog(
            existing = editingBudget,
            categories = uiState.categories,
            currency = uiState.currencySymbol,
            onDismiss = {
                showNewBudgetDialog = false
                editingBudgetId = null
            },
            onSave = { id, categoryId, limitMinor -> vm.saveBudget(id, categoryId, limitMinor) },
            onDelete = {
                vm.deleteBudget(it)
                showToastMessage("Deleted budget")
            }
        )
    }

    if (showNewRecurringDialog || editingRecurring != null) {
        RecurringRuleEditorDialog(
            existing = editingRecurring,
            categories = uiState.categories,
            currency = uiState.currencySymbol,
            onDismiss = {
                showNewRecurringDialog = false
                editingRecurringId = null
            },
            onSave = { id, title, amountMinor, type, catId, note, freq, nextDue, autoPost ->
                vm.saveRecurringRule(id, title, amountMinor, type, catId, note, freq, nextDue, autoPost)
            },
            onDelete = {
                vm.deleteRecurringRule(it)
                showToastMessage("Deleted recurring rule")
            }
        )
    }

    if (showLoansListDialog) {
        LoansListDialog(
            loans = uiState.loans,
            currency = uiState.currencySymbol,
            privacyMode = uiState.privacyMode,
            currentDate = uiState.currentDate,
            onDismiss = { showLoansListDialog = false },
            onAddLoan = {
                editingLoanId = null
                showNewLoanDialog = true
            },
            onSelectLoan = { item -> viewingLoanId = item.entity.id },
            onQuickRepay = { item -> repayingLoanId = item.entity.id }
        )
    }

    viewingLoan?.let { item ->
        LoanDetailDialog(
            item = item,
            currency = uiState.currencySymbol,
            privacyMode = uiState.privacyMode,
            currentDate = uiState.currentDate,
            onDismiss = { viewingLoanId = null },
            onEditLoan = {
                viewingLoanId = null
                editingLoanId = item.entity.id
            },
            onDeleteLoan = {
                viewingLoanId = null
                vm.deleteLoan(item.entity.id)
                showToastMessage("Deleted loan")
            },
            onAddRepayment = { repayingLoanId = item.entity.id },
            onDeleteRepayment = { payment ->
                vm.deleteLoanPayment(payment.id)
                showToastMessage("Removed repayment")
            }
        )
    }

    if (showNewLoanDialog || editingLoan != null) {
        LoanEditorDialog(
            existing = editingLoan,
            existingPeople = existingLoanPeople,
            currency = uiState.currencySymbol,
            onDismiss = {
                showNewLoanDialog = false
                editingLoanId = null
            },
            onSave = { id, personName, direction, principalMinor, timestamp, dueDate, note ->
                vm.saveLoan(id, personName, direction, principalMinor, timestamp, dueDate, note)
                showToastMessage(if (id == null) "Saved loan" else "Updated loan")
            }
        )
    }

    repayingLoan?.let { loan ->
        LoanRepaymentDialog(
            loan = loan,
            currency = uiState.currencySymbol,
            privacyMode = uiState.privacyMode,
            onDismiss = { repayingLoanId = null },
            onSave = { loanId, amountMinor, timestamp, note ->
                vm.addLoanPayment(loanId, amountMinor, timestamp, note)
                showToastMessage("Repayment recorded")
            }
        )
    }

    viewingReceiptFilename?.let { filename ->
        ReceiptViewerDialog(
            filename = filename,
            onDismiss = { viewingReceiptFilename = null }
        )
    }
}

@Composable
private fun OverviewTab(
    state: MoneyUiState,
    is24Hour: Boolean,
    resumeSignal: Int,
    modifier: Modifier = Modifier,
    onTransactionClick: (TransactionItem) -> Unit,
    onSeeAllTransactions: () -> Unit,
    onViewReceipt: (String) -> Unit,
    onAddBudget: () -> Unit,
    onEditBudget: (BudgetProgressItem) -> Unit,
    onLogRecurring: (String) -> Unit,
    onSkipRecurring: (String) -> Unit,
    onEditRecurring: (RecurringRuleItem) -> Unit,
    onOpenLoans: () -> Unit,
    onAddLoan: () -> Unit
) {
    val moneyColors = LocalMoneyColors.current
    var thisMonthOnly by rememberSaveable { mutableStateOf(true) }
    val currentMonth = remember(state.currentDate) { YearMonth.from(state.currentDate) }
    val zone = remember(resumeSignal) { ZoneId.systemDefault() }

    val scopedTx = remember(state.transactions, thisMonthOnly, currentMonth, zone) {
        if (!thisMonthOnly) {
            state.transactions
        } else {
            state.transactions.filter {
                val ym = YearMonth.from(Instant.ofEpochMilli(it.entity.timestamp).atZone(zone))
                ym == currentMonth
            }
        }
    }

    val totalIncome = remember(scopedTx) {
        scopedTx.filter { it.entity.type == TransactionTypes.INCOME }.sumOf { it.entity.amountMinor }
    }
    val totalExpense = remember(scopedTx) {
        scopedTx.filter { it.entity.type == TransactionTypes.EXPENSE }.sumOf { it.entity.amountMinor }
    }
    val netBalance = totalIncome - totalExpense
    val dueBills = remember(state.recurringRules) { state.recurringRules.filter { it.isDueNow } }
    val recentTx = remember(scopedTx) { scopedTx.take(12) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = thisMonthOnly,
                    onClick = { thisMonthOnly = true },
                    label = { Text("This Month") }
                )
                FilterChip(
                    selected = !thisMonthOnly,
                    onClick = { thisMonthOnly = false },
                    label = { Text("All Time") }
                )
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(moneyColors.heroStart, moneyColors.heroEnd)))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = if (thisMonthOnly) "Monthly Net Balance" else "All-Time Net Balance",
                        style = MaterialTheme.typography.labelLarge,
                        color = moneyColors.heroOnContent.copy(alpha = 0.82f)
                    )
                    Text(
                        text = formatDisplayMoney(netBalance, state.currencySymbol, state.privacyMode),
                        style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = moneyColors.heroOnContent
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                "Income",
                                style = MaterialTheme.typography.labelMedium,
                                color = moneyColors.heroOnContent.copy(alpha = 0.78f)
                            )
                            Text(
                                formatDisplayMoney(totalIncome, state.currencySymbol, state.privacyMode, showPlus = true),
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = moneyColors.heroOnContent
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "Expenses",
                                style = MaterialTheme.typography.labelMedium,
                                color = moneyColors.heroOnContent.copy(alpha = 0.78f)
                            )
                            Text(
                                when {
                                    state.privacyMode -> "${state.currencySymbol}••••"
                                    totalExpense == 0L -> formatMoney(0L, state.currencySymbol)
                                    else -> "-${formatMoney(totalExpense, state.currencySymbol)}"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = moneyColors.heroOnContent
                            )
                        }
                    }
                }
            }
        }

        if (dueBills.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, moneyColors.warning.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Due Recurring Bills (${dueBills.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = moneyColors.warning
                        )
                        dueBills.forEachIndexed { idx, rule ->
                            if (idx > 0) HorizontalDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onEditRecurring(rule) },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CategoryAvatar(rule.category, size = 34.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rule.entity.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${formatDisplayMoney(rule.entity.amountMinor, state.currencySymbol, state.privacyMode)} • Due ${formatShortDate(rule.entity.nextDueDate)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = { onSkipRecurring(rule.entity.id) }) {
                                    Text("Skip")
                                }
                                FilledTonalButton(onClick = { onLogRecurring(rule.entity.id) }) {
                                    Text("Log")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            LoansOverviewCard(
                loans = state.loans,
                currency = state.currencySymbol,
                privacyMode = state.privacyMode,
                onOpenLoans = onOpenLoans,
                onAddLoan = onAddLoan
            )
        }

        if (state.budgets.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, moneyColors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Monthly Budgets", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            TextButton(onClick = onAddBudget) { Text("+ Add") }
                        }
                        state.budgets.forEach { budget ->
                            val ratio = if (budget.entity.limitMinor > 0L) {
                                budget.spentMinor.toFloat() / budget.entity.limitMinor.toFloat()
                            } else 0f
                            val pct = (ratio * 100f).roundToInt()
                            val barColor = when {
                                ratio >= 1f -> moneyColors.expense
                                ratio >= 0.8f -> moneyColors.warning
                                else -> moneyColors.income
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onEditBudget(budget) },
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = budget.category?.name ?: "Overall Monthly",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "${formatDisplayMoney(budget.spentMinor, state.currencySymbol, state.privacyMode)} / ${formatDisplayMoney(budget.entity.limitMinor, state.currencySymbol, state.privacyMode)} ($pct%)",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        color = if (ratio >= 1f) moneyColors.expense else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { ratio.coerceIn(0f, 1f) },
                                    color = barColor,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Transactions",
                    style = MaterialTheme.typography.titleMedium
                )
                if (scopedTx.size > 12) {
                    TextButton(onClick = onSeeAllTransactions) {
                        Text("See all")
                    }
                }
            }
        }

        if (scopedTx.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No transactions yet. Tap + to log your first income or expense.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(recentTx, key = { it.entity.id }) { item ->
                TransactionRowCard(
                    item = item,
                    currency = state.currencySymbol,
                    privacyMode = state.privacyMode,
                    showDate = true,
                    is24Hour = is24Hour,
                    onClick = { onTransactionClick(item) },
                    onViewReceipt = onViewReceipt
                )
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun SummaryTriangle(
    pointingUp: Boolean,
    color: Color
) {
    Canvas(modifier = Modifier.size(width = 9.dp, height = 6.dp)) {
        val path = Path().apply {
            if (pointingUp) {
                moveTo(size.width / 2f, 0f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
            } else {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width / 2f, size.height)
            }
            close()
        }
        drawPath(path = path, color = color)
    }
}

@Composable
private fun HistoryMonthTabItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false
        )
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 28.dp else 0.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
        )
    }
}

@Composable
private fun HistorySummaryPill(
    expenseMinor: Long,
    incomeMinor: Long,
    txCount: Int,
    currency: String,
    privacyMode: Boolean
) {
    val moneyColors = LocalMoneyColors.current
    val netMinor = incomeMinor - expenseMinor
    val expText = formatPillMoney(expenseMinor, currency, privacyMode)
    val incText = formatPillMoney(incomeMinor, currency, privacyMode)
    val netText = "= ${formatPillMoney(netMinor, currency, privacyMode)}"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = moneyColors.pillContainer,
        border = BorderStroke(1.dp, moneyColors.cardBorder)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
            val availableDp = maxWidth.value
            val totalChars = expText.length + incText.length + netText.length
            val fitsRegularSingleRow = (totalChars * 8.2f * fontScale + 46f) <= availableDp
            val fitsCompactSingleRow = (totalChars * 7.2f * fontScale + 42f) <= availableDp

            if (fitsRegularSingleRow || fitsCompactSingleRow) {
                val fontSize = if (fitsRegularSingleRow) 14.sp else 12.5.sp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        SummaryTriangle(pointingUp = false, color = moneyColors.expense)
                        Text(
                            text = expText,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = fontSize,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Medium,
                            color = moneyColors.expense,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        SummaryTriangle(pointingUp = true, color = moneyColors.income)
                        Text(
                            text = incText,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = fontSize,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Medium,
                            color = moneyColors.income,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Text(
                        text = netText,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = fontSize,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            SummaryTriangle(pointingUp = false, color = moneyColors.expense)
                            Text(
                                text = expText,
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Medium,
                                color = moneyColors.expense,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            SummaryTriangle(pointingUp = true, color = moneyColors.income)
                            Text(
                                text = incText,
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Medium,
                                color = moneyColors.income,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = moneyColors.cardBorder.copy(alpha = 0.8f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$txCount transaction${if (txCount == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = netText,
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryTab(
    state: MoneyUiState,
    is24Hour: Boolean,
    resumeSignal: Int,
    searchExpanded: Boolean,
    onSearchExpandedChange: (Boolean) -> Unit,
    showDateDialog: Boolean,
    onShowDateDialogChange: (Boolean) -> Unit,
    showFilterSheet: Boolean,
    onShowFilterSheetChange: (Boolean) -> Unit,
    selectionMode: Boolean,
    onSelectionModeChange: (Boolean) -> Unit,
    onHeaderMetricsChange: (count: Int, activeFilters: Int, isSpecialDate: Boolean, hasQuery: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onTransactionClick: (TransactionItem) -> Unit,
    onEditTransaction: (TransactionItem) -> Unit,
    onViewReceipt: (String) -> Unit,
    onDeleteTransactions: (Set<String>) -> Unit,
    onBulkEditTransactions: (Set<String>, String?, String?, Set<String>, Set<String>) -> Unit
) {
    val moneyColors = LocalMoneyColors.current
    val zone = remember(resumeSignal) { ZoneId.systemDefault() }
    val locale = remember(resumeSignal) { Locale.getDefault() }
    val dayHeaderFmt = remember(locale) { dayHeaderFormatter(locale) }
    val currentYm = remember(state.currentDate) { YearMonth.from(state.currentDate) }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var dateMode by rememberSaveable { mutableStateOf(HistoryDateMode.MONTH) }
    var selectedDayUtc by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedYear by rememberSaveable { mutableIntStateOf(state.currentDate.year) }
    var selectedMonth by rememberSaveable { mutableIntStateOf(state.currentDate.monthValue) }
    var customStartUtc by rememberSaveable { mutableStateOf<Long?>(null) }
    var customEndUtc by rememberSaveable { mutableStateOf<Long?>(null) }

    var typeFilter by rememberSaveable { mutableStateOf("ALL") }
    var onlyWithReceipt by rememberSaveable { mutableStateOf(false) }
    var selectedCategoryIds by rememberSaveable(stateSaver = StringSetSaver) {
        mutableStateOf(emptySet())
    }
    var selectedTagIds by rememberSaveable(stateSaver = StringSetSaver) {
        mutableStateOf(emptySet())
    }

    var selectedTxIds by rememberSaveable(stateSaver = StringSetSaver) {
        mutableStateOf(emptySet())
    }
    var showBulkEditDialog by rememberSaveable { mutableStateOf(false) }
    var showBulkDeleteConfirm by rememberSaveable { mutableStateOf(false) }

    var visibleLimit by rememberSaveable { mutableIntStateOf(60) }
    val searchFocusRequester = remember { FocusRequester() }

    val availableMonths = remember(state.transactions, currentYm, selectedYear, selectedMonth, dateMode, zone) {
        val txMonths = state.transactions.mapTo(HashSet()) {
            YearMonth.from(Instant.ofEpochMilli(it.entity.timestamp).atZone(zone))
        }
        val selectedYm = if (dateMode == HistoryDateMode.MONTH) YearMonth.of(selectedYear, selectedMonth) else currentYm
        val minYm = listOfNotNull(txMonths.minOrNull(), currentYm.minusMonths(5), selectedYm).min()
        val maxYm = listOfNotNull(txMonths.maxOrNull(), currentYm, selectedYm).max()
        val span = ChronoUnit.MONTHS.between(minYm, maxYm)
        if (span in 0..240) {
            buildList(span.toInt() + 1) {
                var cursor = minYm
                while (!cursor.isAfter(maxYm)) {
                    add(cursor)
                    cursor = cursor.plusMonths(1)
                }
            }
        } else {
            (txMonths + currentYm + selectedYm).sorted()
        }
    }

    val monthRowState = rememberLazyListState()
    var hasScrolledMonthStrip by remember { mutableStateOf(false) }
    val selectedMonthIndex = remember(availableMonths, dateMode, selectedYear, selectedMonth) {
        if (dateMode == HistoryDateMode.MONTH) {
            availableMonths.indexOf(YearMonth.of(selectedYear, selectedMonth))
        } else {
            -1
        }
    }

    LaunchedEffect(selectedMonthIndex, availableMonths.size) {
        if (selectedMonthIndex >= 0) {
            val target = (selectedMonthIndex - 1).coerceAtLeast(0)
            if (!hasScrolledMonthStrip) {
                monthRowState.scrollToItem(target)
                hasScrolledMonthStrip = true
            } else {
                monthRowState.animateScrollToItem(target)
            }
        }
    }

    BackHandler(enabled = selectionMode) {
        onSelectionModeChange(false)
        selectedTxIds = emptySet()
        showBulkEditDialog = false
        showBulkDeleteConfirm = false
    }

    BackHandler(enabled = searchExpanded && !selectionMode) {
        onSearchExpandedChange(false)
    }

    LaunchedEffect(state.categories) {
        if (selectedCategoryIds.isNotEmpty()) {
            val activeIds = state.categories.mapTo(HashSet()) { it.id }
            val pruned = selectedCategoryIds.filterTo(HashSet()) { it in activeIds }
            if (pruned.size != selectedCategoryIds.size) {
                selectedCategoryIds = pruned
            }
        }
    }

    LaunchedEffect(state.tags) {
        if (selectedTagIds.isNotEmpty()) {
            val activeIds = state.tags.mapTo(HashSet()) { it.id }
            val pruned = selectedTagIds.filterTo(HashSet()) { it in activeIds }
            if (pruned.size != selectedTagIds.size) {
                selectedTagIds = pruned
            }
        }
    }

    val activeFilterCount = (if (typeFilter != "ALL") 1 else 0) +
        (if (onlyWithReceipt) 1 else 0) +
        selectedCategoryIds.size +
        selectedTagIds.size

    val isSpecialDateFilter = dateMode == HistoryDateMode.DAY ||
        dateMode == HistoryDateMode.YEAR ||
        dateMode == HistoryDateMode.CUSTOM

    val dateChipLabel = when (dateMode) {
        HistoryDateMode.ALL, HistoryDateMode.MONTH -> null
        HistoryDateMode.DAY -> selectedDayUtc?.let { formatUtcFullDate(it) }
        HistoryDateMode.YEAR -> selectedYear.toString()
        HistoryDateMode.CUSTOM -> {
            val startUtc = customStartUtc
            val endUtc = customEndUtc
            if (startUtc != null && endUtc != null) {
                "${formatCompactDate(startUtc)} – ${formatCompactDate(endUtc)}"
            } else null
        }
    }

    val hasAnyFilter = searchQuery.isNotBlank() || isSpecialDateFilter || activeFilterCount > 0
    val hasVisibleFilterChips = (searchQuery.isNotBlank() && !searchExpanded) ||
        dateChipLabel != null ||
        activeFilterCount > 0

    val filtered = remember(
        state.transactions,
        searchQuery,
        dateMode,
        selectedDayUtc,
        selectedYear,
        selectedMonth,
        customStartUtc,
        customEndUtc,
        typeFilter,
        onlyWithReceipt,
        selectedCategoryIds,
        selectedTagIds,
        zone
    ) {
        val q = searchQuery.trim().lowercase()
        val startUtc = customStartUtc
        val endUtc = customEndUtc
        val customRange = if (dateMode == HistoryDateMode.CUSTOM && startUtc != null && endUtc != null) {
            utcDateMillisToLocalRange(minOf(startUtc, endUtc), maxOf(startUtc, endUtc))
        } else null
        val targetDay = selectedDayUtc?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }

        state.transactions.filter { item ->
            val matchesType = typeFilter == "ALL" || item.entity.type == typeFilter
            val matchesReceipt = !onlyWithReceipt || !item.entity.receiptFilename.isNullOrBlank()
            val matchesCategory = selectedCategoryIds.isEmpty() ||
                (item.category?.id in selectedCategoryIds) ||
                (item.parentCategory?.id in selectedCategoryIds)
            val matchesTags = selectedTagIds.isEmpty() ||
                selectedTagIds.all { reqId -> item.tags.any { it.id == reqId } }

            val itemDate = Instant.ofEpochMilli(item.entity.timestamp).atZone(zone).toLocalDate()
            val matchesDate = when (dateMode) {
                HistoryDateMode.ALL -> true
                HistoryDateMode.DAY -> targetDay == null || itemDate == targetDay
                HistoryDateMode.MONTH -> itemDate.year == selectedYear && itemDate.monthValue == selectedMonth
                HistoryDateMode.YEAR -> itemDate.year == selectedYear
                HistoryDateMode.CUSTOM -> customRange == null || item.entity.timestamp in customRange.first..customRange.second
            }

            val matchesQuery = q.isEmpty() ||
                (item.entity.note?.lowercase()?.contains(q) == true) ||
                (item.category?.name?.lowercase()?.contains(q) == true) ||
                (item.parentCategory?.name?.lowercase()?.contains(q) == true) ||
                item.tags.any { it.name.lowercase().contains(q) }

            matchesType && matchesReceipt && matchesCategory && matchesTags && matchesDate && matchesQuery
        }
    }

    LaunchedEffect(filtered.size, activeFilterCount, isSpecialDateFilter, searchQuery) {
        onHeaderMetricsChange(
            filtered.size,
            activeFilterCount,
            isSpecialDateFilter,
            searchQuery.isNotBlank()
        )
    }

    LaunchedEffect(filtered, selectionMode, selectedTxIds) {
        if (!selectionMode) {
            if (selectedTxIds.isNotEmpty()) selectedTxIds = emptySet()
            showBulkEditDialog = false
            showBulkDeleteConfirm = false
            return@LaunchedEffect
        }
        var currentSelected = selectedTxIds
        if (currentSelected.isNotEmpty()) {
            val filteredIds = filtered.mapTo(HashSet()) { it.entity.id }
            val pruned = currentSelected.filterTo(HashSet()) { it in filteredIds }
            if (pruned.size != currentSelected.size) {
                currentSelected = pruned
                selectedTxIds = pruned
            }
        }
        if (currentSelected.isEmpty()) {
            showBulkEditDialog = false
            showBulkDeleteConfirm = false
        }
        if (filtered.isEmpty()) {
            onSelectionModeChange(false)
            selectedTxIds = emptySet()
            showBulkEditDialog = false
            showBulkDeleteConfirm = false
        }
    }

    LaunchedEffect(
        searchQuery,
        dateMode,
        selectedDayUtc,
        selectedYear,
        selectedMonth,
        customStartUtc,
        customEndUtc,
        typeFilter,
        onlyWithReceipt,
        selectedCategoryIds,
        selectedTagIds
    ) {
        visibleLimit = 60
    }

    val visibleSlice = remember(filtered, visibleLimit, zone) {
        if (filtered.size <= visibleLimit) {
            filtered
        } else {
            val boundaryDate = Instant.ofEpochMilli(filtered[visibleLimit - 1].entity.timestamp)
                .atZone(zone)
                .toLocalDate()
            var endIdx = visibleLimit
            while (endIdx < filtered.size &&
                Instant.ofEpochMilli(filtered[endIdx].entity.timestamp).atZone(zone).toLocalDate() == boundaryDate
            ) {
                endIdx++
            }
            filtered.take(endIdx)
        }
    }
    val remainingCount = (filtered.size - visibleSlice.size).coerceAtLeast(0)

    val dayGroups = remember(visibleSlice, zone, dayHeaderFmt) {
        visibleSlice
            .groupBy { item ->
                Instant.ofEpochMilli(item.entity.timestamp).atZone(zone).toLocalDate()
            }
            .map { (date, dayItems) ->
                val dayNet = dayItems.sumOf {
                    if (it.entity.type == TransactionTypes.INCOME) it.entity.amountMinor else -it.entity.amountMinor
                }
                DayGroup(
                    date = date,
                    headerText = date.format(dayHeaderFmt),
                    dayNetMinor = dayNet,
                    items = dayItems
                )
            }
    }

    val filteredIncome = remember(filtered) {
        filtered.filter { it.entity.type == TransactionTypes.INCOME }.sumOf { it.entity.amountMinor }
    }
    val filteredExpense = remember(filtered) {
        filtered.filter { it.entity.type == TransactionTypes.EXPENSE }.sumOf { it.entity.amountMinor }
    }

    val selectedNetMinor = remember(filtered, selectedTxIds) {
        if (selectedTxIds.isEmpty()) 0L
        else filtered
            .asSequence()
            .filter { it.entity.id in selectedTxIds }
            .sumOf { if (it.entity.type == TransactionTypes.INCOME) it.entity.amountMinor else -it.entity.amountMinor }
    }

    Column(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = searchExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            LaunchedEffect(Unit) {
                runCatching { searchFocusRequester.requestFocus() }
            }
            AppPillTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "Search notes, categories, tags...",
                trailingIcon = {
                    IconButton(
                        onClick = {
                            if (searchQuery.isNotEmpty()) {
                                searchQuery = ""
                            } else {
                                onSearchExpandedChange(false)
                            }
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = if (searchQuery.isNotEmpty()) "Clear search" else "Close search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 6.dp)
                    .focusRequester(searchFocusRequester)
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
        item(key = "month_strip") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HistoryMonthTabItem(
                    label = "All",
                    selected = dateMode == HistoryDateMode.ALL,
                    onClick = { dateMode = HistoryDateMode.ALL }
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .width(1.dp)
                        .height(18.dp)
                        .background(moneyColors.cardBorder)
                )
                LazyRow(
                    state = monthRowState,
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(availableMonths, key = { "${it.year}-${it.monthValue}" }) { ym ->
                        val isSelected = dateMode == HistoryDateMode.MONTH &&
                            selectedYear == ym.year &&
                            selectedMonth == ym.monthValue
                        val monthLabel = if (ym.year == state.currentDate.year) {
                            ym.month.getDisplayName(TextStyle.FULL, locale)
                        } else {
                            val shortMonth = ym.month.getDisplayName(TextStyle.SHORT, locale)
                            val shortYear = (ym.year % 100).toString().padStart(2, '0')
                            "$shortMonth '$shortYear"
                        }
                        HistoryMonthTabItem(
                            label = monthLabel,
                            selected = isSelected,
                            onClick = {
                                selectedYear = ym.year
                                selectedMonth = ym.monthValue
                                dateMode = HistoryDateMode.MONTH
                            }
                        )
                    }
                }
            }
        }

        if (hasVisibleFilterChips) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (searchQuery.isNotBlank() && !searchExpanded) {
                        InputChip(
                            selected = true,
                            onClick = { searchQuery = "" },
                            label = { Text("“${searchQuery.trim()}”") },
                            trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = "Clear search", modifier = Modifier.size(16.dp)) }
                        )
                    }
                    if (dateChipLabel != null) {
                        InputChip(
                            selected = true,
                            onClick = { dateMode = HistoryDateMode.ALL },
                            label = { Text(dateChipLabel) },
                            trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = "Clear date", modifier = Modifier.size(16.dp)) }
                        )
                    }
                    if (typeFilter != "ALL") {
                        InputChip(
                            selected = true,
                            onClick = { typeFilter = "ALL" },
                            label = { Text(if (typeFilter == TransactionTypes.EXPENSE) "Expenses" else "Income") },
                            trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = "Clear type", modifier = Modifier.size(16.dp)) }
                        )
                    }
                    if (onlyWithReceipt) {
                        InputChip(
                            selected = true,
                            onClick = { onlyWithReceipt = false },
                            label = { Text("🧾 Has Receipt") },
                            trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = "Clear receipt", modifier = Modifier.size(16.dp)) }
                        )
                    }
                    if (selectedCategoryIds.isNotEmpty()) {
                        InputChip(
                            selected = true,
                            onClick = { selectedCategoryIds = emptySet() },
                            label = { Text("${selectedCategoryIds.size} Categories") },
                            trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = "Clear categories", modifier = Modifier.size(16.dp)) }
                        )
                    }
                    if (selectedTagIds.isNotEmpty()) {
                        InputChip(
                            selected = true,
                            onClick = { selectedTagIds = emptySet() },
                            label = { Text("${selectedTagIds.size} Tags") },
                            trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = "Clear tags", modifier = Modifier.size(16.dp)) }
                        )
                    }
                    TextButton(onClick = {
                        searchQuery = ""
                        if (isSpecialDateFilter) {
                            dateMode = HistoryDateMode.ALL
                        }
                        typeFilter = "ALL"
                        onlyWithReceipt = false
                        selectedCategoryIds = emptySet()
                        selectedTagIds = emptySet()
                    }) {
                        Text("Reset All")
                    }
                }
            }
        }

        if (selectionMode) {
            item(key = "selection_bar") {
                val allSelected = filtered.isNotEmpty() && selectedTxIds.size == filtered.size
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        onSelectionModeChange(false)
                                        selectedTxIds = emptySet()
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Exit selection")
                                }
                                Column {
                                    Text(
                                        text = "${selectedTxIds.size} of ${filtered.size} selected",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (selectedTxIds.isNotEmpty()) {
                                        Text(
                                            text = "Net: ${formatDisplayMoney(selectedNetMinor, state.currencySymbol, state.privacyMode, showPlus = true)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            TextButton(
                                onClick = {
                                    selectedTxIds = if (allSelected) {
                                        emptySet()
                                    } else {
                                        filtered.mapTo(HashSet()) { it.entity.id }
                                    }
                                }
                            ) {
                                Text(if (allSelected) "Deselect All" else "Select All")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                enabled = selectedTxIds.isNotEmpty(),
                                onClick = {
                                    if (selectedTxIds.size == 1) {
                                        val singleId = selectedTxIds.first()
                                        val target = filtered.firstOrNull { it.entity.id == singleId }
                                        onSelectionModeChange(false)
                                        selectedTxIds = emptySet()
                                        if (target != null) {
                                            onEditTransaction(target)
                                        }
                                    } else {
                                        showBulkEditDialog = true
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (selectedTxIds.size == 1) "Edit" else "Bulk Edit")
                            }

                            OutlinedButton(
                                enabled = selectedTxIds.isNotEmpty(),
                                onClick = { showBulkDeleteConfirm = true },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Delete", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        } else {
            item(key = "history_summary") {
                HistorySummaryPill(
                    expenseMinor = filteredExpense,
                    incomeMinor = filteredIncome,
                    txCount = filtered.size,
                    currency = state.currencySymbol,
                    privacyMode = state.privacyMode
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (dateMode == HistoryDateMode.MONTH && !hasAnyFilter) {
                            "No transactions in ${YearMonth.of(selectedYear, selectedMonth).month.getDisplayName(TextStyle.FULL, locale)} $selectedYear."
                        } else {
                            "No matching transactions found."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            dayGroups.forEachIndexed { groupIdx, group ->
                item(key = "day_group_${group.date}") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (groupIdx == 0) 4.dp else 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = group.headerText,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatDisplayMoney(group.dayNetMinor, state.currencySymbol, state.privacyMode, showPlus = true),
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = if (group.dayNetMinor >= 0) moneyColors.income else moneyColors.expense
                            )
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, moneyColors.cardBorder)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                group.items.forEachIndexed { idx, item ->
                                    key(item.entity.id) {
                                        if (idx > 0) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(
                                                    start = if (selectionMode) 94.dp else 62.dp,
                                                    end = 12.dp
                                                ),
                                                thickness = 0.75.dp,
                                                color = moneyColors.cardBorder.copy(alpha = 0.85f)
                                            )
                                        }
                                        val isSelected = item.entity.id in selectedTxIds
                                        TransactionRowContent(
                                            item = item,
                                            currency = state.currencySymbol,
                                            privacyMode = state.privacyMode,
                                            showDate = false,
                                            is24Hour = is24Hour,
                                            selectionMode = selectionMode,
                                            isSelected = isSelected,
                                            onClick = {
                                                if (selectionMode) {
                                                    selectedTxIds = if (isSelected) selectedTxIds - item.entity.id else selectedTxIds + item.entity.id
                                                } else {
                                                    onTransactionClick(item)
                                                }
                                            },
                                            onLongClick = {
                                                if (!selectionMode) {
                                                    onSelectionModeChange(true)
                                                    selectedTxIds = setOf(item.entity.id)
                                                } else {
                                                    selectedTxIds = if (isSelected) selectedTxIds - item.entity.id else selectedTxIds + item.entity.id
                                                }
                                            },
                                            onViewReceipt = onViewReceipt
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (remainingCount > 0) {
                item(key = "load_more") {
                    OutlinedButton(
                        onClick = { visibleLimit += 60 },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    ) {
                        Text("Load more ($remainingCount remaining)")
                    }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showBulkEditDialog && selectedTxIds.isNotEmpty()) {
        BulkEditTransactionsDialog(
            selectedCount = selectedTxIds.size,
            categories = state.categories,
            tags = state.tags,
            onDismiss = { showBulkEditDialog = false },
            onApply = { newType, newCategoryId, addTagIds, removeTagIds ->
                val targetIds = selectedTxIds
                showBulkEditDialog = false
                onSelectionModeChange(false)
                selectedTxIds = emptySet()
                onBulkEditTransactions(targetIds, newType, newCategoryId, addTagIds, removeTagIds)
            }
        )
    }

    if (showBulkDeleteConfirm && selectedTxIds.isNotEmpty()) {
        val count = selectedTxIds.size
        AlertDialog(
            onDismissRequest = { showBulkDeleteConfirm = false },
            title = { Text("Delete $count Transaction${if (count == 1) "" else "s"}?") },
            text = {
                Text("This will remove the selected $count entr${if (count == 1) "y" else "ies"} from your ledger and sync the deletion across devices.")
            },
            confirmButton = {
                TextButton(onClick = {
                    val targetIds = selectedTxIds
                    showBulkDeleteConfirm = false
                    onSelectionModeChange(false)
                    selectedTxIds = emptySet()
                    onDeleteTransactions(targetIds)
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showDateDialog) {
        DateFilterDialog(
            currentMode = dateMode,
            selectedDayUtc = selectedDayUtc,
            selectedYear = selectedYear,
            selectedMonth = selectedMonth,
            customStartUtc = customStartUtc,
            customEndUtc = customEndUtc,
            onDismiss = { onShowDateDialogChange(false) },
            onApplyAll = { dateMode = HistoryDateMode.ALL },
            onApplyDay = { utc ->
                selectedDayUtc = utc
                dateMode = HistoryDateMode.DAY
            },
            onApplyMonth = { y, m ->
                selectedYear = y
                selectedMonth = m
                dateMode = HistoryDateMode.MONTH
            },
            onApplyYear = { y ->
                selectedYear = y
                dateMode = HistoryDateMode.YEAR
            },
            onApplyCustomRange = { s, e ->
                customStartUtc = s
                customEndUtc = e
                dateMode = HistoryDateMode.CUSTOM
            }
        )
    }

    if (showFilterSheet) {
        HistoryFilterSheet(
            categories = state.categories,
            tags = state.tags,
            typeFilter = typeFilter,
            onlyWithReceipt = onlyWithReceipt,
            selectedCategoryIds = selectedCategoryIds,
            selectedTagIds = selectedTagIds,
            onTypeFilterChange = { typeFilter = it },
            onOnlyWithReceiptChange = { onlyWithReceipt = it },
            onSelectedCategoryIdsChange = { selectedCategoryIds = it },
            onSelectedTagIdsChange = { selectedTagIds = it },
            onClearAll = {
                typeFilter = "ALL"
                onlyWithReceipt = false
                selectedCategoryIds = emptySet()
                selectedTagIds = emptySet()
            },
            onDismiss = { onShowFilterSheetChange(false) }
        )
    }
}

@Composable
private fun TransactionRowCard(
    item: TransactionItem,
    currency: String,
    privacyMode: Boolean,
    showDate: Boolean,
    is24Hour: Boolean,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onViewReceipt: (String) -> Unit
) {
    val moneyColors = LocalMoneyColors.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else moneyColors.cardBorder
        )
    ) {
        TransactionRowContent(
            item = item,
            currency = currency,
            privacyMode = privacyMode,
            showDate = showDate,
            is24Hour = is24Hour,
            selectionMode = selectionMode,
            isSelected = isSelected,
            onClick = onClick,
            onLongClick = onLongClick,
            onViewReceipt = onViewReceipt
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TransactionRowContent(
    item: TransactionItem,
    currency: String,
    privacyMode: Boolean,
    showDate: Boolean,
    is24Hour: Boolean,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onViewReceipt: (String) -> Unit
) {
    val moneyColors = LocalMoneyColors.current
    val haptics = LocalHapticFeedback.current
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongClick by rememberUpdatedState(onLongClick)

    val isIncome = item.entity.type == TransactionTypes.INCOME
    val title = when {
        item.parentCategory != null && item.category != null ->
            "${item.parentCategory.name} • ${item.category.name}"
        item.category != null -> item.category.name
        else -> "Uncategorized"
    }

    val timeLabel = formatShortTime(item.entity.timestamp, is24Hour)
    val metaDateTime = if (showDate) "${formatShortDate(item.entity.timestamp)} • $timeLabel" else timeLabel

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                else Color.Transparent
            )
            .combinedClickable(
                onClick = { currentOnClick() },
                onLongClick = if (onLongClick != null) {
                    {
                        currentOnLongClick?.let { handler ->
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            handler()
                        }
                    }
                } else null
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (selectionMode) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                    )
                    .border(
                        BorderStroke(
                            1.8.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        CategoryAvatar(item.category, size = 40.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!item.entity.note.isNullOrBlank()) {
                Text(
                    text = item.entity.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = metaDateTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!item.entity.receiptFilename.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                if (selectionMode) {
                                    currentOnClick()
                                } else {
                                    onViewReceipt(item.entity.receiptFilename)
                                }
                            }
                    ) {
                        Text(
                            text = "🧾 Receipt",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            if (item.tags.isNotEmpty()) {
                val maxVisibleTags = if (item.tags.size > 2 && item.tags[0].name.length > 14) 1 else 2
                val visibleTags = item.tags.take(maxVisibleTags)
                val overflowCount = item.tags.size - visibleTags.size

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    visibleTags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = moneyColors.pillContainer,
                            border = BorderStroke(0.75.dp, moneyColors.pillBorder),
                            modifier = Modifier.weight(
                                weight = tag.name.length.coerceIn(4, 16).toFloat(),
                                fill = false
                            )
                        ) {
                            Text(
                                text = "#${tag.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (overflowCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "+$overflowCount",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
        val amountStr = when {
            privacyMode -> "${currency}••••"
            item.entity.amountMinor == 0L -> formatMoney(0L, currency)
            else -> (if (isIncome) "+" else "-") + formatMoney(item.entity.amountMinor, currency)
        }
        Text(
            text = amountStr,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = if (isIncome) moneyColors.income else moneyColors.expense
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsTab(
    state: MoneyUiState,
    syncConfig: SyncConfig,
    syncStatus: SyncStatusInfo,
    isSyncing: Boolean,
    isBackingUp: Boolean,
    isDeviceSecure: Boolean,
    isLocalBackupBusy: Boolean,
    backupStatusMsg: String?,
    backupStatusError: Boolean,
    modifier: Modifier = Modifier,
    onLaunchingExternalPicker: () -> Unit,
    onReportBackupError: (String) -> Unit,
    onThemeChange: (ThemeSettings) -> Unit,
    onPrivacyChange: (Boolean) -> Unit,
    onAppLockChange: (Boolean) -> Unit,
    onCurrencyChange: (symbol: String, code: String) -> Unit,
    onMoveFormField: (TransactionFormField, Boolean) -> Unit,
    onToggleFormField: (TransactionFormField, Boolean) -> Unit,
    onResetFormConfig: () -> Unit,
    onAddBudget: () -> Unit,
    onEditBudget: (BudgetProgressItem) -> Unit,
    onAddRecurring: () -> Unit,
    onEditRecurring: (RecurringRuleItem) -> Unit,
    onLogRecurring: (String) -> Unit,
    onAddCategory: (parentId: String?) -> Unit,
    onEditCategory: (CategoryEntity) -> Unit,
    onMoveCategory: (categoryId: String, moveUp: Boolean) -> Unit,
    onMergeCategory: (sourceId: String, targetId: String) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onCreateTag: (String) -> Unit,
    onDeleteTag: (String) -> Unit,
    onSyncNow: () -> Unit,
    onBackupNow: () -> Unit,
    onListCloudBackups: suspend () -> Result<List<CloudBackupEntry>>,
    onRestoreCloudBackup: suspend (CloudBackupEntry) -> Result<String>,
    onSaveSyncConfig: (SyncConfig) -> Unit,
    onTestSyncConnection: suspend (SyncConfig) -> Result<String>,
    onExportBackup: (android.net.Uri) -> Unit,
    onExportCsv: (android.net.Uri) -> Unit,
    onImportBackup: (android.net.Uri, ImportFormat) -> Unit
) {
    val moneyColors = LocalMoneyColors.current
    var newTagText by rememberSaveable { mutableStateOf("") }

    var formLayoutExpanded by rememberSaveable { mutableStateOf(false) }
    var budgetsExpanded by rememberSaveable { mutableStateOf(false) }
    var recurringExpanded by rememberSaveable { mutableStateOf(false) }
    var categoriesSectionExpanded by rememberSaveable { mutableStateOf(false) }
    var tagsSectionExpanded by rememberSaveable { mutableStateOf(false) }
    var showAllTags by rememberSaveable { mutableStateOf(false) }
    var expandedSettingsParentIds by rememberSaveable(stateSaver = StringSetSaver) {
        mutableStateOf(emptySet())
    }
    var mergingSourceCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDeleteCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDeleteTagId by rememberSaveable { mutableStateOf<String?>(null) }
    var showCurrencyPicker by rememberSaveable { mutableStateOf(false) }

    var pendingImportFormat by rememberSaveable { mutableStateOf<ImportFormat?>(null) }
    var showImportDialog by rememberSaveable { mutableStateOf(false) }
    var lockWarningMsg by rememberSaveable { mutableStateOf<String?>(null) }

    val mergingSourceCategory = remember(mergingSourceCategoryId, state.categories) {
        mergingSourceCategoryId?.let { id -> state.categories.firstOrNull { it.id == id } }
    }
    val pendingDeleteCategory = remember(pendingDeleteCategoryId, state.categories) {
        pendingDeleteCategoryId?.let { id -> state.categories.firstOrNull { it.id == id } }
    }
    val pendingDeleteTag = remember(pendingDeleteTagId, state.tags) {
        pendingDeleteTagId?.let { id -> state.tags.firstOrNull { it.id == id } }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportBackup(uri)
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            onExportCsv(uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val fmt = pendingImportFormat
        pendingImportFormat = null
        if (uri != null && fmt != null) {
            onImportBackup(uri, fmt)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Appearance & Theme", style = MaterialTheme.typography.titleMedium)

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppThemePreset.entries.forEach { preset ->
                            val selected = state.themeSettings.preset == preset
                            FilterChip(
                                selected = selected,
                                onClick = { onThemeChange(state.themeSettings.copy(preset = preset)) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(preset.previewColor)
                                            .border(
                                                BorderStroke(1.dp, if (selected) Color.White else Color.Transparent),
                                                CircleShape
                                            )
                                    )
                                },
                                label = { Text(preset.label) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppDarkMode.entries.forEach { mode ->
                            FilterChip(
                                selected = state.themeSettings.darkMode == mode,
                                onClick = { onThemeChange(state.themeSettings.copy(darkMode = mode)) },
                                label = { Text(mode.label) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Pure Black (AMOLED)", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "Deep #000000 background in dark mode",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.themeSettings.amoledBlack,
                            onCheckedChange = { onThemeChange(state.themeSettings.copy(amoledBlack = it)) }
                        )
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Currency", style = MaterialTheme.typography.titleMedium)
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = moneyColors.pillContainer,
                        border = BorderStroke(1.dp, moneyColors.pillBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { showCurrencyPicker = true }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = state.currencySymbol,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = CurrencyRegistry.displayTitle(state.currencySymbol, state.currencyCode),
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Tap to choose from ${CurrencyRegistry.all.size} currencies or custom",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Change currency")
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val hiddenCount = state.formConfig.hidden.size
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { formLayoutExpanded = !formLayoutExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Transaction Form Layout", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (hiddenCount == 0) {
                                    "All fields shown • tap to ${if (formLayoutExpanded) "collapse" else "reorder or hide"}"
                                } else {
                                    "$hiddenCount hidden • tap to ${if (formLayoutExpanded) "collapse" else "customize"}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (formLayoutExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Toggle form layout"
                        )
                    }

                    if (formLayoutExpanded) {
                        Text(
                            text = "Reorder how fields appear when adding a transaction, or hide optional fields you rarely use.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        state.formConfig.order.forEachIndexed { idx, field ->
                            if (idx > 0) HorizontalDivider()
                            val isVisible = state.formConfig.isVisible(field)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    enabled = idx > 0,
                                    onClick = { onMoveFormField(field, true) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    enabled = idx < state.formConfig.order.lastIndex,
                                    onClick = { onMoveFormField(field, false) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                }
                                Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                                    Text(
                                        text = field.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    if (field.isRequired) {
                                        Text(
                                            text = "Required",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (field.isRequired) {
                                    Text(
                                        text = "Always on",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Switch(
                                        checked = isVisible,
                                        onCheckedChange = { onToggleFormField(field, it) }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = onResetFormConfig) {
                                Text("Reset to Default")
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Privacy & Security", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hide Balances", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "Mask amounts across screens and widget",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.privacyMode,
                            onCheckedChange = onPrivacyChange
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Biometric / PIN App Lock", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "Require fingerprint, face, or PIN on launch",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.appLockEnabled,
                            onCheckedChange = { enable ->
                                if (enable && !isDeviceSecure) {
                                    lockWarningMsg = "Set up a phone PIN, pattern, or fingerprint in Android Settings first."
                                } else {
                                    lockWarningMsg = null
                                    onAppLockChange(enable)
                                }
                            }
                        )
                    }
                    val effectiveLockWarning = lockWarningMsg?.takeIf { it.isNotBlank() }
                        ?: if (state.appLockEnabled && !isDeviceSecure) {
                            "App lock is inactive because no phone PIN, pattern, or biometric lock is set in Android Settings."
                        } else {
                            null
                        }
                    effectiveLockWarning?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { budgetsExpanded = !budgetsExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Monthly Budgets", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${state.budgets.size} active • tap to ${if (budgetsExpanded) "collapse" else "manage limits"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (budgetsExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Toggle budgets"
                        )
                    }

                    if (budgetsExpanded) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            FilledTonalButton(onClick = onAddBudget) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Budget")
                            }
                        }
                        if (state.budgets.isEmpty()) {
                            Text(
                                text = "Set an overall monthly spending cap or limits per category.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            state.budgets.forEachIndexed { idx, b ->
                                if (idx > 0) HorizontalDivider()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onEditBudget(b) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = b.category?.name ?: "Overall Monthly",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "${formatDisplayMoney(b.spentMinor, state.currencySymbol, state.privacyMode)} / ${formatDisplayMoney(b.entity.limitMinor, state.currencySymbol, state.privacyMode)}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { recurringExpanded = !recurringExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Recurring Bills & Income", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${state.recurringRules.size} scheduled • tap to ${if (recurringExpanded) "collapse" else "manage"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (recurringExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Toggle recurring"
                        )
                    }

                    if (recurringExpanded) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            FilledTonalButton(onClick = onAddRecurring) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Rule")
                            }
                        }
                        if (state.recurringRules.isEmpty()) {
                            Text(
                                text = "Automate subscriptions, rent, loans, or monthly salary.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            state.recurringRules.forEachIndexed { idx, rule ->
                                if (idx > 0) HorizontalDivider()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onEditRecurring(rule) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CategoryAvatar(rule.category, size = 32.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rule.entity.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${rule.entity.frequency.lowercase().replaceFirstChar { it.uppercase() }} • Next: ${formatShortDate(rule.entity.nextDueDate)}" +
                                                if (rule.entity.autoPost) " • Auto" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = formatDisplayMoney(rule.entity.amountMinor, state.currencySymbol, state.privacyMode),
                                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (rule.entity.type == TransactionTypes.INCOME) moneyColors.income else moneyColors.expense
                                        )
                                        Text(
                                            text = "Log now",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable { onLogRecurring(rule.entity.id) }
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { categoriesSectionExpanded = !categoriesSectionExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Categories & Subcategories", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${state.parentCategories.size} categories • tap to ${if (categoriesSectionExpanded) "collapse" else "manage, sort & merge"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (categoriesSectionExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Toggle categories"
                        )
                    }

                    if (categoriesSectionExpanded) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            FilledTonalButton(onClick = { onAddCategory(null) }) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Category")
                            }
                        }

                        state.parentCategories.forEachIndexed { idx, parent ->
                            if (idx > 0) HorizontalDivider()
                            val subs = state.subcategoriesOf(parent.id)
                            val isExpanded = expandedSettingsParentIds.contains(parent.id)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        expandedSettingsParentIds = if (isExpanded) {
                                            expandedSettingsParentIds - parent.id
                                        } else {
                                            expandedSettingsParentIds + parent.id
                                        }
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                CategoryAvatar(parent, size = 34.dp)
                                Spacer(Modifier.width(4.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = parent.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${subs.size} subcategor${if (subs.size == 1) "y" else "ies"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    enabled = idx > 0,
                                    onClick = { onMoveCategory(parent.id, true) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    enabled = idx < state.parentCategories.lastIndex,
                                    onClick = { onMoveCategory(parent.id, false) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onEditCategory(parent) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { pendingDeleteCategoryId = parent.id },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Delete",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            if (isExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 24.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = { onAddCategory(parent.id) }) {
                                            Text("+ Subcategory")
                                        }
                                        if (state.categories.size > 1 + subs.size) {
                                            TextButton(onClick = { mergingSourceCategoryId = parent.id }) {
                                                Text("Merge into...")
                                            }
                                        }
                                    }
                                    subs.forEachIndexed { subIdx, sub ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            CategoryAvatar(sub, size = 26.dp)
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = sub.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable { mergingSourceCategoryId = sub.id },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            IconButton(
                                                enabled = subIdx > 0,
                                                onClick = { onMoveCategory(sub.id, true) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move up", modifier = Modifier.size(16.dp))
                                            }
                                            IconButton(
                                                enabled = subIdx < subs.lastIndex,
                                                onClick = { onMoveCategory(sub.id, false) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move down", modifier = Modifier.size(16.dp))
                                            }
                                            IconButton(
                                                onClick = { onEditCategory(sub) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "Edit", modifier = Modifier.size(16.dp))
                                            }
                                            IconButton(
                                                onClick = { pendingDeleteCategoryId = sub.id },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Delete,
                                                    contentDescription = "Delete",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (subs.isNotEmpty()) {
                                        Text(
                                            text = "Tip: Tap any subcategory name to merge it into another category.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val tagCountLabel = if (state.tags.size == 1) "1 tag" else "${state.tags.size} tags"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { tagsSectionExpanded = !tagsSectionExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tags", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "$tagCountLabel • tap to ${if (tagsSectionExpanded) "collapse" else "manage or add"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (tagsSectionExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Toggle tags"
                        )
                    }

                    if (tagsSectionExpanded) {
                        val cleanedTagInput = remember(newTagText) {
                            newTagText.trim().trimStart('#').trim()
                        }
                        val filteredTags = remember(state.tags, cleanedTagInput) {
                            if (cleanedTagInput.isEmpty()) {
                                state.tags
                            } else {
                                state.tags.filter { it.name.contains(cleanedTagInput, ignoreCase = true) }
                            }
                        }
                        val exactTagExists = remember(state.tags, cleanedTagInput) {
                            cleanedTagInput.isNotEmpty() &&
                                state.tags.any { it.name.equals(cleanedTagInput, ignoreCase = true) }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppPillTextField(
                                value = newTagText,
                                onValueChange = { newTagText = it },
                                placeholder = "Search or add tag...",
                                trailingIcon = if (newTagText.isNotEmpty()) {
                                    {
                                        IconButton(
                                            onClick = { newTagText = "" },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "Clear tag input",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                } else null,
                                modifier = Modifier.weight(1f)
                            )
                            FilledTonalButton(
                                enabled = cleanedTagInput.isNotEmpty() && !exactTagExists,
                                onClick = {
                                    onCreateTag(cleanedTagInput)
                                    newTagText = ""
                                }
                            ) {
                                Text("Add")
                            }
                        }

                        if (cleanedTagInput.isNotEmpty()) {
                            val hintText = when {
                                exactTagExists -> "Tag \"#$cleanedTagInput\" already exists."
                                filteredTags.isEmpty() -> "No matching tags. Tap Add to create \"#$cleanedTagInput\"."
                                else -> "Showing ${filteredTags.size} of ${state.tags.size} matching tags"
                            }
                            Text(
                                text = hintText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else if (state.tags.isEmpty()) {
                            Text(
                                text = "Create tags to group trips, events, or reimbursements across categories.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (filteredTags.isNotEmpty()) {
                            val compactLimit = 12
                            val isFiltering = cleanedTagInput.isNotEmpty()
                            val hasOverflow = !isFiltering && filteredTags.size > compactLimit
                            val visibleTags = if (hasOverflow && !showAllTags) {
                                filteredTags.take(compactLimit)
                            } else {
                                filteredTags
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                visibleTags.forEach { tag ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = moneyColors.pillContainer,
                                        border = BorderStroke(1.dp, moneyColors.pillBorder),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { pendingDeleteTagId = tag.id }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "#${tag.name}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Delete tag ${tag.name}",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }

                                if (hasOverflow) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { showAllTags = !showAllTags }
                                    ) {
                                        Text(
                                            text = if (showAllTags) "Show less" else "Show all (${filteredTags.size})",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Local Backup & Import", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Export a full JSON backup or CSV spreadsheet, or import from Tael, Cashew, or My Expenses.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilledTonalButton(
                            enabled = !isLocalBackupBusy,
                            onClick = {
                                val dateTag = state.currentDate.format(DateTimeFormatter.BASIC_ISO_DATE)
                                onLaunchingExternalPicker()
                                runCatching {
                                    exportLauncher.launch("tael_backup_$dateTag.json")
                                }.onFailure {
                                    onReportBackupError("No file picker app available to save backup.")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isLocalBackupBusy) "Working..." else "Export JSON")
                        }
                        FilledTonalButton(
                            enabled = !isLocalBackupBusy && state.transactions.isNotEmpty(),
                            onClick = {
                                val dateTag = state.currentDate.format(DateTimeFormatter.BASIC_ISO_DATE)
                                onLaunchingExternalPicker()
                                runCatching {
                                    csvExportLauncher.launch("tael_export_$dateTag.csv")
                                }.onFailure {
                                    onReportBackupError("No file picker app available to save CSV.")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Export CSV")
                        }
                    }
                    OutlinedButton(
                        enabled = !isLocalBackupBusy,
                        onClick = { showImportDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Import File")
                    }
                    backupStatusMsg?.takeIf { it.isNotBlank() }?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (backupStatusError) moneyColors.expense else moneyColors.income
                        )
                    }
                }
            }
        }

        item {
            SyncSettingsCard(
                config = syncConfig,
                status = syncStatus,
                isSyncing = isSyncing,
                isBackingUp = isBackingUp,
                onSyncNow = onSyncNow,
                onBackupNow = onBackupNow,
                onListBackups = onListCloudBackups,
                onRestoreBackup = onRestoreCloudBackup,
                onSaveConfig = onSaveSyncConfig,
                onTestConnection = onTestSyncConnection
            )
        }
    }

    if (showCurrencyPicker) {
        CurrencyPickerDialog(
            selectedSymbol = state.currencySymbol,
            selectedCode = state.currencyCode,
            onDismiss = { showCurrencyPicker = false },
            onSelect = { sym, code -> onCurrencyChange(sym, code) }
        )
    }

    mergingSourceCategory?.let { source ->
        val excluded = buildSet {
            add(source.id)
            state.subcategoriesOf(source.id).forEach { add(it.id) }
        }
        CategoryPickerDialog(
            categories = state.categories,
            selectedCategoryId = "",
            title = "Merge \"${source.name}\" into...",
            excludedIds = excluded,
            onDismiss = { mergingSourceCategoryId = null },
            onSelect = { targetId ->
                onMergeCategory(source.id, targetId)
                mergingSourceCategoryId = null
            }
        )
    }

    pendingDeleteCategory?.let { cat ->
        val subsCount = state.subcategoriesOf(cat.id).size
        AlertDialog(
            onDismissRequest = { pendingDeleteCategoryId = null },
            title = { Text("Delete \"${cat.name}\"?") },
            text = {
                Text(
                    text = if (subsCount > 0) {
                        "This will also remove its $subsCount subcategor${if (subsCount == 1) "y" else "ies"}. Existing transactions will become Uncategorized—use \"Merge into...\" if you want to keep them organized."
                    } else {
                        "Existing transactions under this category will become Uncategorized. Use Merge if you want to move them to another category instead."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteCategory(cat.id)
                    pendingDeleteCategoryId = null
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCategoryId = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    pendingDeleteTag?.let { tag ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTagId = null },
            title = { Text("Delete \"#${tag.name}\"?") },
            text = {
                Text("This will remove the tag from all transactions and sync the deletion across devices.")
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteTag(tag.id)
                    pendingDeleteTagId = null
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTagId = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Choose Import Source") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ImportFormat.entries.forEach { format ->
                        OutlinedButton(
                            onClick = {
                                showImportDialog = false
                                pendingImportFormat = format
                                onLaunchingExternalPicker()
                                runCatching {
                                    importLauncher.launch(format.mimeTypes)
                                }.onFailure {
                                    pendingImportFormat = null
                                    onReportBackupError("No file picker app available to open file.")
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(format.label)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
