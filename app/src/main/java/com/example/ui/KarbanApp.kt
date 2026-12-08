package com.example.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.MusicOff
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.audio.KarbanAudioManager
import com.example.billing.PoolakeyBillingManager
import com.example.data.export.KarbanBackupPayload
import com.example.data.export.KarbanImportPreview
import com.example.data.export.PdfReportExporter
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.MonthlyReportSummary
import com.example.domain.model.ThemeMode
import com.example.notifications.AlarmScheduler
import com.example.notifications.NotificationHelper
import com.example.security.AppLockManager
import com.example.security.BiometricLockHelper
import com.example.ui.components.AppLockGate
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PrayerTimesScreen
import com.example.ui.screens.ProUpgradeScreen
import com.example.ui.screens.RecordEditorScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashIntroScreen
import com.example.ui.theme.karbanColors
import com.example.update.RemoteUpdateInfo
import com.example.update.UpdateCheckResult
import com.example.update.UpdateChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class KarbanTab(
    val titleFa: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("داشبورد", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    CALENDAR("تقویم", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    REPORTS("گزارش‌ها", Icons.Filled.Assessment, Icons.Outlined.Assessment),
    SETTINGS("تنظیمات", Icons.Filled.Settings, Icons.Outlined.Settings)
}

private enum class SecondaryRoute {
    NONE,
    PRAYER_TIMES,
    ABOUT,
    INTRO_REPLAY,
    PRO_UPGRADE
}

private data class EditorSession(
    val record: AttendanceRecord? = null,
    val initialDate: JalaliDate,
    val isLeaveMode: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KarbanApp(
    viewModel: KarbanViewModel,
    audioManager: KarbanAudioManager,
    billingManager: PoolakeyBillingManager,
    activity: FragmentActivity
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val colors = MaterialTheme.karbanColors

    val dashboardState by viewModel.dashboardUiState.collectAsStateWithLifecycle()
    val calendarState by viewModel.calendarUiState.collectAsStateWithLifecycle()
    val reportsState by viewModel.reportsUiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val settingsLoaded by viewModel.settingsLoaded.collectAsStateWithLifecycle()
    val isProUnlocked by viewModel.isProUnlocked.collectAsStateWithLifecycle()
    val proEntitlement by viewModel.proEntitlement.collectAsStateWithLifecycle()
    val customAlarms by viewModel.customAlarms.collectAsStateWithLifecycle()
    val customHolidays by viewModel.customHolidays.collectAsStateWithLifecycle()
    val today by viewModel.today.collectAsStateWithLifecycle()
    val todayPrayerTimes by viewModel.todayPrayerTimes.collectAsStateWithLifecycle()
    val billingState by billingManager.uiState.collectAsStateWithLifecycle()
    val isAmbientPlaying by audioManager.isAmbientPlaying.collectAsStateWithLifecycle()
    val audioErrorMessage by audioManager.audioErrorMessage.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(KarbanTab.DASHBOARD) }
    var secondaryRoute by remember { mutableStateOf(SecondaryRoute.NONE) }
    var editorSession by remember { mutableStateOf<EditorSession?>(null) }
    var showThemeMenu by remember { mutableStateOf(false) }

    var pendingCsvContent by remember { mutableStateOf<String?>(null) }
    var pendingExcelContent by remember { mutableStateOf<String?>(null) }
    var pendingPdfExport by remember { mutableStateOf<Pair<MonthlyReportSummary, String>?>(null) }
    var pendingRestorePayload by remember { mutableStateOf<KarbanBackupPayload?>(null) }
    var pendingImportPreview by remember { mutableStateOf<KarbanImportPreview?>(null) }

    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateStatusMessage by remember { mutableStateOf<String?>(null) }
    var availableUpdateInfo by remember { mutableStateOf<RemoteUpdateInfo?>(null) }

    // App lock state (evaluated on launch and background->foreground transition)
    var hasResolvedInitialLock by remember { mutableStateOf(false) }
    var isAppLocked by remember { mutableStateOf(false) }
    var lastBackgroundMillis by remember { mutableLongStateOf(0L) }
    val canUseBiometric = remember(context) { BiometricLockHelper.canUseBiometric(context) }

    var hasNotificationPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    var canScheduleExactAlarms by remember {
        mutableStateOf(AlarmScheduler.canScheduleExactAlarms(context))
    }

    LaunchedEffect(settingsLoaded, isProUnlocked, settings.appLock.isEnabled, settings.appLock.pinHash) {
        if (settingsLoaded && !hasResolvedInitialLock) {
            hasResolvedInitialLock = true
            if (isProUnlocked && settings.appLock.isEnabled && settings.appLock.hasPinConfigured) {
                isAppLocked = true
            }
        }
    }

    // Observe foreground/background lifecycle for audio + permissions + AppLock
    DisposableEffect(lifecycleOwner, isProUnlocked, settings.appLock) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    audioManager.onForegroundChanged(true)
                    hasNotificationPermission = NotificationHelper.hasNotificationPermission(context)
                    canScheduleExactAlarms = AlarmScheduler.canScheduleExactAlarms(context)
                    if (isProUnlocked &&
                        lastBackgroundMillis > 0L &&
                        AppLockManager.shouldLockOnResume(
                            lastBackgroundMillis = lastBackgroundMillis,
                            nowMillis = System.currentTimeMillis(),
                            settings = settings.appLock
                        )
                    ) {
                        isAppLocked = true
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    audioManager.onForegroundChanged(false)
                }
                Lifecycle.Event.ON_STOP -> {
                    lastBackgroundMillis = System.currentTimeMillis()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(settings.audio, isProUnlocked) {
        audioManager.updateSettings(settings.audio, isProUnlocked)
    }

    LaunchedEffect(settingsLoaded, settings.reminders) {
        if (settingsLoaded) {
            AlarmScheduler.syncAttendanceReminders(context, settings.reminders)
        }
    }

    LaunchedEffect(settingsLoaded, customAlarms, isProUnlocked) {
        if (settingsLoaded) {
            AlarmScheduler.syncCustomAlarms(context, customAlarms, isProUnlocked)
        }
    }

    LaunchedEffect(settingsLoaded, settings.prayer) {
        if (settingsLoaded) {
            AlarmScheduler.syncPrayerAlarms(context, settings.prayer)
        }
    }

    // Restore Cafe Bazaar purchases silently if configured & check remote update if configured
    LaunchedEffect(settingsLoaded) {
        if (settingsLoaded) {
            billingManager.connectAndRestoreIfAvailable { verified ->
                viewModel.saveProEntitlement(verified)
            }
            if (UpdateChecker.isRemoteUpdateConfigured) {
                when (
                    val res = UpdateChecker.checkForUpdates(
                        currentVersionCode = BuildConfig.VERSION_CODE,
                        lastCheckMillis = settings.updateState.lastCheckMillis,
                        dismissedVersionCode = settings.updateState.dismissedVersionCode,
                        forceManualCheck = false
                    )
                ) {
                    is UpdateCheckResult.UpdateAvailable -> {
                        availableUpdateInfo = res.info
                        viewModel.recordUpdateCheckTimestamp()
                    }
                    is UpdateCheckResult.UpToDate -> {
                        viewModel.recordUpdateCheckTimestamp()
                    }
                    else -> Unit
                }
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || NotificationHelper.hasNotificationPermission(context)
        scope.launch {
            snackbarHostState.showSnackbar(
                if (granted) "مجوز ارسال اعلان فعال شد."
                else "مجوز اعلان داده نشد؛ می‌توانید از تنظیمات سیستم آن را فعال کنید."
            )
        }
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val openExactAlarmSettings: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            runCatching { context.startActivity(intent) }
        }
    }

    // SAF Launcher for CSV Export (Free & Pro)
    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        val content = pendingCsvContent
        pendingCsvContent = null
        if (uri != null && content != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(content.toByteArray(Charsets.UTF_8))
                        } ?: error("دسترسی به فایل ممکن نشد")
                    }
                }
                if (result.isSuccess) audioManager.playSuccess() else audioManager.playWarning()
                snackbarHostState.showSnackbar(
                    if (result.isSuccess) "فایل گزارش CSV با موفقیت ذخیره شد."
                    else "خطا در ذخیره فایل گزارش."
                )
            }
        }
    }

    // SAF Launcher for PDF Export (Pro)
    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        val payload = pendingPdfExport
        pendingPdfExport = null
        if (uri != null && payload != null) {
            val (summary, periodTitle) = payload
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            PdfReportExporter.exportMonthlyPdf(
                                context = context,
                                outputStream = out,
                                summary = summary,
                                periodTitle = periodTitle,
                                dateFormat = settings.dateFormat,
                                settings = settings
                            )
                        } ?: error("دسترسی به فایل PDF ممکن نشد")
                    }
                }
                if (result.isSuccess) audioManager.playSuccess() else audioManager.playWarning()
                snackbarHostState.showSnackbar(
                    if (result.isSuccess) "گزارش PDF با موفقیت ذخیره شد."
                    else "خطا در تولید فایل PDF."
                )
            }
        }
    }

    // SAF Launcher for Excel XML Export (Pro)
    val createExcelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.ms-excel")
    ) { uri: Uri? ->
        val content = pendingExcelContent
        pendingExcelContent = null
        if (uri != null && content != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(content.toByteArray(Charsets.UTF_8))
                        } ?: error("دسترسی به فایل اکسل ممکن نشد")
                    }
                }
                if (result.isSuccess) audioManager.playSuccess() else audioManager.playWarning()
                snackbarHostState.showSnackbar(
                    if (result.isSuccess) "فایل سازگار با اکسل با موفقیت ذخیره شد."
                    else "خطا در ذخیره فایل اکسل."
                )
            }
        }
    }

    // SAF Launcher for JSON Backup
    val createJsonBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.buildJsonBackup()
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("خطا در نوشتن فایل پشتیبان")
                    }
                }
                if (result.isSuccess) audioManager.playSuccess() else audioManager.playWarning()
                snackbarHostState.showSnackbar(
                    if (result.isSuccess) "نسخه پشتیبان کامل JSON با موفقیت ذخیره شد."
                    else "خطا در ذخیره نسخه پشتیبان."
                )
            }
        }
    }

    // SAF Launcher for JSON Restore
    val openJsonRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val jsonResult = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText()
                        } ?: error("امکان خواندن فایل وجود ندارد")
                    }
                }
                jsonResult.fold(
                    onSuccess = { text ->
                        viewModel.parseBackupJson(text).fold(
                            onSuccess = { payload ->
                                pendingRestorePayload = payload
                            },
                            onFailure = {
                                audioManager.playWarning()
                                snackbarHostState.showSnackbar("ساختار فایل پشتیبان معتبر نیست.")
                            }
                        )
                    },
                    onFailure = {
                        audioManager.playWarning()
                        snackbarHostState.showSnackbar("خطا در خواندن فایل انتخاب‌شده.")
                    }
                )
            }
        }
    }

    // SAF Launcher for Pro Import (JSON / CSV / Excel XML)
    val openImportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val readRes = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText()
                        } ?: error("امکان خواندن فایل وجود ندارد")
                    }
                }
                readRes.fold(
                    onSuccess = { content ->
                        viewModel.parseImportedFile(content).fold(
                            onSuccess = { preview -> pendingImportPreview = preview },
                            onFailure = { err ->
                                audioManager.playWarning()
                                snackbarHostState.showSnackbar(err.message ?: "فایل انتخاب‌شده معتبر نیست.")
                            }
                        )
                    },
                    onFailure = {
                        audioManager.playWarning()
                        snackbarHostState.showSnackbar("خطا در خواندن فایل از حافظه گوشی.")
                    }
                )
            }
        }
    }

    // SAF Launcher for Pro Custom Background Audio
    val pickCustomAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val displayName = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
            }.getOrNull() ?: uri.lastPathSegment ?: "فایل صوتی انتخابی"

            audioManager.clearAudioError()
            viewModel.setCustomAudio(uri.toString(), displayName)
            audioManager.playSuccess()
            scope.launch {
                snackbarHostState.showSnackbar("موسیقی انتخابی «$displayName» تنظیم شد.")
            }
        }
    }

    pendingRestorePayload?.let { payload ->
        ConfirmActionDialog(
            title = "تایید بازیابی پشتیبان",
            message = "با بازیابی این فایل، داده‌های فعلی جایگزین می‌شوند (${PersianFormatters.toPersianDigits(payload.records.size)} رکورد). آیا ادامه می‌دهید؟",
            confirmText = "بازیابی اطلاعات",
            isDestructive = false,
            onConfirm = {
                pendingRestorePayload = null
                viewModel.applyBackup(payload) {
                    audioManager.playSuccess()
                    scope.launch {
                        snackbarHostState.showSnackbar("بازیابی اطلاعات با موفقیت انجام شد.")
                    }
                }
            },
            onDismiss = { pendingRestorePayload = null }
        )
    }

    pendingImportPreview?.let { preview ->
        val actionExplain = if (preview.replacesAllExistingData) {
            "این فایل از نوع «${preview.kind.titleFa}» است و با تایید شما، داده‌های فعلی جایگزین ${PersianFormatters.toPersianDigits(preview.records.size)} رکورد خواهند شد."
        } else {
            "این فایل از نوع «${preview.kind.titleFa}» است و ${PersianFormatters.toPersianDigits(preview.records.size)} رکورد معتبر از آن خوانده شد. آیا به سوابق شما اضافه شوند؟"
        }
        ConfirmActionDialog(
            title = "تایید وارد کردن فایل",
            message = actionExplain,
            confirmText = "وارد کردن داده‌ها",
            isDestructive = false,
            onConfirm = {
                pendingImportPreview = null
                viewModel.applyImportPreview(preview) {
                    audioManager.playSuccess()
                    scope.launch {
                        snackbarHostState.showSnackbar("اطلاعات فایل با موفقیت وارد شدند.")
                    }
                }
            },
            onDismiss = { pendingImportPreview = null }
        )
    }

    availableUpdateInfo?.let { updateInfo ->
        AlertDialog(
            onDismissRequest = {
                if (!updateInfo.forceUpdate) {
                    viewModel.dismissUpdateVersion(updateInfo.latestVersionCode)
                    availableUpdateInfo = null
                }
            },
            title = {
                Text(
                    text = "نسخه جدید کاربان منتشر شد (${PersianFormatters.toPersianDigits(updateInfo.latestVersionName)})",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = updateInfo.changelogFa.ifBlank {
                            "بهبودهای عملکردی و امکانات جدید در این نسخه اضافه شده است."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (!UpdateChecker.isBazaarStoreLinkConfigured) {
                        Text(
                            text = "نشانی صفحه کافه‌بازار هنوز تنظیم نشده است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val opened = UpdateChecker.openUpdateStorePage(context)
                        if (!opened) {
                            scope.launch {
                                snackbarHostState.showSnackbar("لینک صفحه به‌روزرسانی در تنظیمات انتشار ثبت نشده است.")
                            }
                        }
                        if (!updateInfo.forceUpdate) {
                            availableUpdateInfo = null
                        }
                    }
                ) {
                    Text("دریافت نسخه جدید")
                }
            },
            dismissButton = if (!updateInfo.forceUpdate) {
                {
                    TextButton(
                        onClick = {
                            viewModel.dismissUpdateVersion(updateInfo.latestVersionCode)
                            availableUpdateInfo = null
                        }
                    ) {
                        Text("بعداً")
                    }
                }
            } else null
        )
    }

    LaunchedEffect(Unit) {
        viewModel.refreshToday()
        NotificationHelper.ensureChannels(context)
    }

    // Wait briefly until DataStore resolves before showing UI so first-launch splash doesn't flicker
    if (!settingsLoaded) {
        Box(modifier = Modifier.fillMaxSize())
        return
    }

    // Pro App Lock overlay (takes precedence over everything after settings load)
    if (isProUnlocked && isAppLocked && settings.appLock.isEnabled && settings.appLock.hasPinConfigured) {
        AppLockGate(
            appLockSettings = settings.appLock,
            canUseBiometric = canUseBiometric,
            onUnlockSuccess = {
                isAppLocked = false
                lastBackgroundMillis = 0L
            },
            onRequestBiometric = { onErr ->
                BiometricLockHelper.launchBiometricPrompt(
                    activity = activity,
                    onSuccess = {
                        isAppLocked = false
                        lastBackgroundMillis = 0L
                    },
                    onError = onErr
                )
            },
            onResetPinWithRecovery = { newCreds ->
                viewModel.setNewAppLockPin(newCreds)
            }
        )
        return
    }

    // First launch Splash/Intro or manual Intro replay
    if (!settings.hasSeenIntro || secondaryRoute == SecondaryRoute.INTRO_REPLAY) {
        val isReplay = secondaryRoute == SecondaryRoute.INTRO_REPLAY
        BackHandler(enabled = isReplay) {
            secondaryRoute = SecondaryRoute.NONE
        }
        SplashIntroScreen(
            autoAdvanceOnFirstLaunch = !isReplay,
            onContinue = {
                audioManager.playClick()
                if (!settings.hasSeenIntro) {
                    viewModel.markIntroSeen()
                }
                secondaryRoute = SecondaryRoute.NONE
            }
        )
        return
    }

    // Record Editor overlay
    val activeEditor = editorSession
    if (activeEditor != null) {
        BackHandler { editorSession = null }
        RecordEditorScreen(
            existingRecord = activeEditor.record,
            initialDate = activeEditor.initialDate,
            initialIsLeaveMode = activeEditor.isLeaveMode,
            settings = settings,
            customHolidays = customHolidays,
            onSave = { record ->
                viewModel.saveRecord(record) {
                    audioManager.playSuccess()
                    editorSession = null
                    scope.launch {
                        snackbarHostState.showSnackbar("رکورد با موفقیت ذخیره شد.")
                    }
                }
            },
            onDelete = { id ->
                viewModel.deleteRecord(id) {
                    audioManager.playWarning()
                    editorSession = null
                    scope.launch {
                        snackbarHostState.showSnackbar("رکورد حذف شد.")
                    }
                }
            },
            onBack = {
                audioManager.playClick()
                editorSession = null
            }
        )
        return
    }

    // Secondary Routes: Prayer Times, About Us & Pro Upgrade
    when (secondaryRoute) {
        SecondaryRoute.PRAYER_TIMES -> {
            BackHandler { secondaryRoute = SecondaryRoute.NONE }
            PrayerTimesScreen(
                today = today,
                dateFormat = settings.dateFormat,
                prayerTimes = todayPrayerTimes,
                settings = settings.prayer,
                hasNotificationPermission = hasNotificationPermission,
                canScheduleExactAlarms = canScheduleExactAlarms,
                onRequestNotificationPermission = requestNotificationPermission,
                onOpenExactAlarmSettings = openExactAlarmSettings,
                onUpdateSettings = { transform ->
                    audioManager.playClick()
                    viewModel.updatePrayerSettings(transform)
                },
                onPreviewSound = { opt, vol ->
                    audioManager.playAlertPreview(opt, vol)
                },
                onBack = {
                    audioManager.playClick()
                    audioManager.stopPreview()
                    secondaryRoute = SecondaryRoute.NONE
                }
            )
            return
        }

        SecondaryRoute.ABOUT -> {
            BackHandler { secondaryRoute = SecondaryRoute.NONE }
            AboutScreen(
                onReplayIntro = {
                    audioManager.playClick()
                    secondaryRoute = SecondaryRoute.INTRO_REPLAY
                },
                onBack = {
                    audioManager.playClick()
                    secondaryRoute = SecondaryRoute.NONE
                }
            )
            return
        }

        SecondaryRoute.PRO_UPGRADE -> {
            BackHandler {
                billingManager.clearFeedback()
                secondaryRoute = SecondaryRoute.NONE
            }
            ProUpgradeScreen(
                entitlement = proEntitlement,
                isProUnlocked = isProUnlocked,
                billingState = billingState,
                onPurchaseClick = {
                    audioManager.playClick()
                    billingManager.purchasePro(activity.activityResultRegistry) { verified ->
                        viewModel.saveProEntitlement(verified)
                        audioManager.playSuccess()
                    }
                },
                onRestoreClick = {
                    audioManager.playClick()
                    billingManager.restorePurchases { verified ->
                        viewModel.saveProEntitlement(verified)
                        audioManager.playSuccess()
                    }
                },
                onBack = {
                    audioManager.playClick()
                    billingManager.clearFeedback()
                    secondaryRoute = SecondaryRoute.NONE
                }
            )
            return
        }

        SecondaryRoute.NONE, SecondaryRoute.INTRO_REPLAY -> Unit
    }

    if (currentTab != KarbanTab.DASHBOARD) {
        BackHandler { currentTab = KarbanTab.DASHBOARD }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.karban_icon_fg_1796648189034),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "کاربان • ${currentTab.titleFa}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.testTag("topbar_version_badge")
                                    ) {
                                        Text(
                                            text = "نسخه ${PersianFormatters.toPersianDigits(BuildConfig.VERSION_NAME)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "سازنده: جابر وجدانی",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("topbar_developer_credit")
                                )
                            }
                        }
                    },
                    actions = {
                        // Pro Crown / Status button
                        IconButton(
                            onClick = {
                                audioManager.playClick()
                                secondaryRoute = SecondaryRoute.PRO_UPGRADE
                            },
                            modifier = Modifier.testTag("topbar_pro_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WorkspacePremium,
                                contentDescription = if (isProUnlocked) "نسخه حرفه‌ای فعال" else "ارتقا به نسخه حرفه‌ای",
                                tint = colors.proGold
                            )
                        }

                        // Background audio mute/unmute button
                        IconButton(
                            onClick = {
                                audioManager.playClick()
                                viewModel.toggleAmbientAudio()
                            },
                            modifier = Modifier.testTag("topbar_audio_mute_button")
                        ) {
                            Icon(
                                imageVector = if (settings.audio.ambientEnabled) {
                                    Icons.Outlined.MusicNote
                                } else {
                                    Icons.Outlined.MusicOff
                                },
                                contentDescription = if (settings.audio.ambientEnabled) {
                                    "قطع موسیقی پس‌زمینه"
                                } else {
                                    "پخش موسیقی پس‌زمینه"
                                },
                                tint = if (settings.audio.ambientEnabled) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }

                        // Theme mode switcher button with 3-mode menu
                        Box {
                            IconButton(
                                onClick = {
                                    audioManager.playClick()
                                    showThemeMenu = true
                                },
                                modifier = Modifier.testTag("topbar_theme_button")
                            ) {
                                Icon(
                                    imageVector = when (settings.themeMode) {
                                        ThemeMode.LIGHT -> Icons.Outlined.LightMode
                                        ThemeMode.DARK -> Icons.Outlined.DarkMode
                                        ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
                                    },
                                    contentDescription = "تغییر پوسته (${settings.themeMode.titleFa})"
                                )
                            }
                            DropdownMenu(
                                expanded = showThemeMenu,
                                onDismissRequest = { showThemeMenu = false }
                            ) {
                                ThemeMode.entries.forEach { mode ->
                                    DropdownMenuItem(
                                        text = { Text(mode.titleFa) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = when (mode) {
                                                    ThemeMode.LIGHT -> Icons.Outlined.LightMode
                                                    ThemeMode.DARK -> Icons.Outlined.DarkMode
                                                    ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
                                                },
                                                contentDescription = null
                                            )
                                        },
                                        trailingIcon = {
                                            if (settings.themeMode == mode) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                        },
                                        onClick = {
                                            audioManager.playClick()
                                            viewModel.setThemeMode(mode)
                                            showThemeMenu = false
                                        },
                                        modifier = Modifier.testTag("theme_menu_${mode.name}")
                                    )
                                }
                            }
                        }

                        // About Karban button
                        IconButton(
                            onClick = {
                                audioManager.playClick()
                                secondaryRoute = SecondaryRoute.ABOUT
                            },
                            modifier = Modifier.testTag("topbar_about_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "درباره کاربان"
                            )
                        }
                    }
                )
            },
            floatingActionButton = {
                if (currentTab == KarbanTab.DASHBOARD || currentTab == KarbanTab.CALENDAR) {
                    FloatingActionButton(
                        onClick = {
                            audioManager.playClick()
                            val targetDate = if (currentTab == KarbanTab.CALENDAR) {
                                calendarState.selectedDate
                            } else {
                                today
                            }
                            editorSession = EditorSession(
                                record = null,
                                initialDate = targetDate,
                                isLeaveMode = false
                            )
                        },
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.testTag("main_fab_add")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "ثبت تردد جدید"
                        )
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        KarbanTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    audioManager.playClick()
                                    currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.titleFa
                                    )
                                },
                                label = { Text(tab.titleFa) },
                                modifier = Modifier.testTag("nav_tab_${tab.name}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        KarbanTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    audioManager.playClick()
                                    currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.titleFa
                                    )
                                },
                                label = { Text(tab.titleFa) },
                                modifier = Modifier.testTag("nav_rail_${tab.name}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentMod = Modifier.widthIn(max = 760.dp)
                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "tabTransition"
                    ) { tab ->
                        when (tab) {
                            KarbanTab.DASHBOARD -> DashboardScreen(
                                uiState = dashboardState,
                                isProUnlocked = isProUnlocked,
                                onQuickAddAttendance = { date ->
                                    audioManager.playClick()
                                    editorSession = EditorSession(null, date, isLeaveMode = false)
                                },
                                onQuickAddLeave = { date ->
                                    audioManager.playClick()
                                    editorSession = EditorSession(null, date, isLeaveMode = true)
                                },
                                onEditRecord = { record ->
                                    audioManager.playClick()
                                    editorSession = EditorSession(
                                        record = record,
                                        initialDate = record.date,
                                        isLeaveMode = record.recordType.name != "WORK"
                                    )
                                },
                                onDeleteRecord = { id ->
                                    viewModel.deleteRecord(id) {
                                        audioManager.playWarning()
                                        scope.launch { snackbarHostState.showSnackbar("رکورد حذف شد.") }
                                    }
                                },
                                onEnableDemoMode = {
                                    viewModel.setDemoMode(true) {
                                        audioManager.playSuccess()
                                        scope.launch {
                                            snackbarHostState.showSnackbar("داده‌های آزمایشی برای ماه جاری اضافه شدند.")
                                        }
                                    }
                                },
                                onOpenCalendar = {
                                    audioManager.playClick()
                                    currentTab = KarbanTab.CALENDAR
                                },
                                onOpenPrayerTimes = {
                                    audioManager.playClick()
                                    secondaryRoute = SecondaryRoute.PRAYER_TIMES
                                },
                                onOpenReports = {
                                    audioManager.playClick()
                                    currentTab = KarbanTab.REPORTS
                                },
                                onOpenProUpgrade = {
                                    audioManager.playClick()
                                    secondaryRoute = SecondaryRoute.PRO_UPGRADE
                                },
                                modifier = contentMod
                            )

                            KarbanTab.CALENDAR -> CalendarScreen(
                                uiState = calendarState,
                                onPrevMonth = {
                                    audioManager.playClick()
                                    viewModel.changeCalendarMonth(-1)
                                },
                                onNextMonth = {
                                    audioManager.playClick()
                                    viewModel.changeCalendarMonth(1)
                                },
                                onGoToday = {
                                    audioManager.playClick()
                                    viewModel.goToTodayInCalendar()
                                },
                                onSelectDate = {
                                    audioManager.playClick()
                                    viewModel.selectCalendarDate(it)
                                },
                                onToggleCustomHoliday = {
                                    audioManager.playClick()
                                    viewModel.toggleCustomHoliday(it)
                                },
                                onAddAttendanceForDate = { date ->
                                    audioManager.playClick()
                                    editorSession = EditorSession(null, date, isLeaveMode = false)
                                },
                                onAddLeaveForDate = { date ->
                                    audioManager.playClick()
                                    editorSession = EditorSession(null, date, isLeaveMode = true)
                                },
                                onEditRecord = { record ->
                                    audioManager.playClick()
                                    editorSession = EditorSession(
                                        record = record,
                                        initialDate = record.date,
                                        isLeaveMode = record.recordType.name != "WORK"
                                    )
                                },
                                onDeleteRecord = { id ->
                                    viewModel.deleteRecord(id) {
                                        audioManager.playWarning()
                                        scope.launch { snackbarHostState.showSnackbar("رکورد حذف شد.") }
                                    }
                                },
                                modifier = contentMod
                            )

                            KarbanTab.REPORTS -> ReportsScreen(
                                uiState = reportsState,
                                isProUnlocked = isProUnlocked,
                                onPrevMonth = {
                                    audioManager.playClick()
                                    viewModel.changeReportMonth(-1)
                                },
                                onNextMonth = {
                                    audioManager.playClick()
                                    viewModel.changeReportMonth(1)
                                },
                                onGoCurrentMonth = {
                                    audioManager.playClick()
                                    viewModel.goToCurrentMonthReport()
                                },
                                onExportCsv = { summary: MonthlyReportSummary ->
                                    audioManager.playClick()
                                    pendingCsvContent = viewModel.buildMonthlyCsv(summary, settings.dateFormat, settings)
                                    val fileName = "karban_report_${summary.year}_${summary.month.toString().padStart(2, '0')}.csv"
                                    createCsvLauncher.launch(fileName)
                                },
                                onExportPdf = { summary, periodTitle ->
                                    audioManager.playClick()
                                    if (!isProUnlocked) {
                                        secondaryRoute = SecondaryRoute.PRO_UPGRADE
                                    } else {
                                        pendingPdfExport = summary to periodTitle
                                        val fileName = "karban_report_${summary.year}_${summary.month.toString().padStart(2, '0')}.pdf"
                                        createPdfLauncher.launch(fileName)
                                    }
                                },
                                onExportExcel = { summary, periodTitle ->
                                    audioManager.playClick()
                                    if (!isProUnlocked) {
                                        secondaryRoute = SecondaryRoute.PRO_UPGRADE
                                    } else {
                                        pendingExcelContent = viewModel.buildMonthlyExcelXml(
                                            summary = summary,
                                            periodTitle = periodTitle,
                                            dateFormat = settings.dateFormat,
                                            workSettings = settings
                                        )
                                        val fileName = "karban_report_${summary.year}_${summary.month.toString().padStart(2, '0')}.xls"
                                        createExcelLauncher.launch(fileName)
                                    }
                                },
                                onRequestImportFile = {
                                    audioManager.playClick()
                                    if (!isProUnlocked) {
                                        secondaryRoute = SecondaryRoute.PRO_UPGRADE
                                    } else {
                                        openImportFileLauncher.launch(
                                            arrayOf(
                                                "application/json",
                                                "text/csv",
                                                "text/comma-separated-values",
                                                "application/vnd.ms-excel",
                                                "text/xml",
                                                "application/xml",
                                                "text/*"
                                            )
                                        )
                                    }
                                },
                                onOpenProUpgrade = {
                                    audioManager.playClick()
                                    secondaryRoute = SecondaryRoute.PRO_UPGRADE
                                },
                                onEditRecord = { record ->
                                    audioManager.playClick()
                                    editorSession = EditorSession(
                                        record = record,
                                        initialDate = record.date,
                                        isLeaveMode = record.recordType.name != "WORK"
                                    )
                                },
                                onDeleteRecord = { id ->
                                    viewModel.deleteRecord(id) {
                                        audioManager.playWarning()
                                        scope.launch { snackbarHostState.showSnackbar("رکورد حذف شد.") }
                                    }
                                },
                                modifier = contentMod
                            )

                            KarbanTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                today = today,
                                isProUnlocked = isProUnlocked,
                                customAlarms = customAlarms,
                                canUseBiometric = canUseBiometric,
                                isAmbientPlaying = isAmbientPlaying,
                                audioErrorMessage = audioErrorMessage,
                                isCheckingUpdate = isCheckingUpdate,
                                updateStatusMessage = updateStatusMessage,
                                hasNotificationPermission = hasNotificationPermission,
                                canScheduleExactAlarms = canScheduleExactAlarms,
                                onRequestNotificationPermission = requestNotificationPermission,
                                onOpenExactAlarmSettings = openExactAlarmSettings,
                                onSelectTheme = { mode ->
                                    audioManager.playClick()
                                    viewModel.setThemeMode(mode)
                                },
                                onSelectAppTheme = { opt ->
                                    audioManager.playClick()
                                    viewModel.setAppThemeOption(opt)
                                },
                                onSelectCornerStyle = { style ->
                                    audioManager.playClick()
                                    viewModel.setCornerStyle(style)
                                },
                                onToggleCompactCards = { compact ->
                                    audioManager.playClick()
                                    viewModel.setCompactCards(compact)
                                },
                                onUpdateAudio = viewModel::updateAudioSettings,
                                onPickCustomAudio = {
                                    audioManager.playClick()
                                    pickCustomAudioLauncher.launch(arrayOf("audio/*"))
                                },
                                onClearCustomAudio = {
                                    audioManager.playClick()
                                    audioManager.clearAudioError()
                                    viewModel.setCustomAudio(null, null)
                                },
                                onPlayPauseAmbient = {
                                    audioManager.playClick()
                                    if (isAmbientPlaying) audioManager.pauseAmbient() else audioManager.playAmbient()
                                },
                                onStopAmbient = {
                                    audioManager.playClick()
                                    audioManager.stopAmbient()
                                },
                                onUpdateReminders = viewModel::updateReminderSettings,
                                onSaveCustomAlarm = { alarm ->
                                    viewModel.saveCustomAlarm(alarm) {
                                        audioManager.playSuccess()
                                    }
                                },
                                onDeleteCustomAlarm = { alarmId ->
                                    AlarmScheduler.cancelCustomAlarmById(context, alarmId)
                                    viewModel.deleteCustomAlarm(alarmId) {
                                        audioManager.playWarning()
                                    }
                                },
                                onPreviewSound = { opt, vol ->
                                    audioManager.playAlertPreview(opt, vol)
                                },
                                onSetNewPin = { creds ->
                                    viewModel.setNewAppLockPin(creds)
                                    audioManager.playSuccess()
                                },
                                onToggleLockEnabled = viewModel::setAppLockEnabled,
                                onToggleBiometric = viewModel::setAppLockBiometric,
                                onUpdateLockTimeout = viewModel::setAppLockTimeout,
                                onOpenProUpgrade = {
                                    audioManager.playClick()
                                    secondaryRoute = SecondaryRoute.PRO_UPGRADE
                                },
                                onCheckForUpdate = {
                                    audioManager.playClick()
                                    isCheckingUpdate = true
                                    updateStatusMessage = null
                                    scope.launch {
                                        val res = UpdateChecker.checkForUpdates(
                                            currentVersionCode = BuildConfig.VERSION_CODE,
                                            forceManualCheck = true
                                        )
                                        isCheckingUpdate = false
                                        when (res) {
                                            UpdateCheckResult.Disabled -> {
                                                updateStatusMessage = "بررسی آنلاین نسخه جدید هنوز پیکربندی نشده است."
                                            }
                                            UpdateCheckResult.UpToDate -> {
                                                viewModel.recordUpdateCheckTimestamp()
                                                updateStatusMessage = "شما از آخرین نسخه کاربان استفاده می‌کنید."
                                            }
                                            is UpdateCheckResult.UpdateAvailable -> {
                                                viewModel.recordUpdateCheckTimestamp()
                                                availableUpdateInfo = res.info
                                            }
                                            is UpdateCheckResult.Failed -> {
                                                updateStatusMessage = res.messageFa
                                            }
                                            UpdateCheckResult.SkippedCooldown -> Unit
                                        }
                                    }
                                },
                                onOpenPrayerTimes = {
                                    audioManager.playClick()
                                    secondaryRoute = SecondaryRoute.PRAYER_TIMES
                                },
                                onOpenAbout = {
                                    audioManager.playClick()
                                    secondaryRoute = SecondaryRoute.ABOUT
                                },
                                onReplayIntro = {
                                    audioManager.playClick()
                                    secondaryRoute = SecondaryRoute.INTRO_REPLAY
                                },
                                onUpdateDailyRequiredMinutes = viewModel::updateDailyRequiredMinutes,
                                onUpdateExpectedStartMinutes = viewModel::updateExpectedStartMinutes,
                                onToggleWorkingDay = viewModel::toggleWorkingDay,
                                onToggleWeekendDay = viewModel::toggleWeekendDay,
                                onSetUseCustomSchedule = viewModel::setUseCustomSchedule,
                                onUpdateCustomScheduleDay = viewModel::updateCustomScheduleDay,
                                onUpdateOvertimeRule = viewModel::updateOvertimeRule,
                                onUpdateOvertimeThreshold = viewModel::updateOvertimeThreshold,
                                onSetCountHolidayAsOvertime = viewModel::setCountHolidayAsOvertime,
                                onUpdateAnnualLeaveQuota = viewModel::updateAnnualLeaveQuota,
                                onUpdateDateFormat = viewModel::updateDateFormat,
                                onExportJsonBackup = {
                                    audioManager.playClick()
                                    val fileName = "karban_backup_${today.key}.json"
                                    createJsonBackupLauncher.launch(fileName)
                                },
                                onRequestJsonRestore = {
                                    audioManager.playClick()
                                    openJsonRestoreLauncher.launch(arrayOf("application/json", "text/*"))
                                },
                                onRequestImportFile = {
                                    audioManager.playClick()
                                    if (!isProUnlocked) {
                                        secondaryRoute = SecondaryRoute.PRO_UPGRADE
                                    } else {
                                        openImportFileLauncher.launch(
                                            arrayOf(
                                                "application/json",
                                                "text/csv",
                                                "text/comma-separated-values",
                                                "application/vnd.ms-excel",
                                                "text/xml",
                                                "application/xml",
                                                "text/*"
                                            )
                                        )
                                    }
                                },
                                onToggleDemoMode = { enabled ->
                                    viewModel.setDemoMode(enabled) {
                                        if (enabled) audioManager.playSuccess() else audioManager.playWarning()
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (enabled) "حالت آزمایشی فعال شد."
                                                else "داده‌های آزمایشی حذف شدند."
                                            )
                                        }
                                    }
                                },
                                onDeleteAllData = {
                                    viewModel.deleteAllData {
                                        audioManager.playWarning()
                                        scope.launch {
                                            snackbarHostState.showSnackbar("تمام اطلاعات با موفقیت پاکسازی شد.")
                                        }
                                    }
                                },
                                modifier = contentMod
                            )
                        }
                    }
                }
            }
        }
    }
}
