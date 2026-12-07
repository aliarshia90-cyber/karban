package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.export.KarbanBackupPayload
import com.example.domain.jalali.JalaliDate
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.MonthlyReportSummary
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.RecordEditorScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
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

private data class EditorSession(
    val record: AttendanceRecord? = null,
    val initialDate: JalaliDate,
    val isLeaveMode: Boolean
)

@Composable
fun KarbanApp(
    viewModel: KarbanViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val dashboardState by viewModel.dashboardUiState.collectAsStateWithLifecycle()
    val calendarState by viewModel.calendarUiState.collectAsStateWithLifecycle()
    val reportsState by viewModel.reportsUiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val customHolidays by viewModel.customHolidays.collectAsStateWithLifecycle()
    val today by viewModel.today.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(KarbanTab.DASHBOARD) }
    var editorSession by remember { mutableStateOf<EditorSession?>(null) }

    var pendingCsvContent by remember { mutableStateOf<String?>(null) }
    var pendingRestorePayload by remember { mutableStateOf<KarbanBackupPayload?>(null) }

    // SAF Launcher for CSV Export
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
                snackbarHostState.showSnackbar(
                    if (result.isSuccess) "فایل گزارش CSV با موفقیت ذخیره شد."
                    else "خطا در ذخیره فایل گزارش."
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
                snackbarHostState.showSnackbar(
                    if (result.isSuccess) "نسخه پشتیبان JSON با موفقیت ذخیره شد."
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
                                snackbarHostState.showSnackbar("ساختار فایل پشتیبان معتبر نیست.")
                            }
                        )
                    },
                    onFailure = {
                        snackbarHostState.showSnackbar("خطا در خواندن فایل انتخاب‌شده.")
                    }
                )
            }
        }
    }

    pendingRestorePayload?.let { payload ->
        ConfirmActionDialog(
            title = "تایید بازیابی پشتیبان",
            message = "با بازیابی این فایل، داده‌های فعلی جایگزین می‌شوند (${payload.records.size} رکورد). آیا ادامه می‌دهید؟",
            confirmText = "بازیابی اطلاعات",
            isDestructive = false,
            onConfirm = {
                pendingRestorePayload = null
                viewModel.applyBackup(payload) {
                    scope.launch {
                        snackbarHostState.showSnackbar("بازیابی اطلاعات با موفقیت انجام شد.")
                    }
                }
            },
            onDismiss = { pendingRestorePayload = null }
        )
    }

    LaunchedEffect(Unit) {
        viewModel.refreshToday()
    }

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
                    editorSession = null
                    scope.launch {
                        snackbarHostState.showSnackbar("رکورد با موفقیت ذخیره شد.")
                    }
                }
            },
            onDelete = { id ->
                viewModel.deleteRecord(id) {
                    editorSession = null
                    scope.launch {
                        snackbarHostState.showSnackbar("رکورد حذف شد.")
                    }
                }
            },
            onBack = { editorSession = null }
        )
        return
    }

    if (currentTab != KarbanTab.DASHBOARD) {
        BackHandler { currentTab = KarbanTab.DASHBOARD }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                if (currentTab == KarbanTab.DASHBOARD || currentTab == KarbanTab.CALENDAR) {
                    FloatingActionButton(
                        onClick = {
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
                                onClick = { currentTab = tab },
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
                                onClick = { currentTab = tab },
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
                    when (currentTab) {
                        KarbanTab.DASHBOARD -> DashboardScreen(
                            uiState = dashboardState,
                            onQuickAddAttendance = { date ->
                                editorSession = EditorSession(null, date, isLeaveMode = false)
                            },
                            onQuickAddLeave = { date ->
                                editorSession = EditorSession(null, date, isLeaveMode = true)
                            },
                            onEditRecord = { record ->
                                editorSession = EditorSession(
                                    record = record,
                                    initialDate = record.date,
                                    isLeaveMode = record.recordType.name != "WORK"
                                )
                            },
                            onDeleteRecord = { id ->
                                viewModel.deleteRecord(id) {
                                    scope.launch { snackbarHostState.showSnackbar("رکورد حذف شد.") }
                                }
                            },
                            onEnableDemoMode = {
                                viewModel.setDemoMode(true) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("داده‌های آزمایشی برای ماه جاری اضافه شدند.")
                                    }
                                }
                            },
                            onOpenCalendar = { currentTab = KarbanTab.CALENDAR },
                            modifier = contentMod
                        )

                        KarbanTab.CALENDAR -> CalendarScreen(
                            uiState = calendarState,
                            onPrevMonth = { viewModel.changeCalendarMonth(-1) },
                            onNextMonth = { viewModel.changeCalendarMonth(1) },
                            onGoToday = { viewModel.goToTodayInCalendar() },
                            onSelectDate = { viewModel.selectCalendarDate(it) },
                            onToggleCustomHoliday = { viewModel.toggleCustomHoliday(it) },
                            onAddAttendanceForDate = { date ->
                                editorSession = EditorSession(null, date, isLeaveMode = false)
                            },
                            onAddLeaveForDate = { date ->
                                editorSession = EditorSession(null, date, isLeaveMode = true)
                            },
                            onEditRecord = { record ->
                                editorSession = EditorSession(
                                    record = record,
                                    initialDate = record.date,
                                    isLeaveMode = record.recordType.name != "WORK"
                                )
                            },
                            onDeleteRecord = { id ->
                                viewModel.deleteRecord(id) {
                                    scope.launch { snackbarHostState.showSnackbar("رکورد حذف شد.") }
                                }
                            },
                            modifier = contentMod
                        )

                        KarbanTab.REPORTS -> ReportsScreen(
                            uiState = reportsState,
                            onPrevMonth = { viewModel.changeReportMonth(-1) },
                            onNextMonth = { viewModel.changeReportMonth(1) },
                            onGoCurrentMonth = { viewModel.goToCurrentMonthReport() },
                            onExportCsv = { summary: MonthlyReportSummary ->
                                pendingCsvContent = viewModel.buildMonthlyCsv(summary, settings.dateFormat)
                                val fileName = "karban_report_${summary.year}_${summary.month.toString().padStart(2, '0')}.csv"
                                createCsvLauncher.launch(fileName)
                            },
                            onEditRecord = { record ->
                                editorSession = EditorSession(
                                    record = record,
                                    initialDate = record.date,
                                    isLeaveMode = record.recordType.name != "WORK"
                                )
                            },
                            onDeleteRecord = { id ->
                                viewModel.deleteRecord(id) {
                                    scope.launch { snackbarHostState.showSnackbar("رکورد حذف شد.") }
                                }
                            },
                            modifier = contentMod
                        )

                        KarbanTab.SETTINGS -> SettingsScreen(
                            settings = settings,
                            today = today,
                            onUpdateDailyRequiredMinutes = viewModel::updateDailyRequiredMinutes,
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
                                val fileName = "karban_backup_${today.key}.json"
                                createJsonBackupLauncher.launch(fileName)
                            },
                            onRequestJsonRestore = {
                                openJsonRestoreLauncher.launch(arrayOf("application/json", "text/*"))
                            },
                            onToggleDemoMode = { enabled ->
                                viewModel.setDemoMode(enabled) {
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
