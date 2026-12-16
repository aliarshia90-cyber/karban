package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.domain.jalali.JalaliDate
import com.example.domain.model.AlertSoundOption
import com.example.domain.model.AnnualLegalWageProfile
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.BazaarRatingPolicy
import com.example.domain.model.CardCollapseIds
import com.example.domain.model.CustomAlarm
import com.example.domain.model.CustomHoliday
import com.example.domain.model.DailyPrayerTimes
import com.example.domain.model.MonthlyPayrollRecord
import com.example.domain.model.PayrollEmployeeSettings
import com.example.domain.model.ProEntitlement
import com.example.domain.model.RatingPromptState
import com.example.domain.model.RecordType
import com.example.domain.model.SalarySnapshot
import com.example.domain.model.WorkSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

@Entity(tableName = "attendance_records")
data class AttendanceRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val dateKey: String,
    val jalaliYear: Int,
    val jalaliMonth: Int,
    val jalaliDay: Int,
    val recordType: String,
    val arrivalMinutes: Int?,
    val departureMinutes: Int?,
    val breakMinutes: Int,
    val isOvernight: Boolean,
    val leaveMinutes: Int,
    val netMinutes: Int,
    val overtimeMinutes: Int,
    val shortageMinutes: Int,
    val isManualOverride: Boolean,
    val isManualEntry: Boolean = false,
    val breakStartMinutes: Int? = null,
    val breakEndMinutes: Int? = null,
    val notes: String,
    val isDemoData: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
)

fun AttendanceRecordEntity.toDomain(): AttendanceRecord? {
    val parsedDate = JalaliDate.parseKey(dateKey)
        ?: runCatching { JalaliDate(jalaliYear, jalaliMonth, jalaliDay) }.getOrNull()
        ?: return null
    val type = runCatching { RecordType.valueOf(recordType) }.getOrDefault(RecordType.WORK)
    return AttendanceRecord(
        id = id,
        date = parsedDate,
        recordType = type,
        arrivalMinutes = arrivalMinutes,
        departureMinutes = departureMinutes,
        breakMinutes = breakMinutes,
        isOvernight = isOvernight,
        leaveMinutes = leaveMinutes,
        netMinutes = netMinutes,
        overtimeMinutes = overtimeMinutes,
        shortageMinutes = shortageMinutes,
        isManualOverride = isManualOverride,
        isManualEntry = isManualEntry,
        breakStartMinutes = breakStartMinutes,
        breakEndMinutes = breakEndMinutes,
        notes = notes,
        isDemoData = isDemoData,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}

fun AttendanceRecord.toEntity(): AttendanceRecordEntity = AttendanceRecordEntity(
    id = if (id > 0L) id else 0L,
    dateKey = date.key,
    jalaliYear = date.year,
    jalaliMonth = date.month,
    jalaliDay = date.day,
    recordType = recordType.name,
    arrivalMinutes = arrivalMinutes,
    departureMinutes = departureMinutes,
    breakMinutes = breakMinutes,
    isOvernight = isOvernight,
    leaveMinutes = leaveMinutes,
    netMinutes = netMinutes,
    overtimeMinutes = overtimeMinutes,
    shortageMinutes = shortageMinutes,
    isManualOverride = isManualOverride,
    isManualEntry = isManualEntry,
    breakStartMinutes = breakStartMinutes,
    breakEndMinutes = breakEndMinutes,
    notes = notes,
    isDemoData = isDemoData,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

@Entity(tableName = "custom_holidays")
data class CustomHolidayEntity(
    @PrimaryKey
    val dateKey: String,
    val title: String,
)

fun CustomHolidayEntity.toDomain(): CustomHoliday = CustomHoliday(dateKey = dateKey, title = title)
fun CustomHoliday.toEntity(): CustomHolidayEntity = CustomHolidayEntity(dateKey = dateKey, title = title)

@Entity(tableName = "custom_alarms")
data class CustomAlarmEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val label: String,
    val minutesOfDay: Int,
    val activeWeekdaysCsv: String,
    val isEnabled: Boolean,
    val sound: String,
    val volume: Float,
    val createdAt: Long,
)

fun CustomAlarmEntity.toDomain(): CustomAlarm {
    val weekdays = activeWeekdaysCsv
        .split(',')
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it in 0..6 }
        .ifEmpty { listOf(0, 1, 2, 3, 4) }
    val soundOption = runCatching { AlertSoundOption.valueOf(sound) }
        .getOrDefault(AlertSoundOption.SOFT_CHIME)
    return CustomAlarm(
        id = id,
        label = label,
        minutesOfDay = minutesOfDay,
        activeWeekdays = weekdays,
        isEnabled = isEnabled,
        sound = soundOption,
        volume = volume,
        createdAt = createdAt,
    )
}

fun CustomAlarm.toEntity(): CustomAlarmEntity = CustomAlarmEntity(
    id = if (id > 0L) id else 0L,
    label = label,
    minutesOfDay = minutesOfDay,
    activeWeekdaysCsv = activeWeekdays.distinct().sorted().joinToString(","),
    isEnabled = isEnabled,
    sound = sound.name,
    volume = volume,
    createdAt = createdAt,
)

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance_records ORDER BY jalaliYear DESC, jalaliMonth DESC, jalaliDay DESC, id DESC")
    fun observeAll(): Flow<List<AttendanceRecordEntity>>

    @Query("SELECT * FROM attendance_records ORDER BY jalaliYear DESC, jalaliMonth DESC, jalaliDay DESC, id DESC")
    suspend fun getAllOnce(): List<AttendanceRecordEntity>

    @Query("SELECT * FROM attendance_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): AttendanceRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AttendanceRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<AttendanceRecordEntity>)

    @Query("DELETE FROM attendance_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM attendance_records WHERE isDemoData = 1")
    suspend fun deleteDemoRecords()

    @Query("DELETE FROM attendance_records")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(entities: List<AttendanceRecordEntity>) {
        deleteAll()
        if (entities.isNotEmpty()) {
            insertAll(entities)
        }
    }
}

@Dao
interface CustomHolidayDao {
    @Query("SELECT * FROM custom_holidays ORDER BY dateKey ASC")
    fun observeAll(): Flow<List<CustomHolidayEntity>>

    @Query("SELECT * FROM custom_holidays ORDER BY dateKey ASC")
    suspend fun getAllOnce(): List<CustomHolidayEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CustomHolidayEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<CustomHolidayEntity>)

    @Query("DELETE FROM custom_holidays WHERE dateKey = :dateKey")
    suspend fun deleteByDateKey(dateKey: String)

    @Query("DELETE FROM custom_holidays")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(entities: List<CustomHolidayEntity>) {
        deleteAll()
        if (entities.isNotEmpty()) {
            insertAll(entities)
        }
    }
}

@Dao
interface CustomAlarmDao {
    @Query("SELECT * FROM custom_alarms ORDER BY minutesOfDay ASC, id ASC")
    fun observeAll(): Flow<List<CustomAlarmEntity>>

    @Query("SELECT * FROM custom_alarms ORDER BY minutesOfDay ASC, id ASC")
    suspend fun getAllOnce(): List<CustomAlarmEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CustomAlarmEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<CustomAlarmEntity>)

    @Query("DELETE FROM custom_alarms WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM custom_alarms")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(entities: List<CustomAlarmEntity>) {
        deleteAll()
        if (entities.isNotEmpty()) {
            insertAll(entities)
        }
    }
}

@Entity(tableName = "salary_snapshots")
data class SalarySnapshotEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val effectiveFromDateKey: String,
    val effectiveEpochDay: Int,
    val monthlyBaseSalary: Long,
    val standardMonthlyHours: Int,
    val overtimeMultiplier: Double,
    val note: String,
    val createdAt: Long,
)

fun SalarySnapshotEntity.toDomain(): SalarySnapshot = SalarySnapshot(
    id = id,
    effectiveFromDateKey = effectiveFromDateKey,
    effectiveEpochDay = effectiveEpochDay,
    monthlyBaseSalary = monthlyBaseSalary,
    standardMonthlyHours = standardMonthlyHours,
    overtimeMultiplier = overtimeMultiplier,
    note = note,
    createdAt = createdAt,
)

fun SalarySnapshot.toEntity(): SalarySnapshotEntity = SalarySnapshotEntity(
    id = if (id > 0L) id else 0L,
    effectiveFromDateKey = effectiveFromDateKey,
    effectiveEpochDay = effectiveEpochDay,
    monthlyBaseSalary = monthlyBaseSalary,
    standardMonthlyHours = standardMonthlyHours,
    overtimeMultiplier = overtimeMultiplier,
    note = note,
    createdAt = createdAt,
)

@Dao
interface SalarySnapshotDao {
    @Query("SELECT * FROM salary_snapshots ORDER BY effectiveEpochDay ASC, createdAt ASC, id ASC")
    fun observeAll(): Flow<List<SalarySnapshotEntity>>

    @Query("SELECT * FROM salary_snapshots ORDER BY effectiveEpochDay ASC, createdAt ASC, id ASC")
    suspend fun getAllOnce(): List<SalarySnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SalarySnapshotEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<SalarySnapshotEntity>)

    @Query("DELETE FROM salary_snapshots WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM salary_snapshots")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(entities: List<SalarySnapshotEntity>) {
        deleteAll()
        if (entities.isNotEmpty()) {
            insertAll(entities)
        }
    }
}

@Entity(
    tableName = "monthly_payrolls",
    indices = [
        Index(value = ["employeeId", "jalaliYear", "jalaliMonth"], unique = true),
    ],
)
data class MonthlyPayrollEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val employeeId: String,
    val jalaliYear: Int,
    val jalaliMonth: Int,
    val currencyLabel: String,
    val linkedSalarySnapshotId: Long?,
    val grossEarnings: Long,
    val totalDeductions: Long,
    val netPay: Long,
    val insurableBase: Long,
    val isManuallyConfirmed: Boolean,
    val payloadJson: String,
    val calculatedAtMillis: Long,
    val updatedAtMillis: Long,
)

private val payrollRoomJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

fun MonthlyPayrollEntity.toDomain(): MonthlyPayrollRecord? {
    return runCatching {
        payrollRoomJson.decodeFromString(MonthlyPayrollRecord.serializer(), payloadJson).copy(
            id = id,
            isSavedSnapshot = true,
        )
    }.getOrNull()
}

fun MonthlyPayrollRecord.toEntity(): MonthlyPayrollEntity {
    val normalized = copy(
        employeeId = employeeId.ifBlank { "default" },
        isSavedSnapshot = true,
    )
    return MonthlyPayrollEntity(
        id = if (id > 0L) id else 0L,
        employeeId = normalized.employeeId,
        jalaliYear = normalized.jalaliYear,
        jalaliMonth = normalized.jalaliMonth,
        currencyLabel = normalized.currencyLabel.ifBlank { "تومان" },
        linkedSalarySnapshotId = normalized.linkedSalarySnapshotId,
        grossEarnings = normalized.grossEarnings,
        totalDeductions = normalized.totalDeductions,
        netPay = normalized.netPay,
        insurableBase = normalized.ssoCappedInsurableBase,
        isManuallyConfirmed = normalized.isManuallyConfirmed,
        payloadJson = payrollRoomJson.encodeToString(MonthlyPayrollRecord.serializer(), normalized),
        calculatedAtMillis = normalized.calculatedAtMillis,
        updatedAtMillis = normalized.updatedAtMillis,
    )
}

@Dao
interface MonthlyPayrollDao {
    @Query("SELECT * FROM monthly_payrolls ORDER BY jalaliYear DESC, jalaliMonth DESC, id DESC")
    fun observeAll(): Flow<List<MonthlyPayrollEntity>>

    @Query("SELECT * FROM monthly_payrolls ORDER BY jalaliYear DESC, jalaliMonth DESC, id DESC")
    suspend fun getAllOnce(): List<MonthlyPayrollEntity>

    @Query("SELECT * FROM monthly_payrolls WHERE employeeId = :employeeId AND jalaliYear = :year AND jalaliMonth = :month LIMIT 1")
    suspend fun getByEmployeeAndMonth(employeeId: String, year: Int, month: Int): MonthlyPayrollEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MonthlyPayrollEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStrict(entity: MonthlyPayrollEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<MonthlyPayrollEntity>)

    @Query("DELETE FROM monthly_payrolls WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM monthly_payrolls")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(entities: List<MonthlyPayrollEntity>) {
        deleteAll()
        if (entities.isNotEmpty()) {
            insertAll(entities)
        }
    }
}

@Entity(tableName = "annual_legal_rates")
data class AnnualLegalRateEntity(
    @PrimaryKey
    val jalaliYear: Int,
    val isCustomized: Boolean,
    val payloadJson: String,
    val updatedAtMillis: Long,
)

fun AnnualLegalRateEntity.toDomain(): AnnualLegalWageProfile? {
    return runCatching {
        payrollRoomJson.decodeFromString(AnnualLegalWageProfile.serializer(), payloadJson).copy(
            jalaliYear = jalaliYear,
            isCustomized = isCustomized,
        )
    }.getOrNull()
}

fun AnnualLegalWageProfile.toEntity(nowMillis: Long = System.currentTimeMillis()): AnnualLegalRateEntity {
    return AnnualLegalRateEntity(
        jalaliYear = jalaliYear,
        isCustomized = isCustomized,
        payloadJson = payrollRoomJson.encodeToString(AnnualLegalWageProfile.serializer(), this),
        updatedAtMillis = nowMillis,
    )
}

@Dao
interface AnnualLegalRateDao {
    @Query("SELECT * FROM annual_legal_rates ORDER BY jalaliYear DESC")
    fun observeAll(): Flow<List<AnnualLegalRateEntity>>

    @Query("SELECT * FROM annual_legal_rates ORDER BY jalaliYear DESC")
    suspend fun getAllOnce(): List<AnnualLegalRateEntity>

    @Query("SELECT * FROM annual_legal_rates WHERE jalaliYear = :year LIMIT 1")
    suspend fun getByYear(year: Int): AnnualLegalRateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AnnualLegalRateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<AnnualLegalRateEntity>)

    @Query("DELETE FROM annual_legal_rates WHERE jalaliYear = :year")
    suspend fun deleteByYear(year: Int)

    @Query("DELETE FROM annual_legal_rates")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(entities: List<AnnualLegalRateEntity>) {
        deleteAll()
        if (entities.isNotEmpty()) {
            insertAll(entities)
        }
    }
}

@Database(
    entities = [
        AttendanceRecordEntity::class,
        CustomHolidayEntity::class,
        CustomAlarmEntity::class,
        SalarySnapshotEntity::class,
        MonthlyPayrollEntity::class,
        AnnualLegalRateEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class KarbanDatabase : RoomDatabase() {
    abstract fun attendanceDao(): AttendanceDao
    abstract fun holidayDao(): CustomHolidayDao
    abstract fun alarmDao(): CustomAlarmDao
    abstract fun salarySnapshotDao(): SalarySnapshotDao
    abstract fun monthlyPayrollDao(): MonthlyPayrollDao
    abstract fun annualLegalRateDao(): AnnualLegalRateDao

    companion object {
        @Volatile
        private var INSTANCE: KarbanDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE attendance_records ADD COLUMN isManualEntry INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE attendance_records ADD COLUMN breakStartMinutes INTEGER")
                db.execSQL("ALTER TABLE attendance_records ADD COLUMN breakEndMinutes INTEGER")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS salary_snapshots (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        effectiveFromDateKey TEXT NOT NULL,
                        effectiveEpochDay INTEGER NOT NULL,
                        monthlyBaseSalary INTEGER NOT NULL,
                        standardMonthlyHours INTEGER NOT NULL,
                        overtimeMultiplier REAL NOT NULL,
                        note TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS monthly_payrolls (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        employeeId TEXT NOT NULL,
                        jalaliYear INTEGER NOT NULL,
                        jalaliMonth INTEGER NOT NULL,
                        currencyLabel TEXT NOT NULL,
                        linkedSalarySnapshotId INTEGER,
                        grossEarnings INTEGER NOT NULL,
                        totalDeductions INTEGER NOT NULL,
                        netPay INTEGER NOT NULL,
                        insurableBase INTEGER NOT NULL,
                        isManuallyConfirmed INTEGER NOT NULL,
                        payloadJson TEXT NOT NULL,
                        calculatedAtMillis INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE UNIQUE INDEX IF NOT EXISTS index_monthly_payrolls_employeeId_jalaliYear_jalaliMonth
                    ON monthly_payrolls (employeeId, jalaliYear, jalaliMonth)
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS annual_legal_rates (
                        jalaliYear INTEGER NOT NULL PRIMARY KEY,
                        isCustomized INTEGER NOT NULL,
                        payloadJson TEXT NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        fun getInstance(context: Context): KarbanDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KarbanDatabase::class.java,
                    "karban_attendance.db",
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { INSTANCE = it }
            }
        }
    }
}

private val Context.karbanDataStore: DataStore<Preferences> by preferencesDataStore(name = "karban_prefs")

class KarbanPreferencesStore(context: Context) {
    private val appContext = context.applicationContext
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val SETTINGS_JSON = stringPreferencesKey("karban_settings_json_v1")
        val PRO_JSON = stringPreferencesKey("karban_pro_entitlement_json_v1")
        val PRAYER_CACHE_JSON = stringPreferencesKey("karban_prayer_cache_json_v1")
        val PRO_PREVIEW_CONSUMED = booleanPreferencesKey("pro_preview_consumed")
        val COLLAPSED_CARDS = stringSetPreferencesKey("karban_collapsed_cards_v1")
        val COLLAPSED_DEFAULT_MIGRATED_V2 = booleanPreferencesKey("karban_collapsed_default_migrated_v2")
        val COLLAPSED_DEFAULT_MIGRATED_V3 = booleanPreferencesKey("karban_collapsed_default_migrated_v3")
        val COLLAPSED_DEFAULT_MIGRATED_V4 = booleanPreferencesKey("karban_collapsed_default_migrated_v4")
        val RATING_STATE_JSON = stringPreferencesKey("karban_rating_prompt_state_v1")
        val DEBUG_PRO_OVERRIDE = booleanPreferencesKey("debug_pro_override_v1")
        val PAYROLL_EMPLOYEE_SETTINGS_JSON = stringPreferencesKey("karban_payroll_employee_settings_v1")
    }

    val settingsFlow: Flow<WorkSettings> = appContext.karbanDataStore.data.map { prefs ->
        decodeSettings(prefs[Keys.SETTINGS_JSON])
    }

    val payrollEmployeeSettingsFlow: Flow<PayrollEmployeeSettings> = appContext.karbanDataStore.data.map { prefs ->
        decodePayrollEmployeeSettings(prefs[Keys.PAYROLL_EMPLOYEE_SETTINGS_JSON])
    }

    val proEntitlementFlow: Flow<ProEntitlement> = appContext.karbanDataStore.data.map { prefs ->
        decodePro(prefs[Keys.PRO_JSON])
    }

    val proPreviewConsumedFlow: Flow<Boolean> = appContext.karbanDataStore.data.map { prefs ->
        prefs[Keys.PRO_PREVIEW_CONSUMED] ?: false
    }

    val collapsedCardsFlow: Flow<Set<String>> = appContext.karbanDataStore.data.map { prefs ->
        resolveCollapsedCards(prefs)
    }

    private fun resolveCollapsedCards(prefs: Preferences): Set<String> {
        val migratedV2 = prefs[Keys.COLLAPSED_DEFAULT_MIGRATED_V2] ?: false
        if (!migratedV2) {
            return CardCollapseIds.ALL_DEFAULT_COLLAPSED
        }
        var existing = prefs[Keys.COLLAPSED_CARDS] ?: CardCollapseIds.ALL_DEFAULT_COLLAPSED
        val migratedV3 = prefs[Keys.COLLAPSED_DEFAULT_MIGRATED_V3] ?: false
        if (!migratedV3) {
            existing = existing + CardCollapseIds.ADDED_IN_V3
        }
        val migratedV4 = prefs[Keys.COLLAPSED_DEFAULT_MIGRATED_V4] ?: false
        if (!migratedV4) {
            existing = existing + CardCollapseIds.ADDED_IN_V4
        }
        return existing
    }

    val ratingStateFlow: Flow<RatingPromptState> = appContext.karbanDataStore.data.map { prefs ->
        decodeRatingState(prefs[Keys.RATING_STATE_JSON])
    }

    val debugProOverrideFlow: Flow<Boolean> = appContext.karbanDataStore.data.map { prefs ->
        if (BuildConfig.DEBUG) prefs[Keys.DEBUG_PRO_OVERRIDE] ?: false else false
    }

    private suspend fun editPrefs(transform: (MutablePreferences) -> Unit) {
        withContext(Dispatchers.IO) {
            appContext.karbanDataStore.edit(transform)
        }
    }

    private suspend fun <T> readFirst(flow: Flow<T>): T =
        withContext(Dispatchers.IO) { flow.first() }

    suspend fun consumeFirstLaunchProPreviewIfEligible(): Boolean {
        var grantedThisSession = false
        editPrefs { prefs ->
            val alreadyConsumed = prefs[Keys.PRO_PREVIEW_CONSUMED] ?: false
            if (!alreadyConsumed) {
                prefs[Keys.PRO_PREVIEW_CONSUMED] = true
                grantedThisSession = true
            }
        }
        return grantedThisSession
    }

    suspend fun ensureCollapsedByDefaultMigration(): Set<String> {
        var result: Set<String> = CardCollapseIds.ALL_DEFAULT_COLLAPSED
        editPrefs { prefs ->
            val resolved = resolveCollapsedCards(prefs)
            prefs[Keys.COLLAPSED_CARDS] = resolved
            prefs[Keys.COLLAPSED_DEFAULT_MIGRATED_V2] = true
            prefs[Keys.COLLAPSED_DEFAULT_MIGRATED_V3] = true
            prefs[Keys.COLLAPSED_DEFAULT_MIGRATED_V4] = true
            result = resolved
        }
        return result
    }

    suspend fun toggleCardCollapsed(cardId: String): Set<String> {
        var updated: Set<String> = CardCollapseIds.ALL_DEFAULT_COLLAPSED
        editPrefs { prefs ->
            val current = resolveCollapsedCards(prefs)
            updated = if (cardId in current) current - cardId else current + cardId
            prefs[Keys.COLLAPSED_CARDS] = updated
            prefs[Keys.COLLAPSED_DEFAULT_MIGRATED_V2] = true
            prefs[Keys.COLLAPSED_DEFAULT_MIGRATED_V3] = true
            prefs[Keys.COLLAPSED_DEFAULT_MIGRATED_V4] = true
        }
        return updated
    }

    suspend fun setCardCollapsed(cardId: String, collapsed: Boolean): Set<String> {
        var updated: Set<String> = CardCollapseIds.ALL_DEFAULT_COLLAPSED
        editPrefs { prefs ->
            val current = resolveCollapsedCards(prefs)
            updated = if (collapsed) current + cardId else current - cardId
            prefs[Keys.COLLAPSED_CARDS] = updated
            prefs[Keys.COLLAPSED_DEFAULT_MIGRATED_V2] = true
            prefs[Keys.COLLAPSED_DEFAULT_MIGRATED_V3] = true
            prefs[Keys.COLLAPSED_DEFAULT_MIGRATED_V4] = true
        }
        return updated
    }

    suspend fun getRatingState(): RatingPromptState = readFirst(ratingStateFlow)

    suspend fun saveRatingState(state: RatingPromptState): RatingPromptState {
        editPrefs { prefs ->
            prefs[Keys.RATING_STATE_JSON] = json.encodeToString(RatingPromptState.serializer(), state)
        }
        return state
    }

    suspend fun recordAppLaunch(nowMillis: Long = System.currentTimeMillis()): RatingPromptState {
        var updated = RatingPromptState()
        editPrefs { prefs ->
            val current = decodeRatingState(prefs[Keys.RATING_STATE_JSON])
            val firstSeen = if (current.firstSeenMillis > 0L) current.firstSeenMillis else nowMillis
            updated = current.copy(
                launchCount = current.launchCount + 1,
                firstSeenMillis = firstSeen,
            )
            prefs[Keys.RATING_STATE_JSON] = json.encodeToString(RatingPromptState.serializer(), updated)
        }
        return updated
    }

    suspend fun snoozeRatingPrompt(
        nowMillis: Long = System.currentTimeMillis(),
        suppressForever: Boolean = false,
    ): RatingPromptState {
        var updated = RatingPromptState()
        editPrefs { prefs ->
            val current = decodeRatingState(prefs[Keys.RATING_STATE_JSON])
            updated = current.copy(
                permanentlySuppressed = current.permanentlySuppressed || suppressForever,
                snoozedUntilMillis = if (suppressForever) {
                    current.snoozedUntilMillis
                } else {
                    nowMillis + BazaarRatingPolicy.SNOOZE_DURATION_MILLIS
                },
            )
            prefs[Keys.RATING_STATE_JSON] = json.encodeToString(RatingPromptState.serializer(), updated)
        }
        return updated
    }

    suspend fun markRatingSubmitted(suppressForever: Boolean = true): RatingPromptState {
        var updated = RatingPromptState()
        editPrefs { prefs ->
            val current = decodeRatingState(prefs[Keys.RATING_STATE_JSON])
            updated = current.copy(
                hasSubmittedOrOpenedStore = true,
                permanentlySuppressed = current.permanentlySuppressed || suppressForever,
            )
            prefs[Keys.RATING_STATE_JSON] = json.encodeToString(RatingPromptState.serializer(), updated)
        }
        return updated
    }

    suspend fun setDebugProOverride(enabled: Boolean) {
        if (!BuildConfig.DEBUG) return
        editPrefs { prefs ->
            prefs[Keys.DEBUG_PRO_OVERRIDE] = enabled
        }
    }

    internal suspend fun seedLegacyPreV2CollapsedCardsForTest(cards: Set<String>) {
        editPrefs { prefs ->
            prefs[Keys.COLLAPSED_CARDS] = cards
            prefs.remove(Keys.COLLAPSED_DEFAULT_MIGRATED_V2)
            prefs.remove(Keys.COLLAPSED_DEFAULT_MIGRATED_V3)
            prefs.remove(Keys.COLLAPSED_DEFAULT_MIGRATED_V4)
        }
    }

    internal suspend fun clearAllForTest() {
        editPrefs { it.clear() }
    }

    suspend fun getSettings(): WorkSettings = readFirst(settingsFlow)

    suspend fun saveSettings(settings: WorkSettings): WorkSettings {
        editPrefs { prefs ->
            prefs[Keys.SETTINGS_JSON] = json.encodeToString(WorkSettings.serializer(), settings)
        }
        return settings
    }

    suspend fun updateSettings(transform: (WorkSettings) -> WorkSettings): WorkSettings {
        var result = WorkSettings()
        editPrefs { prefs ->
            val current = decodeSettings(prefs[Keys.SETTINGS_JSON])
            result = transform(current)
            prefs[Keys.SETTINGS_JSON] = json.encodeToString(WorkSettings.serializer(), result)
        }
        return result
    }

    suspend fun getPayrollEmployeeSettings(): PayrollEmployeeSettings =
        readFirst(payrollEmployeeSettingsFlow)

    suspend fun savePayrollEmployeeSettings(settings: PayrollEmployeeSettings): PayrollEmployeeSettings {
        editPrefs { prefs ->
            prefs[Keys.PAYROLL_EMPLOYEE_SETTINGS_JSON] =
                json.encodeToString(PayrollEmployeeSettings.serializer(), settings)
        }
        return settings
    }

    suspend fun updatePayrollEmployeeSettings(
        transform: (PayrollEmployeeSettings) -> PayrollEmployeeSettings,
    ): PayrollEmployeeSettings {
        var result = PayrollEmployeeSettings()
        editPrefs { prefs ->
            val current = decodePayrollEmployeeSettings(prefs[Keys.PAYROLL_EMPLOYEE_SETTINGS_JSON])
            result = transform(current)
            prefs[Keys.PAYROLL_EMPLOYEE_SETTINGS_JSON] =
                json.encodeToString(PayrollEmployeeSettings.serializer(), result)
        }
        return result
    }

    suspend fun getProEntitlement(): ProEntitlement = readFirst(proEntitlementFlow)

    suspend fun saveProEntitlement(entitlement: ProEntitlement): ProEntitlement {
        editPrefs { prefs ->
            prefs[Keys.PRO_JSON] = json.encodeToString(ProEntitlement.serializer(), entitlement)
        }
        return entitlement
    }

    suspend fun clearProEntitlement(): ProEntitlement {
        val defaultVal = ProEntitlement()
        saveProEntitlement(defaultVal)
        return defaultVal
    }

    suspend fun getPrayerCache(): Map<String, DailyPrayerTimes> {
        val prefs = readFirst(appContext.karbanDataStore.data)
        val raw = prefs[Keys.PRAYER_CACHE_JSON] ?: return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, DailyPrayerTimes>>(raw)
        }.getOrDefault(emptyMap())
    }

    suspend fun savePrayerCache(cache: Map<String, DailyPrayerTimes>) {
        val trimmed = if (cache.size > 90) {
            cache.entries.toList().takeLast(90).associate { it.key to it.value }
        } else {
            cache
        }
        editPrefs { prefs ->
            prefs[Keys.PRAYER_CACHE_JSON] = json.encodeToString(trimmed)
        }
    }

    private fun decodeSettings(raw: String?): WorkSettings {
        if (raw.isNullOrBlank()) return WorkSettings()
        return runCatching {
            json.decodeFromString(WorkSettings.serializer(), raw)
        }.getOrDefault(WorkSettings())
    }

    private fun decodePayrollEmployeeSettings(raw: String?): PayrollEmployeeSettings {
        if (raw.isNullOrBlank()) return PayrollEmployeeSettings()
        return runCatching {
            json.decodeFromString(PayrollEmployeeSettings.serializer(), raw)
        }.getOrDefault(PayrollEmployeeSettings())
    }

    private fun decodePro(raw: String?): ProEntitlement {
        if (raw.isNullOrBlank()) return ProEntitlement()
        return runCatching {
            json.decodeFromString(ProEntitlement.serializer(), raw)
        }.getOrDefault(ProEntitlement())
    }

    private fun decodeRatingState(raw: String?): RatingPromptState {
        if (raw.isNullOrBlank()) return RatingPromptState()
        return runCatching {
            json.decodeFromString(RatingPromptState.serializer(), raw)
        }.getOrDefault(RatingPromptState())
    }
}
