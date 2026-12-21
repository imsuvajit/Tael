package com.imsuvajit.tael.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imsuvajit.tael.BudgetProgressItem
import com.imsuvajit.tael.MoneyUiState
import com.imsuvajit.tael.RecurringRuleItem
import com.imsuvajit.tael.TransactionFormField
import com.imsuvajit.tael.data.CategoryEntity
import com.imsuvajit.tael.data.ImportFormat
import com.imsuvajit.tael.data.TransactionTypes
import com.imsuvajit.tael.sync.CloudBackupEntry
import com.imsuvajit.tael.sync.SyncConfig
import com.imsuvajit.tael.sync.SyncStatusInfo
import java.time.format.DateTimeFormatter

private val StringSetSaver: Saver<Set<String>, Any> = listSaver(
    save = { it.toList() },
    restore = { it.toSet() }
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsTab(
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
            TaelSurfaceCard(modifier = Modifier.fillMaxWidth()) {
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Liquid Glass", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = if (state.themeSettings.amoledBlack) {
                                    "Obsidian frosted glass over pure black"
                                } else {
                                    "Frosted translucent surfaces with ambient glow"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.themeSettings.liquidGlass,
                            onCheckedChange = { onThemeChange(state.themeSettings.copy(liquidGlass = it)) }
                        )
                    }
                }
            }
        }

        item {
            TaelSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Currency", style = MaterialTheme.typography.titleMedium)
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = moneyColors.pillContainer,
                        border = if (moneyColors.isLiquidGlass) {
                            BorderStroke(1.dp, liquidGlassBorderBrush())
                        } else {
                            BorderStroke(1.dp, moneyColors.pillBorder)
                        },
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
            TaelSurfaceCard(modifier = Modifier.fillMaxWidth()) {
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
            TaelSurfaceCard(modifier = Modifier.fillMaxWidth()) {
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
            TaelSurfaceCard(modifier = Modifier.fillMaxWidth()) {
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
            TaelSurfaceCard(modifier = Modifier.fillMaxWidth()) {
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
            TaelSurfaceCard(modifier = Modifier.fillMaxWidth()) {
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
            TaelSurfaceCard(modifier = Modifier.fillMaxWidth()) {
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
            TaelSurfaceCard(modifier = Modifier.fillMaxWidth()) {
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
