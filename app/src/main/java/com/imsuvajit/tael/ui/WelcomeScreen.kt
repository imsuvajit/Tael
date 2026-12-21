package com.imsuvajit.tael.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imsuvajit.tael.data.ImportFormat
import kotlinx.coroutines.launch

private val WELCOME_QUICK_CURRENCIES = listOf(
    "₹" to "INR",
    "$" to "USD",
    "€" to "EUR",
    "£" to "GBP",
    "¥" to "JPY"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WelcomeScreen(
    currencySymbol: String,
    currencyCode: String,
    themeSettings: ThemeSettings,
    isCloudConfigured: Boolean,
    isCloudBusy: Boolean,
    onCurrencyChange: (symbol: String, code: String) -> Unit,
    onThemeChange: (ThemeSettings) -> Unit,
    onLaunchingExternalPicker: () -> Unit,
    onImportBackup: suspend (Uri, ImportFormat) -> Result<String>,
    cloudSyncContent: @Composable () -> Unit,
    onFinish: () -> Unit
) {
    val moneyColors = LocalMoneyColors.current
    val scope = rememberCoroutineScope()
    var showCurrencyPicker by rememberSaveable { mutableStateOf(false) }
    var pendingImportFormat by rememberSaveable { mutableStateOf<ImportFormat?>(null) }
    var isImporting by remember { mutableStateOf(false) }
    var importMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var importIsError by rememberSaveable { mutableStateOf(false) }
    var showCloudSync by rememberSaveable { mutableStateOf(isCloudConfigured) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val format = pendingImportFormat
        pendingImportFormat = null
        if (uri != null && format != null && !isImporting) {
            scope.launch {
                isImporting = true
                importMessage = null
                importIsError = false
                try {
                    val res = onImportBackup(uri, format)
                    importIsError = res.isFailure
                    importMessage = res.getOrElse { it.message ?: "Import failed" }
                } finally {
                    isImporting = false
                }
            }
        }
    }

    val isBusy = isImporting || isCloudBusy

    LiquidGlassBackdrop(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Welcome to Tael",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Set up your preferences in a few taps. You can change everything later in Settings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // 1. Currency Selection
                    TaelSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Currency", style = MaterialTheme.typography.titleMedium)

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                WELCOME_QUICK_CURRENCIES.forEach { (symbol, code) ->
                                    val selected = currencyCode == code && currencySymbol == symbol
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onCurrencyChange(symbol, code) },
                                        leadingIcon = if (selected) {
                                            {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        label = { Text("$symbol $code") }
                                    )
                                }
                            }

                            val pillBorder = if (moneyColors.isLiquidGlass) {
                                BorderStroke(1.dp, liquidGlassBorderBrush())
                            } else {
                                BorderStroke(1.dp, moneyColors.pillBorder)
                            }

                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = moneyColors.pillContainer,
                                border = pillBorder,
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
                                            text = currencySymbol,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            maxLines = 1
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = CurrencyRegistry.displayTitle(currencySymbol, currencyCode),
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Browse all ${CurrencyRegistry.all.size} currencies or custom",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Choose currency"
                                    )
                                }
                            }
                        }
                    }

                    // 2. Theme Selection (Live Preview)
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
                                    val selected = themeSettings.preset == preset
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onThemeChange(themeSettings.copy(preset = preset)) },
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
                                        selected = themeSettings.darkMode == mode,
                                        onClick = { onThemeChange(themeSettings.copy(darkMode = mode)) },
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
                                    checked = themeSettings.amoledBlack,
                                    onCheckedChange = {
                                        onThemeChange(themeSettings.copy(amoledBlack = it))
                                    }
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
                                        text = if (themeSettings.amoledBlack) {
                                            "Obsidian frosted glass over pure black"
                                        } else {
                                            "Frosted translucent surfaces with ambient glow"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = themeSettings.liquidGlass,
                                    onCheckedChange = {
                                        onThemeChange(themeSettings.copy(liquidGlass = it))
                                    }
                                )
                            }
                        }
                    }

                    // 3. Optional File Import & Cloud Sync
                    TaelSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Import or Sync Data (Optional)", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Restore a local backup/CSV or connect S3/R2 or WebDAV to pull your encrypted ledger.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ImportFormat.entries.forEach { format ->
                                    OutlinedButton(
                                        enabled = !isBusy,
                                        onClick = {
                                            pendingImportFormat = format
                                            onLaunchingExternalPicker()
                                            runCatching {
                                                importLauncher.launch(format.mimeTypes)
                                            }.onFailure {
                                                pendingImportFormat = null
                                                importIsError = true
                                                importMessage = "No file picker app available to open file."
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(format.label)
                                    }
                                }
                            }

                            if (isImporting) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Importing file...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            importMessage?.takeIf { it.isNotBlank() }?.let { msg ->
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (importIsError) moneyColors.expense else moneyColors.income
                                )
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Encrypted Cloud Sync", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = if (isCloudConfigured) "Connected — sync or restore below"
                                        else "S3 / Cloudflare R2 or WebDAV",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    enabled = !isBusy,
                                    onClick = { showCloudSync = !showCloudSync }
                                ) {
                                    Text(if (showCloudSync || isCloudConfigured) "Hide" else "Set Up")
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = showCloudSync || isCloudConfigured) {
                        cloudSyncContent()
                    }

                    Spacer(Modifier.height(4.dp))
                }

                // Bottom CTA
                Surface(
                    color = if (moneyColors.isLiquidGlass) {
                        moneyColors.glassSurfaceElevated
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = if (moneyColors.isLiquidGlass) 0.dp else 2.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (moneyColors.isLiquidGlass) {
                            HorizontalDivider(
                                thickness = 1.25.dp,
                                color = moneyColors.glassHighlight.copy(alpha = 0.72f)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Button(
                                enabled = !isBusy,
                                onClick = onFinish,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = when {
                                        isCloudBusy -> "Syncing..."
                                        isImporting -> "Importing..."
                                        isCloudConfigured || (importMessage != null && !importIsError) -> "Continue to Tael"
                                        else -> "Get Started"
                                    }
                                )
                                Spacer(Modifier.width(4.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCurrencyPicker) {
        CurrencyPickerDialog(
            selectedSymbol = currencySymbol,
            selectedCode = currencyCode,
            onDismiss = { showCurrencyPicker = false },
            onSelect = { sym, code -> onCurrencyChange(sym, code) }
        )
    }
}
