package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.export.BackupAndExportManager
import com.example.data.export.KarbanBackupPayload
import com.example.data.export.KarbanImportPreview
import com.example.data.repository.AttendanceRepository
import com.example.domain.calculation.WorkCalculator
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.JalaliDateFormat
import com.example.domain.model.AppThemeOption
import com.example.domain.model.AppearanceCornerStyle
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.AudioSettings
import com.example.domain.model.CustomAlarm
import com.example.domain.model.CustomHoliday
import com.example.domain.model.DailyPrayerTimes
import com.example.domain.model.MonthlyReportSummary
import com.example.domain.model.OvertimeRule
import com.example.domain.model.PrayerSettings
import com.example.domain.model.ProEntitlement
import com.example.domain.model.ReminderSettings
import com.example.domain.model.ThemeMode
import com.example.domain.model.WorkSettings
import com.example.domain.pro.ProEntitlementVerifier
import com.example.security.GeneratedPinCredentials
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardUiState(
    val today: JalaliDate = JalaliDate.today(),
    val settings: WorkSettings = WorkSettings(),
    val currentMonthSummary: MonthlyReportSummary = MonthlyReportSummary(
        year = JalaliDate.today().year,
        month = JalaliDate.today().month,
        totalWorkMinutes = 0,
        totalOvertimeMinutes = 0,
        totalShortageMinutes = 0,
        attendanceDays = 0,
        authorizedAbsenceDays = 0,
        unauthorizedAbsenceDays = 0,
        annualLeaveDays = 0,
        medicalLeaveDays = 0,
        hourlyLeaveMinutes = 0,
        businessTripDays = 0,
        records = emptyList(),
        totalLatenessMinutes = 0
    ),
    val remainingAnnualLeaveDays: Double = 26.0,
    val totalRecordCount: Int = 0,
    val todayPrayerTimes: DailyPrayerTimes? = null
)

data class CalendarUiState(
    val today: JalaliDate = JalaliDate.today(),
    val year: Int = JalaliDate.today().year,
    val month: Int = JalaliDate.today().month,
    val selectedDate: JalaliDate = JalaliDate.today(),
    val monthRecords: List<AttendanceRecord> = emptyList(),
    val customHolidays: Map<String, CustomHoliday> = emptyMap(),
    val settings: WorkSettings = WorkSettings()
)

data class ReportsUiState(
    val year: Int = JalaliDate.today().year,
    val month: Int = JalaliDate.today().month,
    val summary: MonthlyReportSummary = MonthlyReportSummary(
        year = JalaliDate.today().year,
        month = JalaliDate.today().month,
        totalWorkMinutes = 0,
        totalOvertimeMinutes = 0,
        totalShortageMinutes = 0,
        attendanceDays = 0,
        authorizedAbsenceDays = 0,
        unauthorizedAbsenceDays = 0,
        annualLeaveDays = 0,
        medicalLeaveDays = 0,
        hourlyLeaveMinutes = 0,
        businessTripDays = 0,
        records = emptyList(),
        totalLatenessMinutes = 0
    ),
    val settings: WorkSettings = WorkSettings()
)

@OptIn(ExperimentalCoroutinesApi::class)
class KarbanViewModel(
    private val repository: AttendanceRepository
) : ViewModel() {

    private val _today = MutableStateFlow(JalaliDate.today())
    val today: StateFlow<JalaliDate> = _today.asStateFlow()

    private val _calendarYearMonth = MutableStateFlow(_today.value.year to _today.value.month)
    private val _selectedCalendarDate = MutableStateFlow(_today.value)
    private val _reportYearMonth = MutableStateFlow(_today.value.year to _today.value.month)

    val settings: StateFlow<WorkSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WorkSettings())

    val settingsLoaded: StateFlow<Boolean> = repository.settingsFlow
        .map { true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val proEntitlement: StateFlow<ProEntitlement> = repository.proEntitlementFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, ProEntitlement())

    val isProUnlocked: StateFlow<Boolean> = proEntitlement
        .map { ProEntitlementVerifier.isEntitlementValid(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val customAlarms: StateFlow<List<CustomAlarm>> = repository.observeCustomAlarms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customHolidays: StateFlow<Map<String, CustomHoliday>> = repository.observeCustomHolidays()
        .map { list -> list.associateBy { it.dateKey } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val allRecords = repository.observeAllRecords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayPrayerTimes: StateFlow<DailyPrayerTimes?> = combine(_today, settings) { date, s ->
        date to s.prayer
    }.flatMapLatest { (date, prayerSettings) ->
        flow {
            emit(repository.getOrCalculatePrayerTimes(date, prayerSettings))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val dashboardUiState: StateFlow<DashboardUiState> = combine(
        _today,
        settings,
        allRecords,
        todayPrayerTimes
    ) { todayDate, currentSettings, records, prayerTimes ->
        val monthRecords = records.filter {
            it.date.year == todayDate.year && it.date.month == todayDate.month
        }
        val yearRecords = records.filter { it.date.year == todayDate.year }
        val summary = WorkCalculator.summarizeMonth(
            year = todayDate.year,
            month = todayDate.month,
            records = monthRecords,
            settings = currentSettings
        )
        val remaining = WorkCalculator.remainingAnnualLeaveDays(yearRecords, currentSettings)
        DashboardUiState(
            today = todayDate,
            settings = currentSettings,
            currentMonthSummary = summary,
            remainingAnnualLeaveDays = remaining,
            totalRecordCount = records.size,
            todayPrayerTimes = prayerTimes
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardUiState())

    val calendarUiState: StateFlow<CalendarUiState> = combine(
        _today,
        _calendarYearMonth,
        _selectedCalendarDate,
        _calendarYearMonth.flatMapLatest { (y, m) -> repository.observeMonthRecords(y, m) },
        customHolidays,
        settings
    ) { values ->
        val todayDate = values[0] as JalaliDate
        @Suppress("UNCHECKED_CAST")
        val ym = values[1] as Pair<Int, Int>
        val selected = values[2] as JalaliDate
        @Suppress("UNCHECKED_CAST")
        val records = values[3] as List<AttendanceRecord>
        @Suppress("UNCHECKED_CAST")
        val holidays = values[4] as Map<String, CustomHoliday>
        val currentSettings = values[5] as WorkSettings

        CalendarUiState(
            today = todayDate,
            year = ym.first,
            month = ym.second,
            selectedDate = selected,
            monthRecords = records,
            customHolidays = holidays,
            settings = currentSettings
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CalendarUiState())

    val reportsUiState: StateFlow<ReportsUiState> = combine(
        _reportYearMonth,
        _reportYearMonth.flatMapLatest { (y, m) -> repository.observeMonthRecords(y, m) },
        settings
    ) { ym, records, currentSettings ->
        ReportsUiState(
            year = ym.first,
            month = ym.second,
            summary = WorkCalculator.summarizeMonth(
                year = ym.first,
                month = ym.second,
                records = records,
                settings = currentSettings
            ),
            settings = currentSettings
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReportsUiState())

    fun refreshToday() {
        _today.value = JalaliDate.today()
    }

    fun changeCalendarMonth(deltaMonths: Int) {
        val (y, m) = _calendarYearMonth.value
        val shifted = JalaliDate(y, m, 1).plusMonths(deltaMonths)
        _calendarYearMonth.value = shifted.year to shifted.month
        val clampedDay = _selectedCalendarDate.value.day.coerceAtMost(JalaliDate.daysInMonth(shifted.year, shifted.month))
        _selectedCalendarDate.value = JalaliDate(shifted.year, shifted.month, clampedDay)
    }

    fun goToTodayInCalendar() {
        val t = JalaliDate.today()
        _today.value = t
        _calendarYearMonth.value = t.year to t.month
        _selectedCalendarDate.value = t
    }

    fun selectCalendarDate(date: JalaliDate) {
        _calendarYearMonth.value = date.year to date.month
        _selectedCalendarDate.value = date
    }

    fun changeReportMonth(deltaMonths: Int) {
        val (y, m) = _reportYearMonth.value
        val shifted = JalaliDate(y, m, 1).plusMonths(deltaMonths)
        _reportYearMonth.value = shifted.year to shifted.month
    }

    fun goToCurrentMonthReport() {
        val t = JalaliDate.today()
        _reportYearMonth.value = t.year to t.month
    }

    fun saveRecord(record: AttendanceRecord, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveRecord(record)
            onSaved()
        }
    }

    fun deleteRecord(id: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteRecord(id)
            onDeleted()
        }
    }

    fun toggleCustomHoliday(date: JalaliDate, title: String = "تعطیل ثبت‌شده") {
        viewModelScope.launch {
            val isAlready = customHolidays.value.containsKey(date.key)
            if (isAlready) {
                repository.removeCustomHoliday(date.key)
            } else {
                repository.setCustomHoliday(date.key, title)
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(themeMode = mode) }
        }
    }

    fun setAppThemeOption(option: AppThemeOption) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(appThemeOption = option) }
        }
    }

    fun setCornerStyle(style: AppearanceCornerStyle) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(cornerStyle = style) }
        }
    }

    fun setCompactCards(compact: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(compactCards = compact) }
        }
    }

    fun markIntroSeen() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(hasSeenIntro = true) }
        }
    }

    fun toggleAmbientAudio() {
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(audio = it.audio.copy(ambientEnabled = !it.audio.ambientEnabled))
            }
        }
    }

    fun updateAudioSettings(transform: (AudioSettings) -> AudioSettings) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(audio = transform(it.audio)) }
        }
    }

    fun setCustomAudio(uri: String?, displayName: String?) {
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(
                    audio = it.audio.copy(
                        customAudioUri = uri,
                        customAudioName = displayName,
                        ambientEnabled = if (uri != null) true else it.audio.ambientEnabled
                    )
                )
            }
        }
    }

    fun updateReminderSettings(transform: (ReminderSettings) -> ReminderSettings) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(reminders = transform(it.reminders)) }
        }
    }

    fun saveCustomAlarm(alarm: CustomAlarm, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val savedId = repository.saveCustomAlarm(alarm)
            onSaved(savedId)
        }
    }

    fun deleteCustomAlarm(id: Long, onDeleted: (Long) -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteCustomAlarm(id)
            onDeleted(id)
        }
    }

    fun updatePrayerSettings(transform: (PrayerSettings) -> PrayerSettings) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(prayer = transform(it.prayer)) }
        }
    }

    fun updateDailyRequiredMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(dailyRequiredMinutes = minutes.coerceIn(60, 960))
            }
        }
    }

    fun updateExpectedStartMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(expectedStartMinutes = minutes.coerceIn(0, 1439))
            }
        }
    }

    fun toggleWorkingDay(dayIndex: Int) {
        viewModelScope.launch {
            repository.updateSettings { current ->
                val newWorking = current.workingDays.toMutableSet()
                val newWeekend = current.weekendDays.toMutableSet()
                if (newWorking.contains(dayIndex)) {
                    if (newWorking.size > 1) {
                        newWorking.remove(dayIndex)
                        newWeekend.add(dayIndex)
                    }
                } else {
                    newWorking.add(dayIndex)
                    newWeekend.remove(dayIndex)
                }
                current.copy(workingDays = newWorking, weekendDays = newWeekend)
            }
        }
    }

    fun toggleWeekendDay(dayIndex: Int) {
        viewModelScope.launch {
            repository.updateSettings { current ->
                val newWeekend = current.weekendDays.toMutableSet()
                val newWorking = current.workingDays.toMutableSet()
                if (newWeekend.contains(dayIndex)) {
                    newWeekend.remove(dayIndex)
                    newWorking.add(dayIndex)
                } else {
                    if (newWorking.size > 1 || !newWorking.contains(dayIndex)) {
                        newWeekend.add(dayIndex)
                        newWorking.remove(dayIndex)
                    }
                }
                current.copy(workingDays = newWorking, weekendDays = newWeekend)
            }
        }
    }

    fun setUseCustomSchedule(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(useCustomSchedule = enabled) }
        }
    }

    fun updateCustomScheduleDay(dayIndex: Int, minutes: Int) {
        viewModelScope.launch {
            repository.updateSettings { current ->
                val map = current.customScheduleMinutes.toMutableMap()
                map[dayIndex] = minutes.coerceIn(0, 960)
                current.copy(customScheduleMinutes = map)
            }
        }
    }

    fun updateOvertimeRule(rule: OvertimeRule) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(overtimeRule = rule) }
        }
    }

    fun updateOvertimeThreshold(minutes: Int) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(overtimeThresholdMinutes = minutes.coerceIn(0, 240)) }
        }
    }

    fun setCountHolidayAsOvertime(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(countHolidayWorkAsOvertime = enabled) }
        }
    }

    fun updateAnnualLeaveQuota(days: Int) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(annualLeaveQuotaDays = days.coerceIn(0, 120)) }
        }
    }

    fun updateDateFormat(format: JalaliDateFormat) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(dateFormat = format) }
        }
    }

    fun saveProEntitlement(entitlement: ProEntitlement) {
        viewModelScope.launch {
            repository.saveProEntitlement(entitlement)
        }
    }

    fun setNewAppLockPin(creds: GeneratedPinCredentials) {
        viewModelScope.launch {
            repository.updateSettings { current ->
                current.copy(
                    appLock = current.appLock.copy(
                        isEnabled = true,
                        pinHash = creds.pinHash,
                        pinSalt = creds.pinSalt,
                        recoveryHash = creds.recoveryHash,
                        recoverySalt = creds.recoverySalt
                    )
                )
            }
        }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { current ->
                current.copy(appLock = current.appLock.copy(isEnabled = enabled))
            }
        }
    }

    fun setAppLockBiometric(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { current ->
                current.copy(appLock = current.appLock.copy(biometricEnabled = enabled))
            }
        }
    }

    fun setAppLockTimeout(seconds: Int) {
        viewModelScope.launch {
            repository.updateSettings { current ->
                current.copy(appLock = current.appLock.copy(lockTimeoutSeconds = seconds.coerceAtLeast(0)))
            }
        }
    }

    fun recordUpdateCheckTimestamp() {
        viewModelScope.launch {
            repository.updateSettings { current ->
                current.copy(updateState = current.updateState.copy(lastCheckMillis = System.currentTimeMillis()))
            }
        }
    }

    fun dismissUpdateVersion(versionCode: Int) {
        viewModelScope.launch {
            repository.updateSettings { current ->
                current.copy(
                    updateState = current.updateState.copy(
                        dismissedVersionCode = versionCode,
                        lastCheckMillis = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun setDemoMode(enabled: Boolean, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.setDemoMode(enabled, _today.value)
            onDone()
        }
    }

    suspend fun buildJsonBackup(): String {
        val records = repository.getAllRecordsSnapshot()
        val holidays = repository.getAllHolidaysSnapshot()
        val currentSettings = repository.getSettingsSnapshot()
        return BackupAndExportManager.exportToJson(
            records = records,
            holidays = holidays,
            settings = currentSettings,
            customAlarms = customAlarms.value
        )
    }

    fun parseBackupJson(json: String): Result<KarbanBackupPayload> =
        BackupAndExportManager.parseFromJson(json)

    fun parseImportedFile(content: String): Result<KarbanImportPreview> =
        BackupAndExportManager.parseImportedFile(content)

    fun applyBackup(payload: KarbanBackupPayload, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.restoreBackup(
                records = payload.records,
                holidays = payload.holidays,
                settings = payload.settings,
                customAlarms = payload.customAlarms
            )
            onDone()
        }
    }

    fun applyImportPreview(preview: KarbanImportPreview, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            if (preview.replacesAllExistingData) {
                repository.restoreBackup(
                    records = preview.records,
                    holidays = preview.holidays,
                    settings = preview.settings,
                    customAlarms = preview.customAlarms
                )
            } else {
                repository.importReportRecords(preview.records)
            }
            onDone()
        }
    }

    fun buildMonthlyCsv(
        summary: MonthlyReportSummary,
        dateFormat: JalaliDateFormat,
        workSettings: WorkSettings
    ): String = BackupAndExportManager.exportMonthlyReportCsv(summary, dateFormat, workSettings)

    fun buildMonthlyExcelXml(
        summary: MonthlyReportSummary,
        periodTitle: String,
        dateFormat: JalaliDateFormat,
        workSettings: WorkSettings
    ): String = BackupAndExportManager.exportExcelXml(summary, periodTitle, dateFormat, workSettings)

    fun deleteAllData(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteAllUserData()
            onDone()
        }
    }

    class Factory(private val repository: AttendanceRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return KarbanViewModel(repository) as T
        }
    }
}
