package com.example.data.repository

import android.content.Context
import com.example.data.local.KarbanDatabase
import com.example.data.local.KarbanPreferencesStore
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.domain.calculation.WorkCalculator
import com.example.domain.jalali.JalaliDate
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.CustomAlarm
import com.example.domain.model.CustomHoliday
import com.example.domain.model.DailyPrayerTimes
import com.example.domain.model.PrayerSettings
import com.example.domain.model.ProEntitlement
import com.example.domain.model.RatingPromptState
import com.example.domain.model.RecordType
import com.example.domain.model.SalarySettings
import com.example.domain.model.SalarySnapshot
import com.example.domain.model.WorkSettings
import com.example.domain.prayer.PrayerTimesCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AttendanceRepository(context: Context) {
    private val db = KarbanDatabase.getInstance(context)
    private val attendanceDao = db.attendanceDao()
    private val holidayDao = db.holidayDao()
    private val alarmDao = db.alarmDao()
    private val salarySnapshotDao = db.salarySnapshotDao()
    private val prefs = KarbanPreferencesStore(context)

    val recordsFlow: Flow<List<AttendanceRecord>> =
        attendanceDao.observeAll().map { list -> list.mapNotNull { it.toDomain() } }

    val holidaysFlow: Flow<List<CustomHoliday>> =
        holidayDao.observeAll().map { list -> list.map { it.toDomain() } }

    val alarmsFlow: Flow<List<CustomAlarm>> =
        alarmDao.observeAll().map { list -> list.map { it.toDomain() } }

    val salarySnapshotsFlow: Flow<List<SalarySnapshot>> =
        salarySnapshotDao.observeAll().map { list -> list.map { it.toDomain() } }

    val settingsFlow: Flow<WorkSettings> = prefs.settingsFlow
    val proEntitlementFlow: Flow<ProEntitlement> = prefs.proEntitlementFlow
    val proPreviewConsumedFlow: Flow<Boolean> = prefs.proPreviewConsumedFlow
    val collapsedCardsFlow: Flow<Set<String>> = prefs.collapsedCardsFlow
    val ratingStateFlow: Flow<RatingPromptState> = prefs.ratingStateFlow
    val debugProOverrideFlow: Flow<Boolean> = prefs.debugProOverrideFlow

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
        }
        return updatedSettings
    }

    suspend fun restoreBackup(
        records: List<AttendanceRecord>,
        holidays: List<CustomHoliday>,
        settings: WorkSettings?,
        customAlarms: List<CustomAlarm> = emptyList(),
        salarySnapshots: List<SalarySnapshot> = emptyList(),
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
