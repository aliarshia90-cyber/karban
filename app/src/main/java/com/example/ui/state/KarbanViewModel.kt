package com.example.ui.state

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.audio.KarbanAudioManager
import com.example.billing.BillingManager
import com.example.billing.BillingStore
import com.example.billing.BillingUiState
import com.example.data.export.BackupAndExportManager
import com.example.data.export.KarbanBackupPayload
import com.example.data.export.KarbanImportPreview
import com.example.data.export.PdfReportExporter
import com.example.data.repository.AttendanceRepository
import com.example.domain.calculation.MonthlyPayrollDraft
import com.example.domain.calculation.PayrollCalculator
import com.example.domain.calculation.WorkCalculator
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.JalaliDateFormat
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AnnualLegalWageProfile
import com.example.domain.model.AppFontOption
import com.example.domain.model.AppFontScaleOption
import com.example.domain.model.AppThemeOption
import com.example.domain.model.AppearanceCornerStyle
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.AudioSettings
import com.example.domain.model.BazaarRatingPolicy
import com.example.domain.model.CardCollapseIds
import com.example.domain.model.ChartStyleSettings
import com.example.domain.model.CustomAlarm
import com.example.domain.model.CustomHoliday
import com.example.domain.model.DailyPrayerTimes
import com.example.domain.model.DeductionCalculationMode
import com.example.domain.model.LockMethod
import com.example.domain.model.MonthlyPayrollRecord
import com.example.domain.model.MonthlyReportSummary
import com.example.domain.model.OvertimeRule
import com.example.domain.model.PayrollCalculationMode
import com.example.domain.model.PayrollDeductionLine
import com.example.domain.model.PayrollEarningLine
import com.example.domain.model.PayrollEmployeeSettings
import com.example.domain.model.PrayerSettings
import com.example.domain.model.ProAccessStatus
import com.example.domain.model.ProEntitlement
import com.example.domain.model.RatingPromptState
import com.example.domain.model.ReminderSettings
import com.example.domain.model.SalarySettings
import com.example.domain.model.SalarySnapshot
import com.example.domain.model.ThemeMode
import com.example.domain.model.WorkSettings
import com.example.domain.payroll.AnnualLegalWageCatalog
import com.example.domain.pro.ProEntitlementVerifier
import com.example.notifications.KarbanAlarmScheduler
import com.example.security.AppLockManager
import com.example.security.GeneratedPatternCredentials
import com.example.security.GeneratedPinCredentials
import com.example.update.RemoteUpdateInfo
import com.example.update.UpdateCheckResult
import com.example.update.UpdateChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DashboardUiState(
    val today: JalaliDate,
    val settings: WorkSettings,
    val currentMonthSummary: MonthlyReportSummary,
    val remainingAnnualLeaveDays: Int,
    val totalRecordCount: Int,
    val todayPrayerTimes: DailyPrayerTimes?,
)

data class CalendarUiState(
    val today: JalaliDate,
    val year: Int,
    val month: Int,
    val selectedDate: JalaliDate,
    val monthRecords: List<AttendanceRecord>,
    val customHolidays: Map<String, CustomHoliday>,
    val settings: WorkSettings,
)

data class ReportsUiState(
    val year: Int,
    val month: Int,
    val summary: MonthlyReportSummary,
    val settings: WorkSettings,
)

data class PayrollUiState(
    val year: Int,
    val month: Int,
    val activePayroll: MonthlyPayrollRecord,
    val savedRecordForMonth: MonthlyPayrollRecord?,
    val hasUnsavedEdits: Boolean,
    val employeeSettings: PayrollEmployeeSettings,
    val annualProfile: AnnualLegalWageProfile,
    val allAnnualProfiles: List<AnnualLegalWageProfile>,
    val savedHistory: List<MonthlyPayrollRecord>,
    val settings: WorkSettings,
)

private data class YearMonth(val year: Int, val month: Int)

class KarbanViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val repository = AttendanceRepository(appContext)
    val audioManager = KarbanAudioManager(appContext)

    private val initialToday = JalaliDate.today()
    private val _today = MutableStateFlow(initialToday)
    val today: StateFlow<JalaliDate> = _today.asStateFlow()

    private val _calendarYm = MutableStateFlow(YearMonth(initialToday.year, initialToday.month))
    private val _selectedCalendarDate = MutableStateFlow(initialToday)
    private val _reportYm = MutableStateFlow(YearMonth(initialToday.year, initialToday.month))
    private val _payrollYm = MutableStateFlow(YearMonth(initialToday.year, initialToday.month))
    private val _payrollDraftByYm = MutableStateFlow<Map<YearMonth, MonthlyPayrollDraft>>(emptyMap())
    private val _payrollRecalcMonths = MutableStateFlow<Set<YearMonth>>(emptySet())

    val settings: StateFlow<WorkSettings> = repository.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        WorkSettings(),
    )

    val payrollEmployeeSettings: StateFlow<PayrollEmployeeSettings> =
        repository.payrollEmployeeSettingsFlow.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            PayrollEmployeeSettings(),
        )

    val proEntitlement: StateFlow<ProEntitlement> = repository.proEntitlementFlow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        ProEntitlement(),
    )

    val isDebugProOverride: StateFlow<Boolean> = repository.debugProOverrideFlow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        false,
    )

    val proAccessStatus: StateFlow<ProAccessStatus> = combine(
        proEntitlement,
        isDebugProOverride,
    ) { ent, debugOverride ->
        ProEntitlementVerifier.resolveProAccessStatus(
            entitlement = ent,
            isPersonalBuild = BuildConfig.KARBAN_PERSONAL_PRO,
            isDebugBuild = BuildConfig.DEBUG,
            isDebugOverrideRequested = debugOverride,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        ProEntitlementVerifier.resolveProAccessStatus(
            entitlement = ProEntitlement(),
            isPersonalBuild = BuildConfig.KARBAN_PERSONAL_PRO,
            isDebugBuild = BuildConfig.DEBUG,
            isDebugOverrideRequested = false,
        ),
    )

    val isProUnlocked: StateFlow<Boolean> = proAccessStatus
        .map { it.isProAccessible }
        .stateIn(viewModelScope, SharingStarted.Eagerly, BuildConfig.KARBAN_PERSONAL_PRO)

    val collapsedCards: StateFlow<Set<String>> = repository.collapsedCardsFlow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        CardCollapseIds.ALL_DEFAULT_COLLAPSED,
    )

    val ratingState: StateFlow<RatingPromptState> = repository.ratingStateFlow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        RatingPromptState(),
    )

    val records: StateFlow<List<AttendanceRecord>> = repository.recordsFlow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        emptyList(),
    )

    private val holidaysList: StateFlow<List<CustomHoliday>> = repository.holidaysFlow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        emptyList(),
    )

    val customHolidays: StateFlow<Map<String, CustomHoliday>> = holidaysList
        .combine(_today) { list, _ -> list.associateBy { it.dateKey } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val customAlarms: StateFlow<List<CustomAlarm>> = repository.alarmsFlow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        emptyList(),
    )

    val salarySnapshots: StateFlow<List<SalarySnapshot>> = repository.salarySnapshotsFlow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        emptyList(),
    )

    val monthlyPayrolls: StateFlow<List<MonthlyPayrollRecord>> = repository.monthlyPayrollsFlow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        emptyList(),
    )

    val annualLegalRates: StateFlow<List<AnnualLegalWageProfile>> = repository.annualLegalRatesFlow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        AnnualLegalWageCatalog.allDefaultProfiles(),
    )

    private val _todayPrayerTimes = MutableStateFlow<DailyPrayerTimes?>(null)
    val todayPrayerTimes: StateFlow<DailyPrayerTimes?> = _todayPrayerTimes.asStateFlow()

    val isAmbientPlaying: StateFlow<Boolean> = audioManager.isAmbientPlaying

    private val billingManager = BillingManager(
        context = appContext,
        scope = viewModelScope,
        onVerifiedEntitlement = { verified ->
            repository.saveProEntitlement(verified)
        },
        getCurrentEntitlement = { proEntitlement.value },
        onEntitlementRevoked = {
            if (!BuildConfig.KARBAN_PERSONAL_PRO) {
                repository.clearProEntitlement()
            }
        },
    )
    val billingUiState: StateFlow<BillingUiState> = billingManager.uiState

    private val _availableUpdate = MutableStateFlow<RemoteUpdateInfo?>(null)
    val availableUpdate: StateFlow<RemoteUpdateInfo?> = _availableUpdate.asStateFlow()

    private val _ratingDismissedThisSession = MutableStateFlow(false)
    val shouldShowRatingPrompt: StateFlow<Boolean> = combine(
        ratingState,
        _ratingDismissedThisSession,
    ) { state, dismissedThisSession ->
        !dismissedThisSession && BazaarRatingPolicy.shouldShowPrompt(state)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isAppLocked = MutableStateFlow(false)
    val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()

    private val _showSplashIntro = MutableStateFlow(false)
    val showSplashIntro: StateFlow<Boolean> = _showSplashIntro.asStateFlow()

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    private var initialStateChecked = false
    private var lastBackgroundMillis = 0L

    val dashboardUiState: StateFlow<DashboardUiState> = combine(
        _today,
        settings,
        records,
        _todayPrayerTimes,
    ) { todayVal, s, allRecords, prayer ->
        val monthRecords = allRecords.filter { it.date.year == todayVal.year && it.date.month == todayVal.month }
        val yearRecords = allRecords.filter { it.date.year == todayVal.year }
        val summary = WorkCalculator.summarizeMonth(todayVal.year, todayVal.month, monthRecords, s)
        val remaining = WorkCalculator.remainingAnnualLeaveDays(yearRecords, s)
        DashboardUiState(
            today = todayVal,
            settings = s,
            currentMonthSummary = summary,
            remainingAnnualLeaveDays = remaining,
            totalRecordCount = allRecords.size,
            todayPrayerTimes = prayer,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        DashboardUiState(
            today = initialToday,
            settings = WorkSettings(),
            currentMonthSummary = WorkCalculator.summarizeMonth(
                initialToday.year,
                initialToday.month,
                emptyList(),
            ),
            remainingAnnualLeaveDays = 26,
            totalRecordCount = 0,
            todayPrayerTimes = null,
        ),
    )

    val calendarUiState: StateFlow<CalendarUiState> = combine(
        _today,
        _calendarYm,
        _selectedCalendarDate,
        records,
        customHolidays,
        settings,
    ) { arr ->
        val todayVal = arr[0] as JalaliDate
        val ym = arr[1] as YearMonth
        val selected = arr[2] as JalaliDate
        @Suppress("UNCHECKED_CAST")
        val allRecords = arr[3] as List<AttendanceRecord>
        @Suppress("UNCHECKED_CAST")
        val holidays = arr[4] as Map<String, CustomHoliday>
        val s = arr[5] as WorkSettings
        val monthRecords = allRecords.filter { it.date.year == ym.year && it.date.month == ym.month }
        CalendarUiState(
            today = todayVal,
            year = ym.year,
            month = ym.month,
            selectedDate = selected,
            monthRecords = monthRecords,
            customHolidays = holidays,
            settings = s,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        CalendarUiState(
            today = initialToday,
            year = initialToday.year,
            month = initialToday.month,
            selectedDate = initialToday,
            monthRecords = emptyList(),
            customHolidays = emptyMap(),
            settings = WorkSettings(),
        ),
    )

    val reportsUiState: StateFlow<ReportsUiState> = combine(
        _reportYm,
        records,
        settings,
    ) { ym, allRecords, s ->
        val monthRecords = allRecords.filter { it.date.year == ym.year && it.date.month == ym.month }
        ReportsUiState(
            year = ym.year,
            month = ym.month,
            summary = WorkCalculator.summarizeMonth(ym.year, ym.month, monthRecords, s),
            settings = s,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        ReportsUiState(
            year = initialToday.year,
            month = initialToday.month,
            summary = WorkCalculator.summarizeMonth(initialToday.year, initialToday.month, emptyList()),
            settings = WorkSettings(),
        ),
    )

    private val defaultInitialAnnualProfile = AnnualLegalWageCatalog.defaultProfileForYear(initialToday.year)
    private val defaultInitialPayroll = PayrollCalculator.calculateMonthlyPayroll(
        jalaliYear = initialToday.year,
        jalaliMonth = initialToday.month,
        records = emptyList(),
        workSettings = WorkSettings(),
        salarySnapshots = emptyList(),
        employeeSettings = PayrollEmployeeSettings(),
        annualProfile = defaultInitialAnnualProfile,
    )

    val payrollUiState: StateFlow<PayrollUiState> = combine(
        _payrollYm,
        records,
        settings,
        salarySnapshots,
        payrollEmployeeSettings,
        annualLegalRates,
        monthlyPayrolls,
        _payrollDraftByYm,
        _payrollRecalcMonths,
    ) { arr ->
        val ym = arr[0] as YearMonth
        @Suppress("UNCHECKED_CAST")
        val allRecords = arr[1] as List<AttendanceRecord>
        val workSettings = arr[2] as WorkSettings
        @Suppress("UNCHECKED_CAST")
        val snaps = arr[3] as List<SalarySnapshot>
        val empSettings = arr[4] as PayrollEmployeeSettings
        @Suppress("UNCHECKED_CAST")
        val annualList = arr[5] as List<AnnualLegalWageProfile>
        @Suppress("UNCHECKED_CAST")
        val savedList = arr[6] as List<MonthlyPayrollRecord>
        @Suppress("UNCHECKED_CAST")
        val draftsMap = arr[7] as Map<YearMonth, MonthlyPayrollDraft>
        @Suppress("UNCHECKED_CAST")
        val recalcSet = arr[8] as Set<YearMonth>

        val empId = empSettings.employeeId.ifBlank { "default" }
        val savedForMonth = savedList.firstOrNull {
            it.employeeId.ifBlank { "default" } == empId &&
                it.jalaliYear == ym.year &&
                it.jalaliMonth == ym.month
        }
        val annualForYear = annualList.firstOrNull { it.jalaliYear == ym.year }
            ?: AnnualLegalWageCatalog.defaultProfileForYear(ym.year)
        val draft = draftsMap[ym]
        val hasDraft = draft != null && (
            draft.earningsOverrides.isNotEmpty() ||
                draft.deductionsOverrides.isNotEmpty() ||
                draft.notes.isNotBlank()
            )

        val activePayroll = if (savedForMonth != null && !hasDraft && ym !in recalcSet) {
            savedForMonth
        } else {
            val baseDraft = if (draft != null) {
                draft
            } else if (savedForMonth != null) {
                MonthlyPayrollDraft(
                    earningsOverrides = savedForMonth.earnings.associateBy { it.type },
                    deductionsOverrides = savedForMonth.deductions.associateBy { it.type },
                    notes = savedForMonth.notes,
                )
            } else {
                MonthlyPayrollDraft()
            }
            PayrollCalculator.calculateMonthlyPayroll(
                jalaliYear = ym.year,
                jalaliMonth = ym.month,
                records = allRecords,
                workSettings = workSettings,
                salarySnapshots = snaps,
                employeeSettings = empSettings,
                annualProfile = annualForYear,
                draft = baseDraft,
                existingRecordId = savedForMonth?.id ?: 0L,
                isSavedSnapshot = false,
                isManuallyConfirmed = false,
            )
        }

        PayrollUiState(
            year = ym.year,
            month = ym.month,
            activePayroll = activePayroll,
            savedRecordForMonth = savedForMonth,
            hasUnsavedEdits = hasDraft || (savedForMonth != null && ym in recalcSet),
            employeeSettings = empSettings,
            annualProfile = annualForYear,
            allAnnualProfiles = annualList,
            savedHistory = savedList,
            settings = workSettings,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        PayrollUiState(
            year = initialToday.year,
            month = initialToday.month,
            activePayroll = defaultInitialPayroll,
            savedRecordForMonth = null,
            hasUnsavedEdits = false,
            employeeSettings = PayrollEmployeeSettings(),
            annualProfile = defaultInitialAnnualProfile,
            allAnnualProfiles = AnnualLegalWageCatalog.allDefaultProfiles(),
            savedHistory = emptyList(),
            settings = WorkSettings(),
        ),
    )

    init {
        viewModelScope.launch {
            repository.ensureCollapsedByDefaultMigration()
            repository.recordAppLaunch()

            val s = repository.getSettings()
            val ent = repository.getProEntitlement()
            val debugOverride = if (BuildConfig.DEBUG && !BuildConfig.KARBAN_PERSONAL_PRO) {
                repository.debugProOverrideFlow.first()
            } else {
                false
            }
            val proAccessible = ProEntitlementVerifier.resolveProAccessStatus(
                entitlement = ent,
                isPersonalBuild = BuildConfig.KARBAN_PERSONAL_PRO,
                isDebugBuild = BuildConfig.DEBUG,
                isDebugOverrideRequested = debugOverride,
            ).isProAccessible
            if (!initialStateChecked) {
                initialStateChecked = true
                _isAppLocked.value = proAccessible && s.appLock.isEnabled && s.appLock.hasActiveCredentialConfigured
                _showSplashIntro.value = !s.hasSeenIntro
            }
            _todayPrayerTimes.value = repository.getOrCalculatePrayerTimes(_today.value, s.prayer)
            _isInitialized.value = true
            if (!BuildConfig.KARBAN_PERSONAL_PRO) {
                billingManager.startAndRefresh()
            }
            checkForUpdatesIfDue(forceManualCheck = false)
        }

        // Sync audio settings
        viewModelScope.launch {
            combine(settings, isProUnlocked) { s, pro -> s.audio to pro }
                .collect { (audio, pro) ->
                    audioManager.updateSettings(audio, pro)
                }
        }

        // Collect audio error notifications
        viewModelScope.launch {
            audioManager.audioErrorMessage.collect { msg ->
                if (!msg.isNullOrBlank()) {
                    showSnackbar(msg)
                    audioManager.clearAudioError()
                }
            }
        }

        // Recalculate prayer times when date or prayer settings change
        viewModelScope.launch {
            combine(_today, settings) { d, s -> d to s.prayer }
                .collect { (d, prayer) ->
                    _todayPrayerTimes.value = repository.getOrCalculatePrayerTimes(d, prayer)
                }
        }

        // Reschedule system alarms whenever settings/alarms/pro change
        viewModelScope.launch {
            combine(settings, customAlarms, isProUnlocked) { s, alarms, pro ->
                Triple(s, alarms, pro)
            }.collect { (s, alarms, pro) ->
                KarbanAlarmScheduler.rescheduleAll(appContext, s, alarms, pro)
            }
        }
    }

    fun onForegroundChanged(inForeground: Boolean) {
        audioManager.onForegroundChanged(inForeground)
        if (!inForeground) {
            lastBackgroundMillis = System.currentTimeMillis()
        } else {
            val currentSettings = settings.value
            if (isProUnlocked.value &&
                lastBackgroundMillis > 0L &&
                AppLockManager.shouldLockOnResume(
                    lastBackgroundMillis = lastBackgroundMillis,
                    nowMillis = System.currentTimeMillis(),
                    settings = currentSettings.appLock,
                )
            ) {
                _isAppLocked.value = true
            }
            checkForUpdatesIfDue(forceManualCheck = false)
        }
    }

    fun showSnackbar(msg: String) {
        _snackbarMessage.value = msg
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun unlockApp() {
        _isAppLocked.value = false
        mutateSettings { s ->
            if (s.appLock.failedAttempts != 0 || s.appLock.lockoutUntilMillis != 0L) {
                s.copy(appLock = AppLockManager.resetFailedAttempts(s.appLock))
            } else {
                s
            }
        }
    }

    fun recordAppLockFailedAttempt() = mutateSettings { s ->
        s.copy(appLock = AppLockManager.recordFailedAttempt(s.appLock))
    }

    fun resetAppLockFailedAttempts() = mutateSettings { s ->
        if (s.appLock.failedAttempts != 0 || s.appLock.lockoutUntilMillis != 0L) {
            s.copy(appLock = AppLockManager.resetFailedAttempts(s.appLock))
        } else {
            s
        }
    }

    fun finishSplashIntro() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(hasSeenIntro = true) }
            _showSplashIntro.value = false
        }
    }

    fun replaySplashIntro() {
        _showSplashIntro.value = true
    }

    fun refreshToday() {
        _today.value = JalaliDate.today()
    }

    fun changeCalendarMonth(deltaMonths: Int) {
        val current = _calendarYm.value
        val shifted = JalaliDate(current.year, current.month, 1).plusMonths(deltaMonths)
        _calendarYm.value = YearMonth(shifted.year, shifted.month)
        val clampedDay = minOf(
            _selectedCalendarDate.value.day,
            JalaliDate.daysInMonth(shifted.year, shifted.month),
        )
        _selectedCalendarDate.value = JalaliDate(shifted.year, shifted.month, clampedDay)
    }

    fun goToTodayInCalendar() {
        val t = JalaliDate.today()
        _today.value = t
        _calendarYm.value = YearMonth(t.year, t.month)
        _selectedCalendarDate.value = t
    }

    fun selectCalendarDate(date: JalaliDate) {
        _calendarYm.value = YearMonth(date.year, date.month)
        _selectedCalendarDate.value = date
    }

    fun changeReportMonth(deltaMonths: Int) {
        val current = _reportYm.value
        val shifted = JalaliDate(current.year, current.month, 1).plusMonths(deltaMonths)
        _reportYm.value = YearMonth(shifted.year, shifted.month)
    }

    fun goToCurrentMonthReport() {
        val t = JalaliDate.today()
        _reportYm.value = YearMonth(t.year, t.month)
    }

    fun saveRecord(record: AttendanceRecord) {
        viewModelScope.launch {
            repository.saveRecord(record)
        }
    }

    fun deleteRecord(id: Long) {
        viewModelScope.launch {
            repository.deleteRecord(id)
        }
    }

    fun toggleCustomHoliday(date: JalaliDate, title: String = "تعطیل ثبت‌شده") {
        viewModelScope.launch {
            if (customHolidays.value.containsKey(date.key)) {
                repository.removeCustomHoliday(date.key)
            } else {
                repository.setCustomHoliday(date.key, title)
            }
        }
    }

    private fun mutateSettings(transform: (WorkSettings) -> WorkSettings) {
        viewModelScope.launch {
            repository.updateSettings(transform)
        }
    }

    fun setThemeMode(mode: ThemeMode) = mutateSettings { it.copy(themeMode = mode) }
    fun setAppThemeOption(option: AppThemeOption) = mutateSettings { it.copy(appThemeOption = option) }
    fun setFontOption(option: AppFontOption) = mutateSettings { it.copy(fontOption = option) }
    fun setFontScale(scale: AppFontScaleOption) = mutateSettings { it.copy(fontScale = scale) }
    fun setCornerStyle(style: AppearanceCornerStyle) = mutateSettings { it.copy(cornerStyle = style) }
    fun setCompactCards(compact: Boolean) = mutateSettings { it.copy(compactCards = compact) }

    fun updateSalarySettings(
        newSalary: SalarySettings,
        effectiveFromDate: JalaliDate = JalaliDate.today(),
        note: String = "",
    ) {
        viewModelScope.launch {
            repository.updateSalarySettingsWithSnapshot(
                newSalary = newSalary,
                effectiveFromDate = effectiveFromDate,
                note = note,
            )
            audioManager.playSuccess()
            showSnackbar("تنظیمات حقوق و تاریخچه نرخ با موفقیت ذخیره شد.")
        }
    }

    fun deleteSalarySnapshot(id: Long) {
        viewModelScope.launch {
            repository.deleteSalarySnapshot(id)
        }
    }

    fun changePayrollMonth(deltaMonths: Int) {
        val current = _payrollYm.value
        val shifted = JalaliDate(current.year, current.month, 1).plusMonths(deltaMonths)
        _payrollYm.value = YearMonth(shifted.year, shifted.month)
    }

    fun selectPayrollYearMonth(year: Int, month: Int) {
        if (month in 1..12 && year in 1300..1500) {
            _payrollYm.value = YearMonth(year, month)
        }
    }

    fun goToCurrentMonthPayroll() {
        val t = JalaliDate.today()
        _payrollYm.value = YearMonth(t.year, t.month)
    }

    fun updateEarningLineDraft(
        updatedLine: PayrollEarningLine,
        persistFixedSetting: Boolean = false,
    ) {
        val ym = _payrollYm.value
        val currentState = payrollUiState.value
        val existingDraft = _payrollDraftByYm.value[ym] ?: run {
            val saved = currentState.savedRecordForMonth
            if (saved != null) {
                MonthlyPayrollDraft(
                    earningsOverrides = saved.earnings.associateBy { it.type },
                    deductionsOverrides = saved.deductions.associateBy { it.type },
                    notes = saved.notes,
                )
            } else {
                MonthlyPayrollDraft()
            }
        }
        val nextEarnings = existingDraft.earningsOverrides.toMutableMap()
        nextEarnings[updatedLine.type] = updatedLine
        val nextMap = _payrollDraftByYm.value.toMutableMap()
        nextMap[ym] = existingDraft.copy(earningsOverrides = nextEarnings)
        _payrollDraftByYm.value = nextMap

        if (persistFixedSetting || updatedLine.mode == PayrollCalculationMode.FIXED) {
            viewModelScope.launch {
                repository.updatePayrollEmployeeSettings { emp ->
                    val nextFixed = emp.fixedEarnings.toMutableMap()
                    val nextModes = emp.earningModes.toMutableMap()
                    val nextEnabled = emp.earningEnabled.toMutableMap()
                    val nextInsurable = emp.earningInsurable.toMutableMap()
                    val nextNotes = emp.earningNotes.toMutableMap()

                    nextModes[updatedLine.type.name] = updatedLine.mode
                    nextEnabled[updatedLine.type.name] = updatedLine.enabled
                    nextInsurable[updatedLine.type.name] = updatedLine.isInsurable
                    if (updatedLine.mode == PayrollCalculationMode.FIXED || persistFixedSetting) {
                        nextFixed[updatedLine.type.name] = updatedLine.manualInputAmount
                    }
                    if (updatedLine.note.isNotBlank()) {
                        nextNotes[updatedLine.type.name] = updatedLine.note
                    }
                    emp.copy(
                        eligibleChildrenCount = if (updatedLine.type == com.example.domain.model.EarningItemType.CHILD_ALLOWANCE) {
                            updatedLine.childrenCount
                        } else emp.eligibleChildrenCount,
                        fixedEarnings = nextFixed,
                        earningModes = nextModes,
                        earningEnabled = nextEnabled,
                        earningInsurable = nextInsurable,
                        earningNotes = nextNotes,
                    )
                }
            }
        }
    }

    fun updateDeductionLineDraft(
        updatedLine: PayrollDeductionLine,
        persistFixedSetting: Boolean = false,
    ) {
        val ym = _payrollYm.value
        val currentState = payrollUiState.value
        val existingDraft = _payrollDraftByYm.value[ym] ?: run {
            val saved = currentState.savedRecordForMonth
            if (saved != null) {
                MonthlyPayrollDraft(
                    earningsOverrides = saved.earnings.associateBy { it.type },
                    deductionsOverrides = saved.deductions.associateBy { it.type },
                    notes = saved.notes,
                )
            } else {
                MonthlyPayrollDraft()
            }
        }
        val nextDeductions = existingDraft.deductionsOverrides.toMutableMap()
        nextDeductions[updatedLine.type] = updatedLine
        val nextMap = _payrollDraftByYm.value.toMutableMap()
        nextMap[ym] = existingDraft.copy(deductionsOverrides = nextDeductions)
        _payrollDraftByYm.value = nextMap

        if (persistFixedSetting || updatedLine.mode == DeductionCalculationMode.FIXED) {
            viewModelScope.launch {
                repository.updatePayrollEmployeeSettings { emp ->
                    val nextFixed = emp.fixedDeductions.toMutableMap()
                    val nextModes = emp.deductionModes.toMutableMap()
                    val nextEnabled = emp.deductionEnabled.toMutableMap()
                    val nextPcts = emp.deductionPercentages.toMutableMap()
                    val nextBasis = emp.deductionPercentageBasis.toMutableMap()
                    val nextNotes = emp.deductionNotes.toMutableMap()

                    nextModes[updatedLine.type.name] = updatedLine.mode
                    nextEnabled[updatedLine.type.name] = updatedLine.enabled
                    nextBasis[updatedLine.type.name] = updatedLine.percentageBasis
                    if (updatedLine.mode == DeductionCalculationMode.PERCENTAGE) {
                        nextPcts[updatedLine.type.name] = updatedLine.percentage
                    }
                    if (updatedLine.mode == DeductionCalculationMode.FIXED || persistFixedSetting) {
                        nextFixed[updatedLine.type.name] = updatedLine.manualInputAmount
                    }
                    if (updatedLine.note.isNotBlank()) {
                        nextNotes[updatedLine.type.name] = updatedLine.note
                    }
                    emp.copy(
                        fixedDeductions = nextFixed,
                        deductionModes = nextModes,
                        deductionEnabled = nextEnabled,
                        deductionPercentages = nextPcts,
                        deductionPercentageBasis = nextBasis,
                        deductionNotes = nextNotes,
                    )
                }
            }
        }
    }

    fun updatePayrollNotesDraft(notes: String) {
        val ym = _payrollYm.value
        val existingDraft = _payrollDraftByYm.value[ym] ?: MonthlyPayrollDraft()
        val nextMap = _payrollDraftByYm.value.toMutableMap()
        nextMap[ym] = existingDraft.copy(notes = notes.take(200))
        _payrollDraftByYm.value = nextMap
    }

    fun recalculateCurrentMonthPayrollFromLive() {
        val ym = _payrollYm.value
        val nextDrafts = _payrollDraftByYm.value.toMutableMap()
        nextDrafts.remove(ym)
        _payrollDraftByYm.value = nextDrafts
        _payrollRecalcMonths.value = _payrollRecalcMonths.value + ym
        showSnackbar("محاسبه این ماه بر اساس تردد و نرخ‌های فعلی به‌روزرسانی شد (تا پیش از ذخیره نهایی، سابقه قبلی تغییر نمی‌کند).")
    }

    fun saveCurrentMonthPayroll(
        notesOverride: String? = null,
        manuallyConfirmed: Boolean = true,
    ) {
        viewModelScope.launch {
            val state = payrollUiState.value
            val ym = YearMonth(state.year, state.month)
            val recordToSave = state.activePayroll.copy(
                isManuallyConfirmed = manuallyConfirmed,
                notes = notesOverride?.trim() ?: state.activePayroll.notes,
            )
            repository.saveMonthlyPayroll(recordToSave)
            val nextDrafts = _payrollDraftByYm.value.toMutableMap()
            nextDrafts.remove(ym)
            _payrollDraftByYm.value = nextDrafts
            _payrollRecalcMonths.value = _payrollRecalcMonths.value - ym
            audioManager.playSuccess()
            showSnackbar("فیش حقوق و مزایای این ماه با موفقیت ذخیره شد.")
        }
    }

    fun deleteSavedMonthlyPayroll(id: Long) {
        viewModelScope.launch {
            repository.deleteMonthlyPayroll(id)
            audioManager.playWarning()
            showSnackbar("سابقه حقوق این ماه حذف شد.")
        }
    }

    fun updatePayrollEmployeeSettings(transform: (PayrollEmployeeSettings) -> PayrollEmployeeSettings) {
        viewModelScope.launch {
            val updated = repository.updatePayrollEmployeeSettings(transform)
            val fixedBase = updated.fixedAmountFor(com.example.domain.model.EarningItemType.BASE_SALARY)
            if (fixedBase > 0L) {
                repository.updateSettings { ws ->
                    ws.copy(
                        salary = ws.salary.copy(
                            monthlyBaseSalary = fixedBase,
                            standardMonthlyHours = updated.standardMonthlyHours.coerceIn(1, 744),
                            overtimeMultiplier = (updated.overtimeMultiplierOverride ?: ws.salary.overtimeMultiplier)
                                .coerceIn(1.0, 5.0),
                            currencyLabel = updated.currencyLabel.ifBlank { ws.salary.currencyLabel },
                        ),
                    )
                }
            } else {
                repository.updateSettings { ws ->
                    ws.copy(
                        salary = ws.salary.copy(
                            standardMonthlyHours = updated.standardMonthlyHours.coerceIn(1, 744),
                            currencyLabel = updated.currencyLabel.ifBlank { ws.salary.currencyLabel },
                        ),
                    )
                }
            }
            audioManager.playSuccess()
            showSnackbar("تنظیمات ثابت حقوق و مزایای کارمند ذخیره شد.")
        }
    }

    fun saveAnnualLegalProfile(profile: AnnualLegalWageProfile) {
        viewModelScope.launch {
            repository.saveAnnualLegalProfile(profile)
            audioManager.playSuccess()
            showSnackbar("نرخ‌های قانونی سال ${PersianFormatters.toPersianDigits(profile.jalaliYear)} ذخیره شد.")
        }
    }

    fun resetAnnualLegalProfileToDefault(jalaliYear: Int) {
        viewModelScope.launch {
            repository.resetAnnualLegalProfileToDefault(jalaliYear)
            audioManager.playSuccess()
            showSnackbar("مقادیر قانونی سال ${PersianFormatters.toPersianDigits(jalaliYear)} به پیش‌فرض رسمی بازگردانی شد.")
        }
    }

    fun updateChartStyle(transform: (ChartStyleSettings) -> ChartStyleSettings) = mutateSettings {
        it.copy(chartStyle = transform(it.chartStyle))
    }

    fun resetChartStyle() = mutateSettings {
        it.copy(chartStyle = ChartStyleSettings())
    }

    fun toggleCardCollapsed(cardId: String) {
        viewModelScope.launch {
            repository.toggleCardCollapsed(cardId)
        }
    }

    fun setDebugProOverride(enabled: Boolean) {
        if (!BuildConfig.DEBUG || BuildConfig.KARBAN_PERSONAL_PRO) return
        viewModelScope.launch {
            repository.setDebugProOverride(enabled)
        }
    }

    fun toggleAmbientAudio() = mutateSettings {
        it.copy(audio = it.audio.copy(ambientEnabled = !it.audio.ambientEnabled))
    }

    fun updateAudioSettings(transform: (AudioSettings) -> AudioSettings) = mutateSettings {
        it.copy(audio = transform(it.audio))
    }

    fun setCustomAudioUri(uri: Uri?) {
        if (uri == null) {
            mutateSettings {
                it.copy(
                    audio = it.audio.copy(
                        customAudioUri = null,
                        customAudioName = null,
                    )
                )
            }
            return
        }
        runCatching {
            appContext.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        val displayName = resolveDisplayName(uri) ?: "فایل صوتی سفارشی"
        mutateSettings {
            it.copy(
                audio = it.audio.copy(
                    customAudioUri = uri.toString(),
                    customAudioName = displayName,
                    ambientEnabled = true,
                )
            )
        }
        audioManager.playSuccess()
        showSnackbar("موسیقی «$displayName» انتخاب شد.")
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()
    }

    fun updateReminderSettings(transform: (ReminderSettings) -> ReminderSettings) = mutateSettings {
        it.copy(reminders = transform(it.reminders))
    }

    fun saveCustomAlarm(alarm: CustomAlarm) {
        viewModelScope.launch {
            repository.saveCustomAlarm(alarm)
        }
    }

    fun deleteCustomAlarm(id: Long) {
        viewModelScope.launch {
            repository.deleteCustomAlarm(id)
        }
    }

    fun updatePrayerSettings(transform: (PrayerSettings) -> PrayerSettings) = mutateSettings {
        it.copy(prayer = transform(it.prayer))
    }

    fun updateDailyRequiredMinutes(minutes: Int) = mutateSettings {
        it.copy(dailyRequiredMinutes = minutes.coerceIn(60, 960))
    }

    fun updateExpectedStartMinutes(minutes: Int) = mutateSettings {
        it.copy(expectedStartMinutes = minutes.coerceIn(0, 1439))
    }

    fun toggleWorkingDay(dayIndex: Int) = mutateSettings { s ->
        val newWorking = s.workingDays.toMutableSet()
        val newWeekend = s.weekendDays.toMutableSet()
        if (dayIndex in newWorking) {
            if (newWorking.size > 1) {
                newWorking.remove(dayIndex)
                newWeekend.add(dayIndex)
            }
        } else {
            newWorking.add(dayIndex)
            newWeekend.remove(dayIndex)
        }
        s.copy(
            workingDays = newWorking.sorted(),
            weekendDays = newWeekend.sorted(),
        )
    }

    fun toggleWeekendDay(dayIndex: Int) = mutateSettings { s ->
        val newWeekend = s.weekendDays.toMutableSet()
        val newWorking = s.workingDays.toMutableSet()
        if (dayIndex in newWeekend) {
            newWeekend.remove(dayIndex)
            newWorking.add(dayIndex)
        } else if (newWorking.size > 1 || dayIndex !in newWorking) {
            newWeekend.add(dayIndex)
            newWorking.remove(dayIndex)
        }
        s.copy(
            workingDays = newWorking.sorted(),
            weekendDays = newWeekend.sorted(),
        )
    }

    fun setUseCustomSchedule(enabled: Boolean) = mutateSettings { it.copy(useCustomSchedule = enabled) }

    fun updateCustomScheduleDay(dayIndex: Int, minutes: Int) = mutateSettings { s ->
        val updated = s.customScheduleMinutes.toMutableMap()
        updated[dayIndex] = minutes.coerceIn(0, 960)
        s.copy(customScheduleMinutes = updated)
    }

    fun updateOvertimeRule(rule: OvertimeRule) = mutateSettings { it.copy(overtimeRule = rule) }

    fun updateOvertimeThreshold(minutes: Int) = mutateSettings {
        it.copy(overtimeThresholdMinutes = minutes.coerceIn(0, 240))
    }

    fun setCountHolidayAsOvertime(enabled: Boolean) = mutateSettings {
        it.copy(countHolidayWorkAsOvertime = enabled)
    }

    fun updateAnnualLeaveQuota(days: Int) = mutateSettings {
        it.copy(annualLeaveQuotaDays = days.coerceIn(0, 120))
    }

    fun updateDateFormat(format: JalaliDateFormat) = mutateSettings { it.copy(dateFormat = format) }

    fun setNewAppLockPin(creds: GeneratedPinCredentials) = mutateSettings { s ->
        s.copy(
            appLock = s.appLock.copy(
                isEnabled = true,
                lockMethod = LockMethod.PIN,
                pinHash = creds.pinHash,
                pinSalt = creds.pinSalt,
                recoveryHash = creds.recoveryHash,
                recoverySalt = creds.recoverySalt,
                failedAttempts = 0,
                lockoutUntilMillis = 0L,
            )
        )
    }

    fun setNewAppLockPattern(creds: GeneratedPatternCredentials) = mutateSettings { s ->
        s.copy(
            appLock = s.appLock.copy(
                isEnabled = true,
                lockMethod = LockMethod.PATTERN,
                patternHash = creds.patternHash,
                patternSalt = creds.patternSalt,
                recoveryHash = creds.recoveryHash,
                recoverySalt = creds.recoverySalt,
                failedAttempts = 0,
                lockoutUntilMillis = 0L,
            )
        )
    }

    fun setAppLockMethod(method: LockMethod) = mutateSettings { s ->
        s.copy(appLock = s.appLock.copy(lockMethod = method))
    }

    fun setAppLockEnabled(enabled: Boolean) = mutateSettings { s ->
        s.copy(appLock = s.appLock.copy(isEnabled = enabled))
    }

    fun setAppLockBiometric(enabled: Boolean) = mutateSettings { s ->
        s.copy(appLock = s.appLock.copy(biometricEnabled = enabled))
    }

    fun setAppLockTimeout(seconds: Int) = mutateSettings { s ->
        s.copy(appLock = s.appLock.copy(lockTimeoutSeconds = maxOf(0, seconds)))
    }

    fun setDemoMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDemoMode(enabled, _today.value)
        }
    }

    fun buildJsonBackup(): String = BackupAndExportManager.exportToJson(
        records = records.value,
        holidays = holidaysList.value,
        settings = settings.value,
        customAlarms = customAlarms.value,
        salarySnapshots = salarySnapshots.value,
        monthlyPayrolls = monthlyPayrolls.value,
        annualLegalRates = annualLegalRates.value,
        payrollEmployeeSettings = payrollEmployeeSettings.value,
    )

    fun buildMonthlyCsv(
        summary: MonthlyReportSummary,
        dateFormat: JalaliDateFormat,
        workSettings: WorkSettings,
    ): String = BackupAndExportManager.exportMonthlyReportCsv(
        summary = summary,
        dateFormat = dateFormat,
        settings = workSettings,
        salarySnapshots = salarySnapshots.value,
    )

    fun buildMonthlyExcelXml(
        summary: MonthlyReportSummary,
        periodTitle: String,
        dateFormat: JalaliDateFormat,
        workSettings: WorkSettings,
    ): String = BackupAndExportManager.exportExcelXml(
        summary = summary,
        periodTitle = periodTitle,
        dateFormat = dateFormat,
        settings = workSettings,
        salarySnapshots = salarySnapshots.value,
    )

    fun writeTextToUri(uri: Uri, content: String, successMessage: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    appContext.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(content.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: error("امکان باز کردن مسیر ذخیره‌سازی وجود ندارد.")
                }
            }
            if (result.isSuccess) {
                audioManager.playSuccess()
                showSnackbar(successMessage)
            } else {
                audioManager.playWarning()
                showSnackbar(result.exceptionOrNull()?.message ?: "خطا در ذخیره فایل.")
            }
        }
    }

    fun writePdfToUri(
        uri: Uri,
        summary: MonthlyReportSummary,
        periodTitle: String,
    ) {
        val currentSettings = settings.value
        val currentSnapshots = salarySnapshots.value
        val payrollState = payrollUiState.value
        val matchingPayroll = monthlyPayrolls.value.firstOrNull {
            it.jalaliYear == summary.year && it.jalaliMonth == summary.month
        } ?: if (payrollState.year == summary.year && payrollState.month == summary.month) {
            payrollState.activePayroll
        } else {
            null
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    appContext.contentResolver.openOutputStream(uri)?.use { stream ->
                        PdfReportExporter.exportMonthlyPdf(
                            context = appContext,
                            outputStream = stream,
                            summary = summary,
                            periodTitle = periodTitle,
                            dateFormat = currentSettings.dateFormat,
                            settings = currentSettings,
                            salarySnapshots = currentSnapshots,
                            monthlyPayroll = matchingPayroll,
                        )
                        stream.flush()
                    } ?: error("امکان ایجاد فایل PDF وجود ندارد.")
                }
            }
            if (result.isSuccess) {
                audioManager.playSuccess()
                showSnackbar("فایل PDF فارسی گزارش ذخیره شد.")
            } else {
                audioManager.playWarning()
                showSnackbar(result.exceptionOrNull()?.message ?: "خطا در ساخت فایل PDF.")
            }
        }
    }

    fun readTextFromUri(
        uri: Uri,
        onResult: (Result<String>) -> Unit,
    ) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    appContext.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("فایل انتخاب‌شده قابل خواندن نیست.")
                }
            }
            onResult(res)
        }
    }

    fun parseBackupJson(json: String): KarbanBackupPayload =
        BackupAndExportManager.parseFromJson(json)

    fun parseImportedFile(content: String): KarbanImportPreview =
        BackupAndExportManager.parseImportedFile(content)

    fun applyBackup(payload: KarbanBackupPayload) {
        viewModelScope.launch {
            repository.restoreBackup(
                records = payload.records,
                holidays = payload.holidays,
                settings = payload.settings,
                customAlarms = payload.customAlarms,
                salarySnapshots = payload.salarySnapshots,
                monthlyPayrolls = payload.monthlyPayrolls,
                annualLegalRates = payload.annualLegalRates,
                payrollEmployeeSettings = payload.payrollEmployeeSettings,
            )
            audioManager.playSuccess()
            showSnackbar("بازیابی پشتیبان با موفقیت انجام شد.")
        }
    }

    fun applyImportPreview(preview: KarbanImportPreview) {
        viewModelScope.launch {
            if (preview.replacesAllExistingData) {
                repository.restoreBackup(
                    records = preview.records,
                    holidays = preview.holidays,
                    settings = preview.settings,
                    customAlarms = preview.customAlarms,
                    salarySnapshots = preview.salarySnapshots,
                    monthlyPayrolls = preview.monthlyPayrolls,
                    annualLegalRates = preview.annualLegalRates,
                    payrollEmployeeSettings = preview.payrollEmployeeSettings,
                )
            } else {
                repository.importReportRecords(preview.records)
            }
            audioManager.playSuccess()
            showSnackbar("وارد کردن اطلاعات با موفقیت انجام شد.")
        }
    }

    fun deleteAllData() {
        viewModelScope.launch {
            repository.deleteAllUserData()
            audioManager.playWarning()
            showSnackbar("تمام داده‌ها و رکوردهای ثبت‌شده حذف شدند.")
        }
    }

    fun purchasePro(activity: Activity?) {
        if (BuildConfig.KARBAN_PERSONAL_PRO) return
        if (activity == null) {
            val storeName = if (billingManager.store == BillingStore.CAFE_BAZAAR) "کافه‌بازار" else "گوگل‌پلی"
            showSnackbar("امکان باز کردن صفحه خرید $storeName در این وضعیت وجود ندارد.")
            return
        }
        billingManager.launchPurchase(activity)
    }

    fun restoreProPurchase() {
        if (BuildConfig.KARBAN_PERSONAL_PRO) return
        billingManager.restorePurchases()
    }

    fun refreshBillingState() {
        if (BuildConfig.KARBAN_PERSONAL_PRO) return
        billingManager.startAndRefresh()
    }

    fun clearBillingFeedback() {
        billingManager.clearFeedback()
    }

    fun checkForUpdatesManually() {
        checkForUpdatesIfDue(forceManualCheck = true)
    }

    fun checkForUpdatesIfDue(
        forceManualCheck: Boolean = false,
        payloadFetcher: (suspend () -> String?)? = null,
    ) {
        viewModelScope.launch {
            val currentSettings = repository.getSettings()
            val res = UpdateChecker.checkForUpdates(
                lastCheckMillis = currentSettings.updateState.lastCheckMillis,
                dismissedVersionCode = currentSettings.updateState.dismissedVersionCode,
                forceManualCheck = forceManualCheck,
                payloadFetcher = payloadFetcher,
            )
            if (res is UpdateCheckResult.SkippedCooldown || res is UpdateCheckResult.Disabled) {
                if (forceManualCheck && res is UpdateCheckResult.Disabled) {
                    showSnackbar("بررسی خودکار نسخه جدید هنوز به سرور انتشار متصل نشده است.")
                }
                return@launch
            }

            val now = System.currentTimeMillis()
            if (res is UpdateCheckResult.UpdateAvailable) {
                _availableUpdate.value = res.info
                val shouldNotify = UpdateChecker.shouldSendUpdateNotification(
                    remoteInfo = res.info,
                    currentVersionCode = com.example.domain.model.APP_VERSION_CODE,
                    lastNotifiedVersionCode = currentSettings.updateState.lastNotifiedVersionCode,
                )
                val notifiedNow = if (shouldNotify) {
                    KarbanAlarmScheduler.notifyAppUpdateAvailable(appContext, res.info)
                } else {
                    false
                }
                repository.updateSettings { s ->
                    s.copy(
                        updateState = s.updateState.copy(
                            lastCheckMillis = now,
                            lastNotifiedVersionCode = if (notifiedNow) {
                                maxOf(s.updateState.lastNotifiedVersionCode, res.info.latestVersionCode)
                            } else {
                                s.updateState.lastNotifiedVersionCode
                            },
                        )
                    )
                }
            } else {
                repository.updateSettings { s ->
                    s.copy(updateState = s.updateState.copy(lastCheckMillis = now))
                }
                if (forceManualCheck) {
                    when (res) {
                        is UpdateCheckResult.UpToDate ->
                            showSnackbar("شما از آخرین نسخه کاربان استفاده می‌کنید.")
                        is UpdateCheckResult.Failed ->
                            showSnackbar(res.messageFa)
                        else -> Unit
                    }
                }
            }
        }
    }

    fun onNotificationPermissionUpdated() {
        val upd = _availableUpdate.value ?: return
        viewModelScope.launch {
            val currentSettings = repository.getSettings()
            if (UpdateChecker.shouldSendUpdateNotification(
                    remoteInfo = upd,
                    currentVersionCode = com.example.domain.model.APP_VERSION_CODE,
                    lastNotifiedVersionCode = currentSettings.updateState.lastNotifiedVersionCode,
                )
            ) {
                if (KarbanAlarmScheduler.notifyAppUpdateAvailable(appContext, upd)) {
                    repository.updateSettings { s ->
                        s.copy(
                            updateState = s.updateState.copy(
                                lastNotifiedVersionCode = maxOf(
                                    s.updateState.lastNotifiedVersionCode,
                                    upd.latestVersionCode,
                                )
                            )
                        )
                    }
                }
            }
        }
    }

    fun dismissUpdateDialog() {
        val upd = _availableUpdate.value
        if (upd != null) {
            mutateSettings {
                it.copy(
                    updateState = it.updateState.copy(
                        dismissedVersionCode = upd.latestVersionCode,
                        lastCheckMillis = System.currentTimeMillis(),
                    )
                )
            }
        }
        _availableUpdate.value = null
    }

    fun dismissRatingLater(suppressForever: Boolean) {
        _ratingDismissedThisSession.value = true
        viewModelScope.launch {
            repository.snoozeRatingPrompt(suppressForever = suppressForever)
        }
    }

    fun submitBazaarRating(suppressForever: Boolean) {
        _ratingDismissedThisSession.value = true
        viewModelScope.launch {
            repository.markRatingSubmitted(suppressForever = suppressForever)
        }
    }

    override fun onCleared() {
        super.onCleared()
        billingManager.release()
        audioManager.release()
    }
}
