package com.example.data.repository

import android.content.Context
import com.example.data.local.KarbanDatabase
import com.example.data.local.KarbanPreferencesStore
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.domain.calculation.WorkCalculator
import com.example.domain.jalali.JalaliDate
import com.example.domain.model.AnnualLegalWageProfile
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.CustomAlarm
import com.example.domain.model.CustomHoliday
import com.example.domain.model.DailyPrayerTimes
import com.example.domain.model.DeductionCalculationMode
import com.example.domain.model.EarningItemType
import com.example.domain.model.MonthlyPayrollRecord
import com.example.domain.model.PayrollCalculationMode
import com.example.domain.model.PayrollEmployeeSettings
import com.example.domain.model.PrayerSettings
import com.example.domain.model.ProEntitlement
import com.example.domain.model.RatingPromptState
import com.example.domain.model.RecordType
import com.example.domain.model.SalarySettings
import com.example.domain.model.SalarySnapshot
import com.example.domain.model.VariableMemoryEntry
import com.example.domain.model.WorkSettings
import com.example.domain.payroll.AnnualLegalWageCatalog
import com.example.domain.prayer.PrayerTimesCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AttendanceRepository(context: Context) {
    private val db = KarbanDatabase.getInstance(context)
    private val attendanceDao = db.attendanceDao()
    private val holidayDao = db.holidayDao()
    private val alarmDao = db.alarmDao()
    private val salarySnapshotDao = db.salarySnapshotDao()
    private val monthlyPayrollDao = db.monthlyPayrollDao()
    private val annualLegalRateDao = db.annualLegalRateDao()
    private val prefs = KarbanPreferencesStore(context)

    val recordsFlow: Flow<List<AttendanceRecord>> =
        attendanceDao.observeAll().map { list -> list.mapNotNull { it.toDomain() } }

    val holidaysFlow: Flow<List<CustomHoliday>> =
        holidayDao.observeAll().map { list -> list.map { it.toDomain() } }

    val alarmsFlow: Flow<List<CustomAlarm>> =
        alarmDao.observeAll().map { list -> list.map { it.toDomain() } }

    val salarySnapshotsFlow: Flow<List<SalarySnapshot>> =
        salarySnapshotDao.observeAll().map { list -> list.map { it.toDomain() } }

    val monthlyPayrollsFlow: Flow<List<MonthlyPayrollRecord>> =
        monthlyPayrollDao.observeAll().map { list -> list.mapNotNull { it.toDomain() } }

    val annualLegalRatesFlow: Flow<List<AnnualLegalWageProfile>> =
        annualLegalRateDao.observeAll().map { entities ->
            mergeAnnualLegalProfiles(entities.mapNotNull { it.toDomain() })
        }

    val settingsFlow: Flow<WorkSettings> = prefs.settingsFlow
    val payrollEmployeeSettingsFlow: Flow<PayrollEmployeeSettings> = prefs.payrollEmployeeSettingsFlow
    val proEntitlementFlow: Flow<ProEntitlement> = prefs.proEntitlementFlow
    val proPreviewConsumedFlow: Flow<Boolean> = prefs.proPreviewConsumedFlow
    val collapsedCardsFlow: Flow<Set<String>> = prefs.collapsedCardsFlow
    val ratingStateFlow: Flow<RatingPromptState> = prefs.ratingStateFlow
    val debugProOverrideFlow: Flow<Boolean> = prefs.debugProOverrideFlow

    private fun mergeAnnualLegalProfiles(saved: List<AnnualLegalWageProfile>): List<AnnualLegalWageProfile> {
        val byYear = AnnualLegalWageCatalog.allDefaultProfiles().associateBy { it.jalaliYear }.toMutableMap()
        saved.forEach { byYear[it.jalaliYear] = it }
        return byYear.values.sortedByDescending { it.jalaliYear }
    }

    suspend fun getAllRecords(): List<AttendanceRecord> =
        attendanceDao.getAllOnce().mapNotNull { it.toDomain() }

    suspend fun getRecordById(id: Long): AttendanceRecord? =
        attendanceDao.getById(id)?.toDomain()

    suspend fun saveRecord(record: AttendanceRecord): AttendanceRecord {
        val now = System.currentTimeMillis()
        val isNew = record.id <= 0L
        val toSave = record.copy(
            createdAt = if (isNew) now else (if (record.createdAt > 0L) record.createdAt else now),
            updatedAt = now,
        )
        val generatedId = attendanceDao.upsert(toSave.toEntity())
        val finalId = if (isNew) generatedId else toSave.id
        return toSave.copy(id = finalId)
    }

    suspend fun deleteRecord(id: Long) {
        attendanceDao.deleteById(id)
    }

    suspend fun getCustomHolidays(): List<CustomHoliday> =
        holidayDao.getAllOnce().map { it.toDomain() }

    suspend fun setCustomHoliday(dateKey: String, title: String) {
        val cleanTitle = title.trim().ifEmpty { "تعطیل رسمی" }
        holidayDao.upsert(CustomHoliday(dateKey = dateKey, title = cleanTitle).toEntity())
    }

    suspend fun removeCustomHoliday(dateKey: String) {
        holidayDao.deleteByDateKey(dateKey)
    }

    suspend fun getCustomAlarms(): List<CustomAlarm> =
        alarmDao.getAllOnce().map { it.toDomain() }

    suspend fun saveCustomAlarm(alarm: CustomAlarm): CustomAlarm {
        val now = System.currentTimeMillis()
        val isNew = alarm.id <= 0L
        val toSave = alarm.copy(
            createdAt = if (isNew) now else (if (alarm.createdAt > 0L) alarm.createdAt else now),
        )
        val generatedId = alarmDao.upsert(toSave.toEntity())
        return toSave.copy(id = if (isNew) generatedId else toSave.id)
    }

    suspend fun deleteCustomAlarm(id: Long) {
        alarmDao.deleteById(id)
    }

    suspend fun getSettings(): WorkSettings = prefs.getSettings()

    suspend fun saveSettings(settings: WorkSettings): WorkSettings =
        prefs.saveSettings(settings)

    suspend fun updateSettings(transform: (WorkSettings) -> WorkSettings): WorkSettings =
        prefs.updateSettings(transform)

    suspend fun getProEntitlement(): ProEntitlement = prefs.getProEntitlement()

    suspend fun saveProEntitlement(entitlement: ProEntitlement): ProEntitlement =
        prefs.saveProEntitlement(entitlement)

    suspend fun clearProEntitlement(): ProEntitlement = prefs.clearProEntitlement()

    suspend fun consumeFirstLaunchProPreviewIfEligible(): Boolean =
        prefs.consumeFirstLaunchProPreviewIfEligible()

    suspend fun ensureCollapsedByDefaultMigration(): Set<String> =
        prefs.ensureCollapsedByDefaultMigration()

    suspend fun toggleCardCollapsed(cardId: String): Set<String> =
        prefs.toggleCardCollapsed(cardId)

    suspend fun setCardCollapsed(cardId: String, collapsed: Boolean): Set<String> =
        prefs.setCardCollapsed(cardId, collapsed)

    suspend fun getRatingState(): RatingPromptState = prefs.getRatingState()

    suspend fun saveRatingState(state: RatingPromptState): RatingPromptState =
        prefs.saveRatingState(state)

    suspend fun recordAppLaunch(nowMillis: Long = System.currentTimeMillis()): RatingPromptState =
        prefs.recordAppLaunch(nowMillis)

    suspend fun snoozeRatingPrompt(
        nowMillis: Long = System.currentTimeMillis(),
        suppressForever: Boolean = false,
    ): RatingPromptState = prefs.snoozeRatingPrompt(nowMillis, suppressForever)

    suspend fun markRatingSubmitted(suppressForever: Boolean = true): RatingPromptState =
        prefs.markRatingSubmitted(suppressForever)

    suspend fun setDebugProOverride(enabled: Boolean) {
        prefs.setDebugProOverride(enabled)
    }

    suspend fun getOrCalculatePrayerTimes(
        date: JalaliDate,
        prayerSettings: PrayerSettings,
    ): DailyPrayerTimes {
        val cacheKey = "${date.key}|${prayerSettings.cityId}|${prayerSettings.method.name}"
        val cache = prefs.getPrayerCache().toMutableMap()
        val cached = cache[cacheKey]
        if (cached != null &&
            cached.cityName == prayerSettings.cityName &&
            cached.dateKey == date.key &&
            cached.method == prayerSettings.method
        ) {
            return cached.copy(isFromCache = true)
        }
        val calculated = PrayerTimesCalculator.calculateForDate(
            date = date,
            cityId = prayerSettings.cityId,
            cityName = prayerSettings.cityName,
            latitude = prayerSettings.latitude,
            longitude = prayerSettings.longitude,
            method = prayerSettings.method,
        )
        cache[cacheKey] = calculated
        prefs.savePrayerCache(cache)
        return calculated
    }

    suspend fun getSalarySnapshots(): List<SalarySnapshot> =
        salarySnapshotDao.getAllOnce().map { it.toDomain() }

    suspend fun saveSalarySnapshot(snapshot: SalarySnapshot): SalarySnapshot {
        val now = System.currentTimeMillis()
        val existingOnSameDay = salarySnapshotDao.getAllOnce()
            .firstOrNull { it.effectiveFromDateKey == snapshot.effectiveFromDateKey }
        val idToUse = when {
            snapshot.id > 0L -> snapshot.id
            existingOnSameDay != null -> existingOnSameDay.id
            else -> 0L
        }
        val toSave = snapshot.copy(
            id = idToUse,
            createdAt = if (idToUse > 0L && snapshot.createdAt > 0L) snapshot.createdAt else now,
        )
        val generatedId = salarySnapshotDao.upsert(toSave.toEntity())
        return toSave.copy(id = if (idToUse > 0L) idToUse else generatedId)
    }

    suspend fun deleteSalarySnapshot(id: Long) {
        salarySnapshotDao.deleteById(id)
    }

    suspend fun updateSalarySettingsWithSnapshot(
        newSalary: SalarySettings,
        effectiveFromDate: JalaliDate = JalaliDate.today(),
        note: String = "",
    ): WorkSettings {
        val updatedSettings = updateSettings { it.copy(salary = newSalary) }
        if (newSalary.isConfigured) {
            saveSalarySnapshot(
                SalarySnapshot(
                    effectiveFromDateKey = effectiveFromDate.key,
                    effectiveEpochDay = effectiveFromDate.toJulianDayNumber(),
                    monthlyBaseSalary = newSalary.monthlyBaseSalary,
                    standardMonthlyHours = newSalary.standardMonthlyHours.coerceIn(1, 744),
                    overtimeMultiplier = newSalary.overtimeMultiplier.coerceIn(1.0, 5.0),
                    note = note.trim(),
                ),
            )
            prefs.updatePayrollEmployeeSettings { current ->
                val updatedFixed = current.fixedEarnings.toMutableMap()
                updatedFixed[EarningItemType.BASE_SALARY.name] = newSalary.monthlyBaseSalary
                current.copy(
                    currencyLabel = newSalary.currencyLabel.ifBlank { current.currencyLabel },
                    standardMonthlyHours = newSalary.standardMonthlyHours.coerceIn(1, 744),
                    overtimeMultiplierOverride = newSalary.overtimeMultiplier.coerceIn(1.0, 5.0),
                    fixedEarnings = updatedFixed,
                )
            }
        }
        return updatedSettings
    }

    suspend fun getMonthlyPayrolls(): List<MonthlyPayrollRecord> =
        monthlyPayrollDao.getAllOnce().mapNotNull { it.toDomain() }

    suspend fun getMonthlyPayroll(
        employeeId: String = "default",
        jalaliYear: Int,
        jalaliMonth: Int,
    ): MonthlyPayrollRecord? =
        monthlyPayrollDao.getByEmployeeAndMonth(
            employeeId = employeeId.ifBlank { "default" },
            year = jalaliYear,
            month = jalaliMonth,
        )?.toDomain()

    suspend fun saveMonthlyPayroll(
        record: MonthlyPayrollRecord,
        nowMillis: Long = System.currentTimeMillis(),
    ): MonthlyPayrollRecord {
        val empId = record.employeeId.ifBlank { "default" }
        val existing = monthlyPayrollDao.getByEmployeeAndMonth(
            employeeId = empId,
            year = record.jalaliYear,
            month = record.jalaliMonth,
        )
        val idToUse = existing?.id ?: (if (record.id > 0L) record.id else 0L)
        val createdAt = existing?.calculatedAtMillis
            ?: (if (record.calculatedAtMillis > 0L) record.calculatedAtMillis else nowMillis)

        val toSave = record.copy(
            id = idToUse,
            employeeId = empId,
            isSavedSnapshot = true,
            calculatedAtMillis = createdAt,
            updatedAtMillis = nowMillis,
        )
        val generatedId = monthlyPayrollDao.upsert(toSave.toEntity())
        val finalRecord = toSave.copy(id = if (idToUse > 0L) idToUse else generatedId)

        // Remember variable amounts/notes & fixed values for future months without altering past months
        prefs.updatePayrollEmployeeSettings { emp ->
            val nextVarEarnings = emp.lastVariableEarnings.toMutableMap()
            val nextFixedEarnings = emp.fixedEarnings.toMutableMap()
            val nextEarningModes = emp.earningModes.toMutableMap()
            val nextEarningEnabled = emp.earningEnabled.toMutableMap()
            val nextEarningInsurable = emp.earningInsurable.toMutableMap()

            finalRecord.earnings.forEach { line ->
                nextEarningModes[line.type.name] = line.mode
                nextEarningEnabled[line.type.name] = line.enabled
                nextEarningInsurable[line.type.name] = line.isInsurable
                when (line.mode) {
                    PayrollCalculationMode.FIXED -> {
                        nextFixedEarnings[line.type.name] = line.amount
                    }
                    PayrollCalculationMode.VARIABLE -> {
                        if (line.enabled && (line.amount > 0L || line.hours > 0.0 || line.note.isNotBlank())) {
                            nextVarEarnings[line.type.name] = VariableMemoryEntry(
                                amount = line.amount,
                                hours = line.hours,
                                note = line.note,
                                savedYear = finalRecord.jalaliYear,
                                savedMonth = finalRecord.jalaliMonth,
                            )
                        }
                    }
                    PayrollCalculationMode.COMPUTED -> Unit
                }
            }

            val nextVarDeductions = emp.lastVariableDeductions.toMutableMap()
            val nextFixedDeductions = emp.fixedDeductions.toMutableMap()
            val nextDeductionModes = emp.deductionModes.toMutableMap()
            val nextDeductionEnabled = emp.deductionEnabled.toMutableMap()
            val nextDeductionPercentages = emp.deductionPercentages.toMutableMap()
            val nextDeductionPercentageBasis = emp.deductionPercentageBasis.toMutableMap()

            finalRecord.deductions.forEach { line ->
                nextDeductionModes[line.type.name] = line.mode
                nextDeductionEnabled[line.type.name] = line.enabled
                nextDeductionPercentageBasis[line.type.name] = line.percentageBasis
                if (line.mode == DeductionCalculationMode.PERCENTAGE) {
                    nextDeductionPercentages[line.type.name] = line.percentage
                }
                when (line.mode) {
                    DeductionCalculationMode.FIXED -> {
                        nextFixedDeductions[line.type.name] = line.amount
                    }
                    DeductionCalculationMode.VARIABLE -> {
                        if (line.enabled && (line.amount > 0L || line.absentDays > 0 || line.absentHours > 0.0 || line.note.isNotBlank())) {
                            nextVarDeductions[line.type.name] = VariableMemoryEntry(
                                amount = line.amount,
                                absentDays = line.absentDays,
                                absentHours = line.absentHours,
                                note = line.note,
                                savedYear = finalRecord.jalaliYear,
                                savedMonth = finalRecord.jalaliMonth,
                            )
                        }
                    }
                    DeductionCalculationMode.COMPUTED,
                    DeductionCalculationMode.PERCENTAGE,
                    DeductionCalculationMode.MANUAL,
                    -> Unit
                }
            }

            val childCount = finalRecord.earnings
                .firstOrNull { it.type == EarningItemType.CHILD_ALLOWANCE }
                ?.childrenCount ?: emp.eligibleChildrenCount

            emp.copy(
                currencyLabel = finalRecord.currencyLabel.ifBlank { emp.currencyLabel },
                eligibleChildrenCount = childCount,
                fixedEarnings = nextFixedEarnings,
                earningModes = nextEarningModes,
                earningEnabled = nextEarningEnabled,
                earningInsurable = nextEarningInsurable,
                lastVariableEarnings = nextVarEarnings,
                fixedDeductions = nextFixedDeductions,
                deductionPercentages = nextDeductionPercentages,
                deductionPercentageBasis = nextDeductionPercentageBasis,
                deductionModes = nextDeductionModes,
                deductionEnabled = nextDeductionEnabled,
                lastVariableDeductions = nextVarDeductions,
            )
        }

        return finalRecord
    }

    suspend fun deleteMonthlyPayroll(id: Long) {
        monthlyPayrollDao.deleteById(id)
    }

    suspend fun getPayrollEmployeeSettings(): PayrollEmployeeSettings =
        prefs.getPayrollEmployeeSettings()

    suspend fun savePayrollEmployeeSettings(settings: PayrollEmployeeSettings): PayrollEmployeeSettings =
        prefs.savePayrollEmployeeSettings(settings)

    suspend fun updatePayrollEmployeeSettings(
        transform: (PayrollEmployeeSettings) -> PayrollEmployeeSettings,
    ): PayrollEmployeeSettings = prefs.updatePayrollEmployeeSettings(transform)

    suspend fun getAnnualLegalRates(): List<AnnualLegalWageProfile> =
        mergeAnnualLegalProfiles(annualLegalRateDao.getAllOnce().mapNotNull { it.toDomain() })

    suspend fun getAnnualLegalProfile(jalaliYear: Int): AnnualLegalWageProfile =
        annualLegalRateDao.getByYear(jalaliYear)?.toDomain()
            ?: AnnualLegalWageCatalog.defaultProfileForYear(jalaliYear)

    suspend fun saveAnnualLegalProfile(profile: AnnualLegalWageProfile): AnnualLegalWageProfile {
        val toSave = profile.copy(isCustomized = true)
        annualLegalRateDao.upsert(toSave.toEntity())
        return toSave
    }

    suspend fun resetAnnualLegalProfileToDefault(jalaliYear: Int): AnnualLegalWageProfile {
        annualLegalRateDao.deleteByYear(jalaliYear)
        return AnnualLegalWageCatalog.defaultProfileForYear(jalaliYear)
    }

    suspend fun restoreBackup(
        records: List<AttendanceRecord>,
        holidays: List<CustomHoliday>,
        settings: WorkSettings?,
        customAlarms: List<CustomAlarm> = emptyList(),
        salarySnapshots: List<SalarySnapshot> = emptyList(),
        monthlyPayrolls: List<MonthlyPayrollRecord> = emptyList(),
        annualLegalRates: List<AnnualLegalWageProfile> = emptyList(),
        payrollEmployeeSettings: PayrollEmployeeSettings? = null,
    ) {
        val now = System.currentTimeMillis()
        val recordEntities = records.map { r ->
            r.copy(
                id = 0L,
                createdAt = if (r.createdAt > 0L) r.createdAt else now,
                updatedAt = if (r.updatedAt > 0L) r.updatedAt else now,
            ).toEntity()
        }
        attendanceDao.replaceAll(recordEntities)
        holidayDao.replaceAll(holidays.map { it.toEntity() })

        if (customAlarms.isNotEmpty()) {
            val alarmEntities = customAlarms.map { a ->
                a.copy(
                    id = 0L,
                    createdAt = if (a.createdAt > 0L) a.createdAt else now,
                ).toEntity()
            }
            alarmDao.replaceAll(alarmEntities)
        }

        if (salarySnapshots.isNotEmpty()) {
            val snapshotEntities = salarySnapshots.map { s ->
                s.copy(
                    id = 0L,
                    createdAt = if (s.createdAt > 0L) s.createdAt else now,
                ).toEntity()
            }
            salarySnapshotDao.replaceAll(snapshotEntities)
        } else {
            salarySnapshotDao.deleteAll()
        }

        if (monthlyPayrolls.isNotEmpty()) {
            val payrollEntities = monthlyPayrolls
                .distinctBy { Triple(it.employeeId.ifBlank { "default" }, it.jalaliYear, it.jalaliMonth) }
                .map { p ->
                    p.copy(
                        id = 0L,
                        isSavedSnapshot = true,
                        calculatedAtMillis = if (p.calculatedAtMillis > 0L) p.calculatedAtMillis else now,
                        updatedAtMillis = if (p.updatedAtMillis > 0L) p.updatedAtMillis else now,
                    ).toEntity()
                }
            monthlyPayrollDao.replaceAll(payrollEntities)
        } else {
            monthlyPayrollDao.deleteAll()
        }

        if (annualLegalRates.isNotEmpty()) {
            annualLegalRateDao.replaceAll(annualLegalRates.map { it.toEntity(now) })
        } else {
            annualLegalRateDao.deleteAll()
        }

        if (payrollEmployeeSettings != null) {
            prefs.savePayrollEmployeeSettings(payrollEmployeeSettings)
        }

        if (settings != null) {
            val current = getSettings()
            saveSettings(
                settings.copy(
                    themeMode = current.themeMode,
                    appThemeOption = current.appThemeOption,
                    fontOption = current.fontOption,
                    fontScale = current.fontScale,
                    cornerStyle = current.cornerStyle,
                    compactCards = current.compactCards,
                    hasSeenIntro = current.hasSeenIntro,
                    audio = current.audio,
                    reminders = current.reminders,
                    prayer = current.prayer,
                    appLock = current.appLock,
                    updateState = current.updateState,
                    chartStyle = current.chartStyle,
                )
            )
        }
    }

    suspend fun importReportRecords(records: List<AttendanceRecord>) {
        if (records.isEmpty()) return
        val now = System.currentTimeMillis()
        val entities = records.map {
            it.copy(id = 0L, createdAt = now, updatedAt = now).toEntity()
        }
        attendanceDao.insertAll(entities)
    }

    suspend fun deleteAllUserData() {
        attendanceDao.deleteAll()
        holidayDao.deleteAll()
        salarySnapshotDao.deleteAll()
        monthlyPayrollDao.deleteAll()
        annualLegalRateDao.deleteAll()
        prefs.savePayrollEmployeeSettings(PayrollEmployeeSettings())
        updateSettings { it.copy(isDemoModeEnabled = false) }
    }

    suspend fun setDemoMode(enabled: Boolean, referenceToday: JalaliDate) {
        attendanceDao.deleteDemoRecords()
        if (enabled) {
            val settings = getSettings()
            val samples = generateSampleMonthRecords(referenceToday, settings)
            attendanceDao.insertAll(samples.map { it.toEntity() })
            updateSettings { it.copy(isDemoModeEnabled = true) }
        } else {
            updateSettings { it.copy(isDemoModeEnabled = false) }
        }
    }

    private fun generateSampleMonthRecords(
        today: JalaliDate,
        settings: WorkSettings,
    ): List<AttendanceRecord> {
        val list = mutableListOf<AttendanceRecord>()
        val maxDay = maxOf(1, today.day)
        var workCount = 0
        val now = System.currentTimeMillis()

        for (d in 1..maxDay) {
            val date = JalaliDate(today.year, today.month, d)
            if (settings.isNonWorkingDay(date, false)) continue
            workCount++
            when (workCount) {
                3 -> {
                    list.add(
                        AttendanceRecord(
                            date = date,
                            recordType = RecordType.ANNUAL_LEAVE,
                            arrivalMinutes = null,
                            departureMinutes = null,
                            notes = "مرخصی روزانه (داده آزمایشی)",
                            isDemoData = true,
                            createdAt = now,
                            updatedAt = now,
                        )
                    )
                }
                5 -> {
                    val calc = WorkCalculator.calculateWorkMetrics(
                        date = date,
                        arrivalMinutes = 8 * 60 + 30,
                        departureMinutes = 15 * 60,
                        breakMinutes = 30,
                        isOvernight = false,
                        isCustomHoliday = false,
                        settings = settings,
                    )
                    list.add(
                        AttendanceRecord(
                            date = date,
                            recordType = RecordType.WORK,
                            arrivalMinutes = 8 * 60 + 30,
                            departureMinutes = 15 * 60,
                            breakMinutes = 30,
                            netMinutes = calc.netMinutes,
                            overtimeMinutes = calc.overtimeMinutes,
                            shortageMinutes = calc.shortageMinutes,
                            notes = "خروج زودتر با مرخصی ساعتی",
                            isDemoData = true,
                            createdAt = now,
                            updatedAt = now,
                        )
                    )
                    list.add(
                        AttendanceRecord(
                            date = date,
                            recordType = RecordType.HOURLY_LEAVE,
                            arrivalMinutes = null,
                            departureMinutes = null,
                            leaveMinutes = 120,
                            notes = "۲ ساعت مرخصی امور شخصی",
                            isDemoData = true,
                            createdAt = now,
                            updatedAt = now,
                        )
                    )
                }
                7 -> {
                    list.add(
                        AttendanceRecord(
                            date = date,
                            recordType = RecordType.BUSINESS_TRIP,
                            arrivalMinutes = null,
                            departureMinutes = null,
                            notes = "ماموریت بازدید پروژه",
                            isDemoData = true,
                            createdAt = now,
                            updatedAt = now,
                        )
                    )
                }
                8 -> {
                    val calc = WorkCalculator.calculateWorkMetrics(
                        date = date,
                        arrivalMinutes = 20 * 60,
                        departureMinutes = 5 * 60 + 30,
                        breakMinutes = 45,
                        isOvernight = true,
                        isCustomHoliday = false,
                        settings = settings,
                    )
                    list.add(
                        AttendanceRecord(
                            date = date,
                            recordType = RecordType.WORK,
                            arrivalMinutes = 20 * 60,
                            departureMinutes = 5 * 60 + 30,
                            breakMinutes = 45,
                            isOvernight = true,
                            netMinutes = calc.netMinutes,
                            overtimeMinutes = calc.overtimeMinutes,
                            shortageMinutes = calc.shortageMinutes,
                            notes = "شیفت شبانه نگهداری سیستم",
                            isDemoData = true,
                            createdAt = now,
                            updatedAt = now,
                        )
                    )
                }
                10 -> {
                    list.add(
                        AttendanceRecord(
                            date = date,
                            recordType = RecordType.AUTHORIZED_ABSENCE,
                            arrivalMinutes = null,
                            departureMinutes = null,
                            notes = "غیبت با هماهنگی قبلی",
                            isDemoData = true,
                            createdAt = now,
                            updatedAt = now,
                        )
                    )
                }
                else -> {
                    val departureMin = if (workCount % 2 == 0) 17 * 60 + 45 else 16 * 60 + 30
                    val calc = WorkCalculator.calculateWorkMetrics(
                        date = date,
                        arrivalMinutes = 8 * 60,
                        departureMinutes = departureMin,
                        breakMinutes = 30,
                        isOvernight = false,
                        isCustomHoliday = false,
                        settings = settings,
                    )
                    list.add(
                        AttendanceRecord(
                            date = date,
                            recordType = RecordType.WORK,
                            arrivalMinutes = 8 * 60,
                            departureMinutes = departureMin,
                            breakMinutes = 30,
                            netMinutes = calc.netMinutes,
                            overtimeMinutes = calc.overtimeMinutes,
                            shortageMinutes = calc.shortageMinutes,
                            notes = if (workCount == 1) "روز عادی کاری" else "",
                            isDemoData = true,
                            createdAt = now,
                            updatedAt = now,
                        )
                    )
                }
            }
        }
        return list
    }
}
