package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.export.KarbanBackupPayload
import com.example.data.export.KarbanImportPreview
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.APP_VERSION_NAME
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.MonthlyReportSummary
import com.example.domain.model.RecordType
import com.example.domain.model.ThemeMode
import com.example.notifications.KarbanAlarmScheduler
import com.example.security.BiometricLockHelper
import com.example.ui.components.AppLockGate
import com.example.ui.components.BazaarRatingDialog
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.karbanCardColor
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PayrollScreen
import com.example.ui.screens.PrayerTimesScreen
import com.example.ui.screens.ProUpgradeScreen
import com.example.ui.screens.RecordEditorScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsCategory
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashIntroScreen
import com.example.ui.state.KarbanViewModel
import com.example.ui.theme.KarbanTheme
import com.example.ui.theme.LocalKarbanAppearance
import com.example.ui.theme.LocalKarbanColors
import com.example.update.UpdateChecker

private enum class KarbanTab(val labelFa: String, val icon: ImageVector) {
    DASHBOARD("خانه", Icons.Filled.Home),
    CALENDAR("تقویم", Icons.Filled.CalendarMonth),
    REPORTS("گزارش‌ها", Icons.Filled.BarChart),
    PAYROLL("حقوق و مزایا", Icons.Filled.AccountBalanceWallet),
    SETTINGS("تنظیمات", Icons.Filled.Settings),
}

private enum class SecondaryRoute {
    NONE,
    PRAYER_TIMES,
    ABOUT,
    PRO_UPGRADE,
    INTRO_REPLAY,
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

private data class EditorSession(
    val record: AttendanceRecord?,
    val initialDate: JalaliDate,
    val isLeaveMode: Boolean,
    val isManualMode: Boolean = false,
)

private data class PendingPdfExport(
    val summary: MonthlyReportSummary,
    val periodTitle: String,
)

@Composable
fun KarbanAppRoot(viewModel: KarbanViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isProUnlocked by viewModel.isProUnlocked.collectAsStateWithLifecycle()

    KarbanTheme(
        themeMode = settings.themeMode,
        appThemeOption = settings.appThemeOption,
        cornerStyle = settings.cornerStyle,
        compactCards = settings.compactCards,
        isProUnlocked = isProUnlocked,
        fontOption = settings.fontOption,
        fontScale = settings.fontScale,
    ) {
        KarbanShell(viewModel = viewModel)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KarbanShell(viewModel: KarbanViewModel) {
    val context = LocalContext.current
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val today by viewModel.today.collectAsStateWithLifecycle()
    val records by viewModel.records.collectAsStateWithLifecycle()
    val salarySnapshots by viewModel.salarySnapshots.collectAsStateWithLifecycle()
    val proAccessStatus by viewModel.proAccessStatus.collectAsStateWithLifecycle()
    val isProUnlocked = proAccessStatus.isProAccessible
    val collapsedCards by viewModel.collapsedCards.collectAsStateWithLifecycle()
    val customHolidays by viewModel.customHolidays.collectAsStateWithLifecycle()
    val customAlarms by viewModel.customAlarms.collectAsStateWithLifecycle()
    val todayPrayerTimes by viewModel.todayPrayerTimes.collectAsStateWithLifecycle()
    val isAmbientPlaying by viewModel.isAmbientPlaying.collectAsStateWithLifecycle()
    val billingState by viewModel.billingUiState.collectAsStateWithLifecycle()
    val availableUpdate by viewModel.availableUpdate.collectAsStateWithLifecycle()
    val shouldShowRatingPrompt by viewModel.shouldShowRatingPrompt.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val isAppLocked by viewModel.isAppLocked.collectAsStateWithLifecycle()
    val showSplashIntro by viewModel.showSplashIntro.collectAsStateWithLifecycle()

    val dashboardUiState by viewModel.dashboardUiState.collectAsStateWithLifecycle()
    val calendarUiState by viewModel.calendarUiState.collectAsStateWithLifecycle()
    val reportsUiState by viewModel.reportsUiState.collectAsStateWithLifecycle()
    val monthlyPayrolls by viewModel.monthlyPayrolls.collectAsStateWithLifecycle()
    val payrollUiState by viewModel.payrollUiState.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(KarbanTab.DASHBOARD) }
    var selectedSettingsCategory by remember { mutableStateOf<SettingsCategory?>(null) }
    var secondaryRoute by remember { mutableStateOf(SecondaryRoute.NONE) }
    var editorSession by remember { mutableStateOf<EditorSession?>(null) }
    var hasUnsavedEditorChanges by remember { mutableStateOf(false) }
    var showThemeMenu by remember { mutableStateOf(false) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var showUpdateDetailsDialog by remember { mutableStateOf(false) }
    var showExitConfirmDialog by remember { mutableStateOf(false) }

    var hasNotificationPermission by remember {
        mutableStateOf(KarbanAlarmScheduler.hasNotificationPermission(context))
    }

    var pendingRestorePayload by remember { mutableStateOf<KarbanBackupPayload?>(null) }
    var pendingImportPreview by remember { mutableStateOf<KarbanImportPreview?>(null) }

    var pendingTextContent by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingPdfExport by remember { mutableStateOf<PendingPdfExport?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotificationPermission = granted || KarbanAlarmScheduler.hasNotificationPermission(context)
        if (hasNotificationPermission) {
            viewModel.audioManager.playSuccess()
            viewModel.showSnackbar("مجوز نمایش اعلان اندروید فعال شد.")
            KarbanAlarmScheduler.rescheduleAll(context, settings, customAlarms, isProUnlocked)
            viewModel.onNotificationPermissionUpdated()
        } else {
            viewModel.audioManager.playWarning()
            viewModel.showSnackbar("مجوز اعلان رد شد؛ می‌توانید از تنظیمات سیستم آن را فعال کنید.")
        }
    }

    val openBazaarListing: (Boolean) -> Unit = { isRatingIntent ->
        val configuredUrl = UpdateChecker.bazaarStoreUrl
        val bazaarScheme = "bazaar://details?id=${context.packageName}"
        val launched = when {
            configuredUrl.isNotBlank() -> {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(configuredUrl))
                runCatching { context.startActivity(intent) }.isSuccess
            }
            else -> {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(bazaarScheme)).apply {
                    setPackage("com.farsitel.bazaar")
                }
                val resolvable = intent.resolveActivity(context.packageManager) != null
                resolvable && runCatching { context.startActivity(intent) }.isSuccess
            }
        }
        if (!launched) {
            viewModel.showSnackbar(
                if (isRatingIntent) {
                    "لینک کافه‌بازار تنظیم نشده یا برنامه بازار نصب نیست."
                } else {
                    "برای دریافت نسخه جدید، کافه‌بازار روی دستگاه نصب نیست یا لینک انتشار تنظیم نشده است."
                }
            )
        }
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            hasNotificationPermission = true
        }
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val pending = pendingTextContent
        pendingTextContent = null
        if (uri != null && pending != null) {
            viewModel.writeTextToUri(uri, pending.first, pending.second)
        }
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        val pending = pendingTextContent
        pendingTextContent = null
        if (uri != null && pending != null) {
            viewModel.writeTextToUri(uri, pending.first, pending.second)
        }
    }

    val createExcelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.ms-excel"),
    ) { uri ->
        val pending = pendingTextContent
        pendingTextContent = null
        if (uri != null && pending != null) {
            viewModel.writeTextToUri(uri, pending.first, pending.second)
        }
    }

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        val pending = pendingPdfExport
        pendingPdfExport = null
        if (uri != null && pending != null) {
            viewModel.writePdfToUri(uri, pending.summary, pending.periodTitle)
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        viewModel.readTextFromUri(uri) { result ->
            result.onSuccess { text ->
                runCatching { viewModel.parseBackupJson(text) }
                    .onSuccess { payload -> pendingRestorePayload = payload }
                    .onFailure {
                        viewModel.audioManager.playWarning()
                        viewModel.showSnackbar("ساختار فایل پشتیبان معتبر نیست.")
                    }
            }.onFailure { err ->
                viewModel.audioManager.playWarning()
                viewModel.showSnackbar(err.message ?: "خطا در خواندن فایل انتخاب‌شده.")
            }
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        viewModel.readTextFromUri(uri) { result ->
            result.onSuccess { text ->
                runCatching { viewModel.parseImportedFile(text) }
                    .onSuccess { preview -> pendingImportPreview = preview }
                    .onFailure { err ->
                        viewModel.audioManager.playWarning()
                        viewModel.showSnackbar(err.message?.ifBlank { null } ?: "فایل انتخاب‌شده معتبر نیست.")
                    }
            }.onFailure { err ->
                viewModel.audioManager.playWarning()
                viewModel.showSnackbar(err.message ?: "خطا در خواندن فایل انتخاب‌شده.")
            }
        }
    }

    val customAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.setCustomAudioUri(uri)
        }
    }

    // 1. App Lock Gate
    if (isProUnlocked && isAppLocked && settings.appLock.isEnabled && settings.appLock.hasActiveCredentialConfigured) {
        AppLockGate(
            appLockSettings = settings.appLock,
            onUnlockSuccess = viewModel::unlockApp,
            onResetPinWithRecovery = { creds ->
                viewModel.setNewAppLockPin(creds)
                viewModel.audioManager.playSuccess()
            },
            onResetPatternWithRecovery = { creds ->
                viewModel.setNewAppLockPattern(creds)
                viewModel.audioManager.playSuccess()
            },
            onUnlockAttemptFailed = viewModel::recordAppLockFailedAttempt,
        )
        return
    }

    // 2. First-launch Splash or Replay
    if (showSplashIntro || secondaryRoute == SecondaryRoute.INTRO_REPLAY) {
        val isReplay = secondaryRoute == SecondaryRoute.INTRO_REPLAY
        if (isReplay) {
            BackHandler {
                viewModel.audioManager.playClick()
                secondaryRoute = SecondaryRoute.NONE
            }
        }
        SplashIntroScreen(
            autoAdvanceOnFirstLaunch = !isReplay,
            onContinue = {
                viewModel.audioManager.playClick()
                if (showSplashIntro) viewModel.finishSplashIntro()
                secondaryRoute = SecondaryRoute.NONE
            },
        )
        return
    }

    // 3. Record Editor Overlay
    editorSession?.let { session ->
        RecordEditorScreen(
            existingRecord = session.record,
            initialDate = session.initialDate,
            initialIsLeaveMode = session.isLeaveMode,
            initialIsManualMode = session.isManualMode,
            settings = settings,
            customHolidays = customHolidays,
            existingRecords = records,
            salarySnapshots = salarySnapshots,
            onUnsavedStateChanged = { hasUnsavedEditorChanges = it },
            onSave = { rec ->
                viewModel.saveRecord(rec)
                viewModel.audioManager.playSuccess()
                hasUnsavedEditorChanges = false
                editorSession = null
                viewModel.showSnackbar("رکورد با موفقیت ذخیره شد.")
            },
            onDelete = { id ->
                viewModel.deleteRecord(id)
                viewModel.audioManager.playWarning()
                hasUnsavedEditorChanges = false
                editorSession = null
                viewModel.showSnackbar("رکورد حذف شد.")
            },
            onBack = {
                viewModel.audioManager.playClick()
                hasUnsavedEditorChanges = false
                editorSession = null
            },
        )
        return
    }

    // 4. Secondary Full-Screen Routes
    when (secondaryRoute) {
        SecondaryRoute.PRAYER_TIMES -> {
            PrayerTimesScreen(
                today = today,
                dateFormat = settings.dateFormat,
                prayerTimes = todayPrayerTimes,
                settings = settings.prayer,
                collapsedCards = collapsedCards,
                onToggleCardCollapsed = { cardId ->
                    viewModel.audioManager.playClick()
                    viewModel.toggleCardCollapsed(cardId)
                },
                hasNotificationPermission = hasNotificationPermission,
                onRequestNotificationPermission = requestNotificationPermission,
                onUpdateSettings = { transform ->
                    viewModel.audioManager.playClick()
                    viewModel.updatePrayerSettings(transform)
                },
                onPreviewSound = { opt, vol -> viewModel.audioManager.playAlertPreview(opt, vol) },
                onBack = {
                    viewModel.audioManager.playClick()
                    viewModel.audioManager.stopPreview()
                    secondaryRoute = SecondaryRoute.NONE
                },
            )
            return
        }
        SecondaryRoute.ABOUT -> {
            AboutScreen(
                onReplayIntro = {
                    viewModel.audioManager.playClick()
                    secondaryRoute = SecondaryRoute.INTRO_REPLAY
                },
                onBack = {
                    viewModel.audioManager.playClick()
                    secondaryRoute = SecondaryRoute.NONE
                },
            )
            return
        }
        SecondaryRoute.PRO_UPGRADE -> {
            ProUpgradeScreen(
                proStatus = proAccessStatus,
                billingState = billingState,
                onPurchaseClick = { activity ->
                    viewModel.audioManager.playClick()
                    viewModel.purchasePro(activity)
                },
                onRestoreClick = {
                    viewModel.audioManager.playClick()
                    viewModel.restoreProPurchase()
                },
                onBack = {
                    viewModel.audioManager.playClick()
                    viewModel.clearBillingFeedback()
                    secondaryRoute = SecondaryRoute.NONE
                },
            )
            return
        }
        else -> Unit
    }

    // Back press on secondary main tabs returns to Dashboard
    if (currentTab != KarbanTab.DASHBOARD) {
        BackHandler {
            viewModel.audioManager.playClick()
            currentTab = KarbanTab.DASHBOARD
        }
    }

    // Dialogs
    pendingRestorePayload?.let { payload ->
        ConfirmActionDialog(
            title = "تایید بازیابی پشتیبان",
            message = "با بازیابی این فایل، داده‌های فعلی جایگزین می‌شوند (${PersianFormatters.toPersianDigits(payload.records.size)} رکورد). آیا ادامه می‌دهید؟",
            confirmText = "بازیابی اطلاعات",
            isDestructive = false,
            onConfirm = {
                pendingRestorePayload = null
                viewModel.applyBackup(payload)
            },
            onDismiss = { pendingRestorePayload = null },
        )
    }

    pendingImportPreview?.let { preview ->
        val countText = PersianFormatters.toPersianDigits(preview.records.size)
        val msg = if (preview.replacesAllExistingData) {
            "این فایل از نوع «${preview.kind.labelFa}» است و با تایید شما، داده‌های فعلی جایگزین $countText رکورد خواهند شد."
        } else {
            "این فایل از نوع «${preview.kind.labelFa}» است و $countText رکورد معتبر از آن خوانده شد. آیا به سوابق شما اضافه شوند؟"
        }
        ConfirmActionDialog(
            title = "تایید وارد کردن فایل",
            message = msg,
            confirmText = "وارد کردن داده‌ها",
            isDestructive = false,
            onConfirm = {
                pendingImportPreview = null
                viewModel.applyImportPreview(preview)
            },
            onDismiss = { pendingImportPreview = null },
        )
    }

    if (showUpdateDetailsDialog) {
        availableUpdate?.let { update ->
            AlertDialog(
                onDismissRequest = {
                    showUpdateDetailsDialog = false
                    if (!update.forceUpdate) viewModel.dismissUpdateDialog()
                },
                containerColor = colors.surface,
                titleContentColor = colors.onSurface,
                shape = RoundedCornerShape(24.dp),
                title = {
                    Text(
                        text = "نسخه جدید کاربان (${PersianFormatters.toPersianDigits(update.latestVersionName)})",
                        fontWeight = FontWeight.Bold,
                    )
                },
                text = {
                    Text(
                        text = update.changelogFa.ifBlank { "بهبودهای عملکردی و امکانات جدید در این نسخه اضافه شده است." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showUpdateDetailsDialog = false
                            openBazaarListing(false)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                    ) {
                        Text("به‌روزرسانی در بازار", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    if (!update.forceUpdate) {
                        TextButton(
                            onClick = {
                                showUpdateDetailsDialog = false
                                viewModel.dismissUpdateDialog()
                            },
                        ) {
                            Text("بعداً", color = colors.primary)
                        }
                    }
                },
            )
        }
    }

    if (showExitConfirmDialog) {
        val exitMessage = if (hasUnsavedEditorChanges) {
            "تغییراتی در فرم ویرایش ذخیره نشده است. آیا مطمئن هستید که می‌خواهید از کاربان خارج شوید؟"
        } else {
            "آیا می‌خواهید از برنامه کاربان خارج شوید؟ تمامی اطلاعات ذخیره شده ایمن هستند."
        }
        ConfirmActionDialog(
            title = "خروج از برنامه",
            message = exitMessage,
            modifier = Modifier.testTag("exit_confirm_dialog"),
            confirmText = "خروج",
            dismissText = "ماندن",
            isDestructive = false,
            onConfirm = {
                showExitConfirmDialog = false
                context.findHostActivity()?.finish()
            },
            onDismiss = { showExitConfirmDialog = false },
        )
    }

    val isIdleForRatingPrompt = shouldShowRatingPrompt &&
        currentTab == KarbanTab.DASHBOARD &&
        secondaryRoute == SecondaryRoute.NONE &&
        editorSession == null &&
        pendingRestorePayload == null &&
        pendingImportPreview == null &&
        !showUpdateDetailsDialog &&
        !showExitConfirmDialog &&
        !isAppLocked &&
        !showSplashIntro

    if (isIdleForRatingPrompt) {
        BazaarRatingDialog(
            onSubmitInBazaar = { _, suppressForever ->
                viewModel.audioManager.playSuccess()
                viewModel.submitBazaarRating(suppressForever = suppressForever)
                openBazaarListing(true)
            },
            onDismissLater = { suppressForever ->
                viewModel.audioManager.playClick()
                viewModel.dismissRatingLater(suppressForever = suppressForever)
            },
        )
    }

    val canUseBiometric = remember(context) { BiometricLockHelper.canUseBiometric(context) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        com.example.ui.components.KarbanGlassBackdrop(modifier = Modifier.fillMaxSize())

        Scaffold(
            containerColor = if (appearance.useGlassBackdrop) Color.Transparent else colors.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = if (appearance.useGlassBackdrop) {
                                colors.glassSurfaceTop
                            } else {
                                karbanCardColor(colors, appearance)
                            },
                            titleContentColor = colors.onSurface,
                        ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.karban_logo),
                                contentDescription = "لوگوی کاربان",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp)),
                            )
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "کاربان • ${currentTab.labelFa}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Surface(
                                        color = colors.secondaryContainer,
                                        shape = RoundedCornerShape(6.dp),
                                    ) {
                                        Text(
                                            text = "نسخه ${PersianFormatters.toPersianDigits(APP_VERSION_NAME)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "سازنده: جابر وجدانی",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                viewModel.audioManager.playClick()
                                secondaryRoute = SecondaryRoute.PRO_UPGRADE
                            },
                            modifier = Modifier.testTag("topbar_pro_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WorkspacePremium,
                                contentDescription = when {
                                    proAccessStatus.isPersonalBuild -> "امکانات نسخه شخصی فعال"
                                    isProUnlocked -> "نسخه حرفه‌ای فعال"
                                    else -> "ارتقا به نسخه حرفه‌ای"
                                },
                                tint = colors.proGold,
                            )
                        }
                        IconButton(
                            onClick = {
                                val nextEnabled = !settings.audio.ambientEnabled
                                viewModel.audioManager.playClick()
                                viewModel.toggleAmbientAudio()
                                viewModel.showSnackbar(
                                    if (nextEnabled) "موسیقی آرام پس‌زمینه روشن شد." else "موسیقی پس‌زمینه خاموش شد."
                                )
                            },
                            modifier = Modifier.testTag("topbar_audio_toggle"),
                        ) {
                            Icon(
                                imageVector = if (settings.audio.ambientEnabled) {
                                    Icons.Filled.MusicNote
                                } else {
                                    Icons.Filled.MusicOff
                                },
                                contentDescription = if (settings.audio.ambientEnabled) {
                                    "قطع موسیقی پس‌زمینه"
                                } else {
                                    "پخش موسیقی پس‌زمینه"
                                },
                                tint = if (settings.audio.ambientEnabled) {
                                    colors.secondary
                                } else {
                                    colors.onSurfaceVariant
                                },
                            )
                        }
                        Box {
                            IconButton(
                                onClick = {
                                    viewModel.audioManager.playClick()
                                    showThemeMenu = true
                                },
                                modifier = Modifier.testTag("topbar_theme_menu_button"),
                            ) {
                                Icon(
                                    imageVector = when (settings.themeMode) {
                                        ThemeMode.LIGHT -> Icons.Filled.LightMode
                                        ThemeMode.DARK -> Icons.Filled.DarkMode
                                        ThemeMode.SYSTEM -> Icons.Filled.SettingsBrightness
                                    },
                                    contentDescription = "تغییر پوسته (${settings.themeMode.labelFa})",
                                    tint = colors.onSurface,
                                )
                            }
                            DropdownMenu(
                                expanded = showThemeMenu,
                                onDismissRequest = { showThemeMenu = false },
                            ) {
                                ThemeMode.entries.forEach { mode ->
                                    DropdownMenuItem(
                                        text = { Text(mode.labelFa) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = when (mode) {
                                                    ThemeMode.LIGHT -> Icons.Filled.LightMode
                                                    ThemeMode.DARK -> Icons.Filled.DarkMode
                                                    ThemeMode.SYSTEM -> Icons.Filled.SettingsBrightness
                                                },
                                                contentDescription = null,
                                            )
                                        },
                                        trailingIcon = {
                                            if (settings.themeMode == mode) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = "فعال",
                                                    tint = colors.secondary,
                                                )
                                            }
                                        },
                                        onClick = {
                                            viewModel.audioManager.playClick()
                                            viewModel.setThemeMode(mode)
                                            showThemeMenu = false
                                        },
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = {
                                viewModel.audioManager.playClick()
                                secondaryRoute = SecondaryRoute.ABOUT
                            },
                            modifier = Modifier.testTag("topbar_about_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = "درباره کاربان",
                                tint = colors.onSurface,
                            )
                        }
                        IconButton(
                            onClick = {
                                viewModel.audioManager.playClick()
                                showExitConfirmDialog = true
                            },
                            modifier = Modifier.testTag("topbar_exit_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "خروج از برنامه",
                                tint = colors.error,
                            )
                        }
                    },
                )
                    HorizontalDivider(
                        color = if (appearance.useGlassBackdrop) {
                            colors.glassBorderHighlight.copy(alpha = if (colors.isDarkSurface) 0.35f else 0.70f)
                        } else {
                            colors.outlineVariant
                        },
                    )
                }
            },
            bottomBar = {
                if (!useNavRail) {
                    Column {
                        HorizontalDivider(
                            color = if (appearance.useGlassBackdrop) {
                                colors.glassBorderHighlight.copy(alpha = if (colors.isDarkSurface) 0.42f else 0.78f)
                            } else {
                                colors.outlineVariant
                            },
                        )
                        NavigationBar(
                            containerColor = if (appearance.useGlassBackdrop) {
                                colors.glassSurfaceTop
                            } else {
                                karbanCardColor(colors, appearance)
                            },
                        ) {
                            KarbanTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        viewModel.audioManager.playClick()
                                        if (tab == KarbanTab.SETTINGS && currentTab == KarbanTab.SETTINGS) {
                                            selectedSettingsCategory = null
                                        }
                                        currentTab = tab
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.labelFa,
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.labelFa,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = colors.onSecondaryContainer,
                                        selectedTextColor = colors.primary,
                                        indicatorColor = colors.secondaryContainer,
                                        unselectedIconColor = colors.onSurfaceVariant,
                                        unselectedTextColor = colors.onSurfaceVariant,
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                                )
                            }
                        }
                    }
                }
            },
            floatingActionButton = {
                if (currentTab == KarbanTab.DASHBOARD || currentTab == KarbanTab.CALENDAR) {
                    FloatingActionButton(
                        onClick = {
                            viewModel.audioManager.playClick()
                            val targetDate = if (currentTab == KarbanTab.CALENDAR) {
                                calendarUiState.selectedDate
                            } else {
                                today
                            }
                            editorSession = EditorSession(
                                record = null,
                                initialDate = targetDate,
                                isLeaveMode = false,
                            )
                        },
                        containerColor = colors.secondary,
                        contentColor = colors.onSecondary,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("fab_add_record"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "ثبت تردد جدید",
                        )
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = karbanCardColor(colors, appearance),
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(modifier = Modifier.size(12.dp))
                        KarbanTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    viewModel.audioManager.playClick()
                                    if (tab == KarbanTab.SETTINGS && currentTab == KarbanTab.SETTINGS) {
                                        selectedSettingsCategory = null
                                    }
                                    currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.labelFa,
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.labelFa,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = colors.onSecondaryContainer,
                                    selectedTextColor = colors.primary,
                                    indicatorColor = colors.secondaryContainer,
                                    unselectedIconColor = colors.onSurfaceVariant,
                                    unselectedTextColor = colors.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(if (appearance.useGlassBackdrop) Color.Transparent else colors.background),
                ) {
                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(210)) togetherWith fadeOut(animationSpec = tween(140))
                        },
                        label = "karban_tab_transition",
                    ) { activeTab ->
                    when (activeTab) {
                        KarbanTab.DASHBOARD -> DashboardScreen(
                            uiState = dashboardUiState,
                            proStatus = proAccessStatus,
                            collapsedCards = collapsedCards,
                            salarySnapshots = salarySnapshots,
                            availableUpdate = availableUpdate,
                            onUpdateBazaarClick = {
                                viewModel.audioManager.playClick()
                                if (UpdateChecker.isBazaarStoreLinkConfigured) {
                                    openBazaarListing(false)
                                } else {
                                    showUpdateDetailsDialog = true
                                }
                            },
                            onDismissUpdateBanner = {
                                viewModel.audioManager.playClick()
                                viewModel.dismissUpdateDialog()
                            },
                            onToggleCardCollapsed = { cardId ->
                                viewModel.audioManager.playClick()
                                viewModel.toggleCardCollapsed(cardId)
                            },
                            onQuickAddAttendance = { date ->
                                viewModel.audioManager.playClick()
                                editorSession = EditorSession(null, date, isLeaveMode = false, isManualMode = false)
                            },
                            onQuickAddManualEntry = { date ->
                                viewModel.audioManager.playClick()
                                editorSession = EditorSession(null, date, isLeaveMode = false, isManualMode = true)
                            },
                            onQuickAddLeave = { date ->
                                viewModel.audioManager.playClick()
                                editorSession = EditorSession(null, date, isLeaveMode = true, isManualMode = false)
                            },
                            onEditRecord = { record ->
                                viewModel.audioManager.playClick()
                                editorSession = EditorSession(
                                    record = record,
                                    initialDate = record.date,
                                    isLeaveMode = record.recordType != RecordType.WORK,
                                    isManualMode = record.isManualEntry,
                                )
                            },
                            onDeleteRecord = { id ->
                                viewModel.deleteRecord(id)
                                viewModel.audioManager.playWarning()
                                viewModel.showSnackbar("رکورد حذف شد.")
                            },
                            onEnableDemoMode = {
                                viewModel.setDemoMode(true)
                                viewModel.audioManager.playSuccess()
                                viewModel.showSnackbar("داده‌های آزمایشی برای ماه جاری اضافه شدند.")
                            },
                            onOpenCalendar = {
                                viewModel.audioManager.playClick()
                                currentTab = KarbanTab.CALENDAR
                            },
                            onOpenPrayerTimes = {
                                viewModel.audioManager.playClick()
                                secondaryRoute = SecondaryRoute.PRAYER_TIMES
                            },
                            onOpenReports = {
                                viewModel.audioManager.playClick()
                                currentTab = KarbanTab.REPORTS
                            },
                            onOpenSalarySettings = {
                                viewModel.audioManager.playClick()
                                currentTab = KarbanTab.SETTINGS
                                selectedSettingsCategory = SettingsCategory.WORK_SCHEDULE
                            },
                            onOpenProUpgrade = {
                                viewModel.audioManager.playClick()
                                secondaryRoute = SecondaryRoute.PRO_UPGRADE
                            },
                            onUpdateChartStyle = { transform ->
                                viewModel.updateChartStyle(transform)
                            },
                            onExitAppRequest = {
                                viewModel.audioManager.playClick()
                                showExitConfirmDialog = true
                            },
                        )

                        KarbanTab.CALENDAR -> CalendarScreen(
                            uiState = calendarUiState,
                            collapsedCards = collapsedCards,
                            salarySnapshots = salarySnapshots,
                            onToggleCardCollapsed = { cardId ->
                                viewModel.audioManager.playClick()
                                viewModel.toggleCardCollapsed(cardId)
                            },
                            onPrevMonth = {
                                viewModel.audioManager.playClick()
                                viewModel.changeCalendarMonth(-1)
                            },
                            onNextMonth = {
                                viewModel.audioManager.playClick()
                                viewModel.changeCalendarMonth(1)
                            },
                            onGoToday = {
                                viewModel.audioManager.playClick()
                                viewModel.goToTodayInCalendar()
                            },
                            onSelectDate = { date ->
                                viewModel.audioManager.playClick()
                                viewModel.selectCalendarDate(date)
                            },
                            onToggleCustomHoliday = { date ->
                                viewModel.audioManager.playClick()
                                viewModel.toggleCustomHoliday(date)
                            },
                            onAddAttendanceForDate = { date ->
                                viewModel.audioManager.playClick()
                                editorSession = EditorSession(null, date, isLeaveMode = false, isManualMode = false)
                            },
                            onAddManualForDate = { date ->
                                viewModel.audioManager.playClick()
                                editorSession = EditorSession(null, date, isLeaveMode = false, isManualMode = true)
                            },
                            onAddLeaveForDate = { date ->
                                viewModel.audioManager.playClick()
                                editorSession = EditorSession(null, date, isLeaveMode = true, isManualMode = false)
                            },
                            onEditRecord = { record ->
                                viewModel.audioManager.playClick()
                                editorSession = EditorSession(
                                    record = record,
                                    initialDate = record.date,
                                    isLeaveMode = record.recordType != RecordType.WORK,
                                    isManualMode = record.isManualEntry,
                                )
                            },
                            onDeleteRecord = { id ->
                                viewModel.deleteRecord(id)
                                viewModel.audioManager.playWarning()
                                viewModel.showSnackbar("رکورد حذف شد.")
                            },
                        )

                        KarbanTab.REPORTS -> ReportsScreen(
                            uiState = reportsUiState,
                            isProUnlocked = isProUnlocked,
                            collapsedCards = collapsedCards,
                            allRecords = records,
                            salarySnapshots = salarySnapshots,
                            monthlyPayrolls = monthlyPayrolls,
                            onToggleCardCollapsed = { cardId ->
                                viewModel.audioManager.playClick()
                                viewModel.toggleCardCollapsed(cardId)
                            },
                            onPrevMonth = {
                                viewModel.audioManager.playClick()
                                viewModel.changeReportMonth(-1)
                            },
                            onNextMonth = {
                                viewModel.audioManager.playClick()
                                viewModel.changeReportMonth(1)
                            },
                            onGoCurrentMonth = {
                                viewModel.audioManager.playClick()
                                viewModel.goToCurrentMonthReport()
                            },
                            onExportCsv = { summary ->
                                viewModel.audioManager.playClick()
                                val csv = viewModel.buildMonthlyCsv(summary, settings.dateFormat, settings)
                                val filename = "karban_report_${summary.year}_${summary.month.toString().padStart(2, '0')}.csv"
                                pendingTextContent = csv to "فایل CSV گزارش ماهانه ذخیره شد."
                                createCsvLauncher.launch(filename)
                            },
                            onExportPdf = { summary, periodTitle ->
                                viewModel.audioManager.playClick()
                                if (!isProUnlocked) {
                                    secondaryRoute = SecondaryRoute.PRO_UPGRADE
                                } else {
                                    val filename = "karban_report_${summary.year}_${summary.month.toString().padStart(2, '0')}.pdf"
                                    pendingPdfExport = PendingPdfExport(summary, periodTitle)
                                    createPdfLauncher.launch(filename)
                                }
                            },
                            onExportExcel = { summary, periodTitle ->
                                viewModel.audioManager.playClick()
                                if (!isProUnlocked) {
                                    secondaryRoute = SecondaryRoute.PRO_UPGRADE
                                } else {
                                    val xml = viewModel.buildMonthlyExcelXml(summary, periodTitle, settings.dateFormat, settings)
                                    val filename = "karban_report_${summary.year}_${summary.month.toString().padStart(2, '0')}.xls"
                                    pendingTextContent = xml to "فایل اکسل گزارش ماهانه ذخیره شد."
                                    createExcelLauncher.launch(filename)
                                }
                            },
                            onRequestImportFile = {
                                viewModel.audioManager.playClick()
                                if (!isProUnlocked) {
                                    secondaryRoute = SecondaryRoute.PRO_UPGRADE
                                } else {
                                    importFileLauncher.launch(arrayOf("*/*"))
                                }
                            },
                            onOpenSalarySettings = {
                                viewModel.audioManager.playClick()
                                currentTab = KarbanTab.SETTINGS
                                selectedSettingsCategory = SettingsCategory.WORK_SCHEDULE
                            },
                            onOpenPayrollTab = {
                                viewModel.audioManager.playClick()
                                viewModel.selectPayrollYearMonth(reportsUiState.year, reportsUiState.month)
                                currentTab = KarbanTab.PAYROLL
                            },
                            onOpenProUpgrade = {
                                viewModel.audioManager.playClick()
                                secondaryRoute = SecondaryRoute.PRO_UPGRADE
                            },
                            onUpdateChartStyle = { transform ->
                                viewModel.updateChartStyle(transform)
                            },
                            onEditRecord = { record ->
                                viewModel.audioManager.playClick()
                                editorSession = EditorSession(
                                    record = record,
                                    initialDate = record.date,
                                    isLeaveMode = record.recordType != RecordType.WORK,
                                    isManualMode = record.isManualEntry,
                                )
                            },
                            onDeleteRecord = { id ->
                                viewModel.deleteRecord(id)
                                viewModel.audioManager.playWarning()
                                viewModel.showSnackbar("رکورد حذف شد.")
                            },
                        )

                        KarbanTab.PAYROLL -> PayrollScreen(
                            uiState = payrollUiState,
                            collapsedCards = collapsedCards,
                            onToggleCardCollapsed = { cardId ->
                                viewModel.audioManager.playClick()
                                viewModel.toggleCardCollapsed(cardId)
                            },
                            onPrevMonth = {
                                viewModel.audioManager.playClick()
                                viewModel.changePayrollMonth(-1)
                            },
                            onNextMonth = {
                                viewModel.audioManager.playClick()
                                viewModel.changePayrollMonth(1)
                            },
                            onGoCurrentMonth = {
                                viewModel.audioManager.playClick()
                                viewModel.goToCurrentMonthPayroll()
                            },
                            onSelectYearMonth = { yr, mo ->
                                viewModel.audioManager.playClick()
                                viewModel.selectPayrollYearMonth(yr, mo)
                            },
                            onUpdateEarningLine = { updatedLine, persistFixed ->
                                viewModel.audioManager.playClick()
                                viewModel.updateEarningLineDraft(updatedLine, persistFixed)
                            },
                            onUpdateDeductionLine = { updatedLine, persistFixed ->
                                viewModel.audioManager.playClick()
                                viewModel.updateDeductionLineDraft(updatedLine, persistFixed)
                            },
                            onRecalculateLive = {
                                viewModel.audioManager.playClick()
                                viewModel.recalculateCurrentMonthPayrollFromLive()
                            },
                            onSaveMonthlyPayroll = { notes ->
                                viewModel.saveCurrentMonthPayroll(notesOverride = notes, manuallyConfirmed = true)
                            },
                            onDeleteSavedPayroll = { id ->
                                viewModel.deleteSavedMonthlyPayroll(id)
                            },
                            onSaveEmployeeSettings = { empSettings ->
                                viewModel.updatePayrollEmployeeSettings { empSettings }
                            },
                            onSaveAnnualProfile = { profile ->
                                viewModel.saveAnnualLegalProfile(profile)
                            },
                            onResetAnnualProfile = { yr ->
                                viewModel.resetAnnualLegalProfileToDefault(yr)
                            },
                            isProUnlocked = isProUnlocked,
                            chartStyle = settings.chartStyle,
                            onUpdateChartStyle = { transform ->
                                viewModel.updateChartStyle(transform)
                            },
                            onOpenProUpgrade = {
                                viewModel.audioManager.playClick()
                                secondaryRoute = SecondaryRoute.PRO_UPGRADE
                            },
                        )

                        KarbanTab.SETTINGS -> SettingsScreen(
                            settings = settings,
                            today = today,
                            proStatus = proAccessStatus,
                            selectedCategory = selectedSettingsCategory,
                            onSelectCategory = { cat ->
                                viewModel.audioManager.playClick()
                                selectedSettingsCategory = cat
                            },
                            customAlarms = customAlarms,
                            salarySnapshots = salarySnapshots,
                            canUseBiometric = canUseBiometric,
                            isAmbientPlaying = isAmbientPlaying,
                            isCheckingUpdate = isCheckingUpdate,
                            hasNotificationPermission = hasNotificationPermission,
                            onRequestNotificationPermission = requestNotificationPermission,
                            onSelectTheme = { mode ->
                                viewModel.audioManager.playClick()
                                viewModel.setThemeMode(mode)
                            },
                            onSelectAppTheme = { opt ->
                                viewModel.audioManager.playClick()
                                viewModel.setAppThemeOption(opt)
                            },
                            onSelectFontOption = { opt ->
                                viewModel.audioManager.playClick()
                                viewModel.setFontOption(opt)
                            },
                            onSelectFontScale = { scale ->
                                viewModel.audioManager.playClick()
                                viewModel.setFontScale(scale)
                            },
                            onSelectCornerStyle = { style ->
                                viewModel.audioManager.playClick()
                                viewModel.setCornerStyle(style)
                            },
                            onToggleCompactCards = { compact ->
                                viewModel.audioManager.playClick()
                                viewModel.setCompactCards(compact)
                            },
                            onUpdateChartStyle = viewModel::updateChartStyle,
                            onResetChartStyle = {
                                viewModel.audioManager.playClick()
                                viewModel.resetChartStyle()
                            },
                            onUpdateAudio = viewModel::updateAudioSettings,
                            onPickCustomAudio = {
                                viewModel.audioManager.playClick()
                                customAudioLauncher.launch(arrayOf("audio/*"))
                            },
                            onClearCustomAudio = {
                                viewModel.audioManager.playClick()
                                viewModel.setCustomAudioUri(null)
                            },
                            onPlayPauseAmbient = {
                                viewModel.audioManager.playClick()
                                if (isAmbientPlaying) viewModel.audioManager.pauseAmbient()
                                else viewModel.audioManager.playAmbient()
                            },
                            onStopAmbient = {
                                viewModel.audioManager.playClick()
                                viewModel.audioManager.stopAmbient()
                            },
                            onUpdateReminders = viewModel::updateReminderSettings,
                            onSaveCustomAlarm = { alarm ->
                                viewModel.saveCustomAlarm(alarm)
                                viewModel.audioManager.playSuccess()
                            },
                            onDeleteCustomAlarm = { id ->
                                viewModel.deleteCustomAlarm(id)
                                viewModel.audioManager.playWarning()
                            },
                            onPreviewSound = { opt, vol ->
                                viewModel.audioManager.playAlertPreview(opt, vol)
                            },
                            onSetNewPin = { creds ->
                                viewModel.setNewAppLockPin(creds)
                                viewModel.audioManager.playSuccess()
                            },
                            onSetNewPattern = { creds ->
                                viewModel.setNewAppLockPattern(creds)
                                viewModel.audioManager.playSuccess()
                            },
                            onSelectLockMethod = { method ->
                                viewModel.audioManager.playClick()
                                viewModel.setAppLockMethod(method)
                            },
                            onToggleLockEnabled = viewModel::setAppLockEnabled,
                            onToggleBiometric = viewModel::setAppLockBiometric,
                            onUpdateLockTimeout = viewModel::setAppLockTimeout,
                            onUnlockAttemptFailed = viewModel::recordAppLockFailedAttempt,
                            onResetLockAttempts = viewModel::resetAppLockFailedAttempts,
                            onUpdateSalarySettings = { newSalary, effectiveDate, note ->
                                viewModel.updateSalarySettings(newSalary, effectiveDate, note)
                                viewModel.audioManager.playSuccess()
                            },
                            onDeleteSalarySnapshot = { id ->
                                viewModel.deleteSalarySnapshot(id)
                                viewModel.audioManager.playWarning()
                            },
                            onSetDebugProOverride = { enabled ->
                                viewModel.audioManager.playClick()
                                viewModel.setDebugProOverride(enabled)
                            },
                            onOpenProUpgrade = {
                                viewModel.audioManager.playClick()
                                secondaryRoute = SecondaryRoute.PRO_UPGRADE
                            },
                            onCheckForUpdate = {
                                viewModel.audioManager.playClick()
                                isCheckingUpdate = true
                                viewModel.checkForUpdatesManually()
                                isCheckingUpdate = false
                            },
                            onOpenPrayerTimes = {
                                viewModel.audioManager.playClick()
                                secondaryRoute = SecondaryRoute.PRAYER_TIMES
                            },
                            onOpenAbout = {
                                viewModel.audioManager.playClick()
                                secondaryRoute = SecondaryRoute.ABOUT
                            },
                            onReplayIntro = {
                                viewModel.audioManager.playClick()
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
                                viewModel.audioManager.playClick()
                                val json = viewModel.buildJsonBackup()
                                pendingTextContent = json to "فایل پشتیبان کامل JSON ذخیره شد."
                                createBackupLauncher.launch("karban_backup_${today.key}.json")
                            },
                            onRequestJsonRestore = {
                                viewModel.audioManager.playClick()
                                restoreBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            onRequestImportFile = {
                                viewModel.audioManager.playClick()
                                if (!isProUnlocked) {
                                    secondaryRoute = SecondaryRoute.PRO_UPGRADE
                                } else {
                                    importFileLauncher.launch(arrayOf("*/*"))
                                }
                            },
                            onToggleDemoMode = { enabled ->
                                viewModel.setDemoMode(enabled)
                                if (enabled) viewModel.audioManager.playSuccess()
                                else viewModel.audioManager.playWarning()
                                viewModel.showSnackbar(
                                    if (enabled) "حالت آزمایشی فعال شد." else "داده‌های آزمایشی حذف شدند.",
                                )
                            },
                            onDeleteAllData = viewModel::deleteAllData,
                        )
                    }
                    }
                }
            }
        }
    }
}
