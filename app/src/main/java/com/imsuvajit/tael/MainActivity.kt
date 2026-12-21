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
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.imsuvajit.tael.data.TransactionTypes
import com.imsuvajit.tael.sync.CloudCrypto
import com.imsuvajit.tael.sync.SyncProviderType
import com.imsuvajit.tael.ui.BitmapMemoryCache
import com.imsuvajit.tael.ui.BudgetEditorDialog
import com.imsuvajit.tael.ui.CategoryEditorDialog
import com.imsuvajit.tael.ui.ChartsTab
import com.imsuvajit.tael.ui.FilterFunnelIcon
import com.imsuvajit.tael.ui.HistoryTab
import com.imsuvajit.tael.ui.LiquidGlassBackdrop
import com.imsuvajit.tael.ui.LoanDetailDialog
import com.imsuvajit.tael.ui.LoanEditorDialog
import com.imsuvajit.tael.ui.LoanRepaymentDialog
import com.imsuvajit.tael.ui.LoansListDialog
import com.imsuvajit.tael.ui.LocalMoneyColors
import com.imsuvajit.tael.ui.OverviewTab
import com.imsuvajit.tael.ui.PrivacyEyeIcon
import com.imsuvajit.tael.ui.ReceiptViewerDialog
import com.imsuvajit.tael.ui.RecurringRuleEditorDialog
import com.imsuvajit.tael.ui.SettingsTab
import com.imsuvajit.tael.ui.SyncSettingsCard
import com.imsuvajit.tael.ui.TaelTheme
import com.imsuvajit.tael.ui.TransactionDetailsDialog
import com.imsuvajit.tael.ui.TransactionEditorDialog
import com.imsuvajit.tael.ui.WelcomeScreen
import com.imsuvajit.tael.ui.liquidGlassBorderBrush
import com.imsuvajit.tael.widget.QuickAddWidgetProvider
import java.io.File
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.launch

private fun overviewSubtitleFormatter(locale: Locale): DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, d MMM yyyy", locale)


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

    LiquidGlassBackdrop(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            color = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground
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
    val border = when {
        active -> null
        moneyColors.isLiquidGlass -> BorderStroke(1.dp, liquidGlassBorderBrush())
        else -> BorderStroke(1.dp, moneyColors.pillBorder)
    }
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
    val moneyColors = LocalMoneyColors.current
    Surface(
        color = if (moneyColors.isLiquidGlass) Color.Transparent else MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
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

    val moneyColors = LocalMoneyColors.current
    val pullSyncEnabled = syncConfig.provider != SyncProviderType.NONE && !isHistorySelecting

    LiquidGlassBackdrop(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = if (moneyColors.isLiquidGlass) Color.Transparent else MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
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
                val fabShape = RoundedCornerShape(18.dp)
                FloatingActionButton(
                    onClick = {
                        viewingTxId = null
                        editingTxId = null
                        startEditorAsDuplicate = false
                        newTxInitialType = TransactionTypes.EXPENSE
                        editorSessionId++
                        showNewTxDialog = true
                    },
                    shape = fabShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = if (moneyColors.isLiquidGlass) {
                        Modifier.border(BorderStroke(1.dp, liquidGlassBorderBrush()), fabShape)
                    } else {
                        Modifier
                    }
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add transaction")
                }
            }
        },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (moneyColors.isLiquidGlass) {
                    HorizontalDivider(
                        thickness = 1.25.dp,
                        color = moneyColors.glassHighlight.copy(alpha = 0.72f)
                    )
                }
                NavigationBar(
                    containerColor = if (moneyColors.isLiquidGlass) {
                        moneyColors.glassSurfaceElevated
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    tonalElevation = if (moneyColors.isLiquidGlass) 0.dp else 3.dp
                ) {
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
