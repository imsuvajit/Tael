package com.imsuvajit.tael.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.imsuvajit.tael.sync.CloudBackupEntry
import com.imsuvajit.tael.sync.CloudBackupSchedule
import com.imsuvajit.tael.sync.SyncConfig
import com.imsuvajit.tael.sync.SyncProviderType
import com.imsuvajit.tael.sync.SyncStatusInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SyncSettingsCard(
    config: SyncConfig,
    status: SyncStatusInfo,
    isSyncing: Boolean,
    isBackingUp: Boolean,
    onSyncNow: () -> Unit,
    onBackupNow: () -> Unit,
    onListBackups: suspend () -> Result<List<CloudBackupEntry>>,
    onRestoreBackup: suspend (CloudBackupEntry) -> Result<String>,
    onSaveConfig: (SyncConfig) -> Unit,
    onTestConnection: suspend (SyncConfig) -> Result<String>
) {
    val scope = rememberCoroutineScope()
    val moneyColors = LocalMoneyColors.current
    val configuration = LocalConfiguration.current
    val locale = remember(configuration) { Locale.getDefault() }
    val zone = remember(configuration) { ZoneId.systemDefault() }
    val timeFmt = remember(locale) { DateTimeFormatter.ofPattern("dd MMM, HH:mm", locale) }

    var showConfigDialog by rememberSaveable { mutableStateOf(false) }
    var showRestoreDialog by rememberSaveable { mutableStateOf(false) }
    var loadingBackups by remember { mutableStateOf(false) }
    var isRestoring by remember { mutableStateOf(false) }
    var backupEntries by remember { mutableStateOf<List<CloudBackupEntry>>(emptyList()) }
    var restoreMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var restoreIsError by rememberSaveable { mutableStateOf(false) }
    var confirmEntryFilename by rememberSaveable { mutableStateOf<String?>(null) }

    val confirmEntry = remember(confirmEntryFilename, backupEntries) {
        confirmEntryFilename?.let { name -> backupEntries.firstOrNull { it.filename == name } }
    }

    val isCloudBusy = isSyncing || isBackingUp || isRestoring

    LaunchedEffect(config.provider, config.s3Endpoint, config.s3Bucket, config.s3Prefix, config.webDavUrl) {
        backupEntries = emptyList()
        confirmEntryFilename = null
        restoreMessage = null
        restoreIsError = false
    }

    LaunchedEffect(confirmEntryFilename, loadingBackups, confirmEntry) {
        if (confirmEntryFilename != null && !loadingBackups && confirmEntry == null) {
            confirmEntryFilename = null
        }
    }

    LaunchedEffect(showRestoreDialog) {
        if (showRestoreDialog) {
            loadingBackups = true
            restoreMessage = null
            restoreIsError = false
            try {
                val res = onListBackups()
                res.onSuccess { backupEntries = it }
                    .onFailure {
                        backupEntries = emptyList()
                        restoreIsError = true
                        restoreMessage = it.message ?: "Failed to load backups"
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                backupEntries = emptyList()
                restoreIsError = true
                restoreMessage = e.message ?: "Failed to load backups"
            } finally {
                loadingBackups = false
            }
        }
    }

    TaelSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Cloud Sync & Backups",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when (config.provider) {
                            SyncProviderType.NONE -> "Not configured"
                            SyncProviderType.S3 -> "S3 / R2 • ${config.s3Bucket.ifBlank { "No bucket" }}"
                            SyncProviderType.WEBDAV -> "WebDAV • ${config.webDavUser.ifBlank { "No user" }}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (config.provider != SyncProviderType.NONE) {
                        val isEncrypted = config.encryptionPassphrase.isNotBlank()
                        val badgeAccent = if (isEncrypted) moneyColors.income else moneyColors.warning
                        Surface(
                            color = badgeAccent.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(10.dp),
                            border = if (moneyColors.isLiquidGlass) {
                                BorderStroke(1.dp, badgeAccent.copy(alpha = 0.34f))
                            } else null
                        ) {
                            Text(
                                text = if (isEncrypted) "🔒 AES-256-GCM E2E Encrypted" else "⚠️ Unencrypted (tap Configure to set passphrase)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = if (isEncrypted) moneyColors.income else moneyColors.warning,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                OutlinedButton(
                    enabled = !isCloudBusy,
                    onClick = { showConfigDialog = true }
                ) {
                    Text("Configure")
                }
            }

            if (!config.credentialReadError.isNullOrBlank()) {
                Text(
                    text = config.credentialReadError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (status.lastSyncTimeMillis > 0L) {
                val timeStr = Instant.ofEpochMilli(status.lastSyncTimeMillis)
                    .atZone(zone).format(timeFmt)
                Text(
                    text = "${status.lastSummary} ($timeStr)",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (status.lastError != null) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!status.lastError.isNullOrBlank()) {
                Text(
                    text = status.lastError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (config.provider != SyncProviderType.NONE) {
                val activeModes = buildList {
                    if (config.syncOnLaunch) add("On open")
                    if (config.syncAfterSave) add("After save")
                    if (config.autoSyncEnabled) add("Every ${config.syncIntervalHours}h")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (activeModes.isEmpty()) "Manual sync only" else activeModes.joinToString(" • "),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        enabled = !isCloudBusy,
                        onClick = onSyncNow
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Syncing...")
                        } else {
                            Text("Sync Now")
                        }
                    }
                }

                HorizontalDivider()

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Rolling Cloud Backups (keeps last 5)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = buildString {
                            append("Schedule: ${config.cloudBackupSchedule.label}")
                            if (status.lastBackupTimeMillis > 0L) {
                                val bTime = Instant.ofEpochMilli(status.lastBackupTimeMillis)
                                    .atZone(zone).format(timeFmt)
                                append(" • ${status.lastBackupSummary} ($bTime)")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (status.lastBackupError != null) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!status.lastBackupError.isNullOrBlank()) {
                        Text(
                            text = status.lastBackupError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            enabled = !isCloudBusy,
                            onClick = onBackupNow,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isBackingUp) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Saving...", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            } else {
                                Text("Backup Now", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        OutlinedButton(
                            enabled = !loadingBackups && !isCloudBusy,
                            onClick = { showRestoreDialog = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (isRestoring) "Restoring..." else "Restore (5)",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!showRestoreDialog) {
                        restoreMessage?.takeIf { it.isNotBlank() }?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (restoreIsError) MaterialTheme.colorScheme.error
                                else moneyColors.income
                            )
                        }
                    }
                }
            }
        }
    }

    if (showConfigDialog) {
        SyncConfigDialog(
            initial = config,
            onDismiss = { showConfigDialog = false },
            onTestConnection = onTestConnection,
            onSave = { updated ->
                onSaveConfig(updated)
                showConfigDialog = false
            }
        )
    }

    if (showRestoreDialog) {
        AlertDialog(
            onDismissRequest = {
                showRestoreDialog = false
                confirmEntryFilename = null
            },
            title = { Text("Cloud Backups (Last 5)") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when {
                        loadingBackups -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                                Text("Checking cloud backups...")
                            }
                        }
                        backupEntries.isEmpty() -> {
                            Text(
                                text = restoreMessage ?: "No rolling cloud backups found yet. Tap 'Backup Now' to create one.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (restoreIsError) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        else -> {
                            backupEntries.forEach { entry ->
                                val label = Instant.ofEpochMilli(entry.createdAt)
                                    .atZone(zone).format(timeFmt)
                                OutlinedButton(
                                    enabled = !isRestoring,
                                    onClick = { confirmEntryFilename = entry.filename },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = label,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${entry.txCount} tx",
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = {
                    showRestoreDialog = false
                    confirmEntryFilename = null
                }) { Text("Close") }
            }
        )
    }

    confirmEntry?.let { entry ->
        val label = Instant.ofEpochMilli(entry.createdAt).atZone(zone).format(timeFmt)
        AlertDialog(
            onDismissRequest = { confirmEntryFilename = null },
            title = { Text("Restore Backup?") },
            text = {
                Text("Roll back your ledger to the snapshot from $label (${entry.txCount} transactions)? Current local records will be replaced by this backup.")
            },
            confirmButton = {
                Button(
                    enabled = !isRestoring,
                    onClick = {
                        val target = entry
                        confirmEntryFilename = null
                        showRestoreDialog = false
                        scope.launch {
                            isRestoring = true
                            try {
                                val res = onRestoreBackup(target)
                                restoreIsError = res.isFailure
                                restoreMessage = res.getOrElse { it.message ?: "Restore failed" }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                restoreIsError = true
                                restoreMessage = e.message ?: "Restore failed"
                            } finally {
                                isRestoring = false
                            }
                        }
                    }
                ) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmEntryFilename = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SyncConfigDialog(
    initial: SyncConfig,
    onDismiss: () -> Unit,
    onTestConnection: suspend (SyncConfig) -> Result<String>,
    onSave: (SyncConfig) -> Unit
) {
    val scope = rememberCoroutineScope()
    val moneyColors = LocalMoneyColors.current

    var provider by rememberSaveable { mutableStateOf(initial.provider) }
    var s3Endpoint by rememberSaveable { mutableStateOf(initial.s3Endpoint) }
    var s3Bucket by rememberSaveable { mutableStateOf(initial.s3Bucket) }
    var s3Region by rememberSaveable { mutableStateOf(initial.s3Region.ifBlank { "auto" }) }
    var s3Prefix by rememberSaveable {
        mutableStateOf(
            if (initial.provider == SyncProviderType.NONE && initial.s3Prefix.isBlank()) {
                "tael"
            } else {
                initial.s3Prefix
            }
        )
    }
    var webDavUrl by rememberSaveable { mutableStateOf(initial.webDavUrl) }
    var webDavUser by rememberSaveable { mutableStateOf(initial.webDavUser) }

    // Keep secrets in memory only (never write credentials/passphrase into savedInstanceState Bundle)
    var s3AccessKey by remember { mutableStateOf(initial.s3AccessKey) }
    var s3SecretKey by remember { mutableStateOf(initial.s3SecretKey) }
    var webDavPassword by remember { mutableStateOf(initial.webDavPassword) }
    var encryptionPassphrase by remember { mutableStateOf(initial.encryptionPassphrase) }
    var showS3Secret by remember { mutableStateOf(false) }
    var showWebDavPassword by remember { mutableStateOf(false) }
    var showPassphrase by remember { mutableStateOf(false) }

    var autoSync by rememberSaveable { mutableStateOf(initial.autoSyncEnabled) }
    var intervalHours by rememberSaveable { mutableLongStateOf(initial.syncIntervalHours) }
    var syncOnLaunch by rememberSaveable { mutableStateOf(initial.syncOnLaunch) }
    var syncAfterSave by rememberSaveable { mutableStateOf(initial.syncAfterSave) }
    var backupSchedule by rememberSaveable { mutableStateOf(initial.cloudBackupSchedule) }

    var testing by remember { mutableStateOf(false) }
    var testMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var testIsError by rememberSaveable { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    fun currentDraft() = SyncConfig(
        provider = provider,
        s3Endpoint = s3Endpoint.trim().trimEnd('/'),
        s3Bucket = s3Bucket.trim().trim('/'),
        s3Region = s3Region.trim().ifBlank { "auto" },
        s3AccessKey = s3AccessKey.trim(),
        s3SecretKey = s3SecretKey.trim(),
        s3Prefix = s3Prefix.trim().trim('/'),
        webDavUrl = webDavUrl.trim().trimEnd('/'),
        webDavUser = webDavUser.trim(),
        webDavPassword = webDavPassword,
        encryptionPassphrase = encryptionPassphrase,
        autoSyncEnabled = autoSync,
        syncIntervalHours = intervalHours,
        syncOnLaunch = syncOnLaunch,
        syncAfterSave = syncAfterSave,
        cloudBackupSchedule = backupSchedule
    )

    fun validateDraft(draft: SyncConfig): String? = when (draft.provider) {
        SyncProviderType.NONE -> null
        SyncProviderType.S3 -> when {
            draft.s3Endpoint.isBlank() -> "Enter an S3 / R2 endpoint URL."
            !draft.s3Endpoint.startsWith("https://", ignoreCase = true) &&
                !draft.s3Endpoint.startsWith("http://", ignoreCase = true) ->
                "Endpoint URL must start with https:// or http://."
            draft.s3Bucket.isBlank() -> "Enter a bucket name."
            draft.s3AccessKey.isBlank() -> "Enter your Access Key ID."
            draft.s3SecretKey.isBlank() -> "Enter your Secret Access Key."
            else -> null
        }
        SyncProviderType.WEBDAV -> when {
            draft.webDavUrl.isBlank() -> "Enter a WebDAV folder URL."
            !draft.webDavUrl.startsWith("https://", ignoreCase = true) &&
                !draft.webDavUrl.startsWith("http://", ignoreCase = true) ->
                "WebDAV URL must start with https:// or http://."
            draft.webDavUser.isBlank() -> "Enter your WebDAV username."
            else -> null
        }
    }

    val removingPassphrase = initial.encryptionPassphrase.isNotBlank() && encryptionPassphrase.isBlank()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        TaelGlassDialogSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.extraLarge
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Cloud Sync & Backup Settings", style = MaterialTheme.typography.titleLarge)

                if (!initial.credentialReadError.isNullOrBlank()) {
                    Text(
                        text = initial.credentialReadError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SyncProviderType.entries.forEach { type ->
                        FilterChip(
                            selected = provider == type,
                            onClick = {
                                provider = type
                                testMessage = null
                                validationError = null
                            },
                            label = { Text(type.label) }
                        )
                    }
                }

                when (provider) {
                    SyncProviderType.S3 -> {
                        AppPillTextField(
                            value = s3Endpoint,
                            onValueChange = {
                                s3Endpoint = it
                                validationError = null
                            },
                            placeholder = "Endpoint URL (https://<id>.r2.cloudflarestorage.com)",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                        )
                        AppPillTextField(
                            value = s3Bucket,
                            onValueChange = {
                                s3Bucket = it
                                validationError = null
                            },
                            placeholder = "Bucket Name"
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppPillTextField(
                                value = s3Region,
                                onValueChange = { s3Region = it },
                                placeholder = "Region (auto)",
                                modifier = Modifier.weight(1f)
                            )
                            AppPillTextField(
                                value = s3Prefix,
                                onValueChange = { s3Prefix = it },
                                placeholder = "Folder Prefix",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        AppPillTextField(
                            value = s3AccessKey,
                            onValueChange = {
                                s3AccessKey = it
                                validationError = null
                            },
                            placeholder = "Access Key ID"
                        )
                        AppPillTextField(
                            value = s3SecretKey,
                            onValueChange = {
                                s3SecretKey = it
                                validationError = null
                            },
                            placeholder = "Secret Access Key",
                            visualTransformation = if (showS3Secret) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            trailingIcon = {
                                IconButton(
                                    onClick = { showS3Secret = !showS3Secret },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    PrivacyEyeIcon(
                                        hidden = !showS3Secret,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        )
                    }

                    SyncProviderType.WEBDAV -> {
                        AppPillTextField(
                            value = webDavUrl,
                            onValueChange = {
                                webDavUrl = it
                                validationError = null
                            },
                            placeholder = "WebDAV Folder URL",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                        )
                        AppPillTextField(
                            value = webDavUser,
                            onValueChange = {
                                webDavUser = it
                                validationError = null
                            },
                            placeholder = "Username"
                        )
                        AppPillTextField(
                            value = webDavPassword,
                            onValueChange = { webDavPassword = it },
                            placeholder = "Password / App Password",
                            visualTransformation = if (showWebDavPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            trailingIcon = {
                                IconButton(
                                    onClick = { showWebDavPassword = !showWebDavPassword },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    PrivacyEyeIcon(
                                        hidden = !showWebDavPassword,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        )
                    }

                    SyncProviderType.NONE -> {
                        Text(
                            text = "All data stays strictly local on this device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (provider != SyncProviderType.NONE) {
                    HorizontalDivider()

                    Text("End-to-End Encryption (AES-256-GCM)", style = MaterialTheme.typography.titleSmall)
                    AppPillTextField(
                        value = encryptionPassphrase,
                        onValueChange = { encryptionPassphrase = it },
                        placeholder = "Encryption Passphrase (recommended)",
                        visualTransformation = if (showPassphrase) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(
                                onClick = { showPassphrase = !showPassphrase },
                                modifier = Modifier.size(34.dp)
                            ) {
                                PrivacyEyeIcon(
                                    hidden = !showPassphrase,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    )
                    Text(
                        text = "Encrypts your cloud ledger, backups, and receipt photos before upload. Use the exact same passphrase on all devices — if forgotten, encrypted cloud files cannot be recovered.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (removingPassphrase) {
                        Text(
                            text = "Warning: Clearing your passphrase disables encryption and will prevent decrypting existing encrypted cloud files until re-entered.",
                            style = MaterialTheme.typography.labelSmall,
                            color = moneyColors.warning
                        )
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sync on App Open",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(checked = syncOnLaunch, onCheckedChange = { syncOnLaunch = it })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Auto-Sync After Save",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(checked = syncAfterSave, onCheckedChange = { syncAfterSave = it })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Periodic Background Sync",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(checked = autoSync, onCheckedChange = { autoSync = it })
                    }

                    if (autoSync) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(1L, 6L, 12L, 24L).forEach { hrs ->
                                FilterChip(
                                    selected = intervalHours == hrs,
                                    onClick = { intervalHours = hrs },
                                    label = { Text("${hrs}h") }
                                )
                            }
                        }
                    }

                    HorizontalDivider()

                    Text("Auto Cloud Backup (keeps last 5)", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CloudBackupSchedule.entries.forEach { sched ->
                            FilterChip(
                                selected = backupSchedule == sched,
                                onClick = { backupSchedule = sched },
                                label = { Text(sched.label) }
                            )
                        }
                    }

                    OutlinedButton(
                        enabled = !testing,
                        onClick = {
                            val draft = currentDraft()
                            val err = validateDraft(draft)
                            if (err != null) {
                                validationError = err
                                testMessage = null
                                return@OutlinedButton
                            }
                            validationError = null
                            scope.launch {
                                testing = true
                                testMessage = null
                                try {
                                    val res = onTestConnection(draft)
                                    testIsError = res.isFailure
                                    testMessage = res.getOrElse { it.message ?: "Connection failed" }
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    testIsError = true
                                    testMessage = e.message ?: "Connection failed"
                                } finally {
                                    testing = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (testing) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Testing...")
                        } else {
                            Text("Test Connection")
                        }
                    }

                    testMessage?.takeIf { it.isNotBlank() }?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (testIsError) MaterialTheme.colorScheme.error
                            else moneyColors.income
                        )
                    }
                }

                validationError?.takeIf { it.isNotBlank() }?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = !testing,
                        onClick = {
                            val draft = currentDraft()
                            val err = validateDraft(draft)
                            if (err != null) {
                                validationError = err
                                return@Button
                            }
                            validationError = null
                            onSave(draft)
                        }
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}
