package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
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
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import com.example.domain.jalali.JalaliDate
import com.example.domain.model.AlertSoundOption
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.BazaarRatingPolicy
import com.example.domain.model.CardCollapseIds
import com.example.domain.model.CustomAlarm
import com.example.domain.model.CustomHoliday
import com.example.domain.model.DailyPrayerTimes
import com.example.domain.model.ProEntitlement
import com.example.domain.model.RatingPromptState
import com.example.domain.model.RecordType
import com.example.domain.model.WorkSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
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

@Database(
    entities = [
        AttendanceRecordEntity::class,
        CustomHolidayEntity::class,
        CustomAlarmEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class KarbanDatabase : RoomDatabase() {
    abstract fun attendanceDao(): AttendanceDao
    abstract fun holidayDao(): CustomHolidayDao
    abstract fun alarmDao(): CustomAlarmDao

    companion object {
        @Volatile
        private var INSTANCE: KarbanDatabase? = null

        fun getInstance(context: Context): KarbanDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KarbanDatabase::class.java,
                    "karban_attendance.db",
                ).build().also { INSTANCE = it }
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
        val RATING_STATE_JSON = stringPreferencesKey("karban_rating_prompt_state_v1")
        val DEBUG_PRO_OVERRIDE = booleanPreferencesKey("debug_pro_override_v1")
    }

    val settingsFlow: Flow<WorkSettings> = appContext.karbanDataStore.data.map { prefs ->
        decodeSettings(prefs[Keys.SETTINGS_JSON])
    }

    val proEntitlementFlow: Flow<ProEntitlement> = appContext.karbanDataStore.data.map { prefs ->
        decodePro(prefs[Keys.PRO_JSON])
    }

    val proPreviewConsumedFlow: Flow<Boolean> = appContext.karbanDataStore.data.map { prefs ->
        prefs[Keys.PRO_PREVIEW_CONSUMED] ?: false
    }

    val collapsedCardsFlow: Flow<Set<String>> = appContext.karbanDataStore.data.map { prefs ->
        val migrated = prefs[Keys.COLLAPSED_DEFAULT_MIGRATED_V2] ?: false
        if (!migrated) {
            CardCollapseIds.ALL_DEFAULT_COLLAPSED
        } else {
            prefs[Keys.COLLAPSED_CARDS] ?: CardCollapseIds.ALL_DEFAULT_COLLAPSED
        }
    }

    val ratingStateFlow: Flow<RatingPromptState> = appContext.karbanDataStore.data.map { prefs ->
        decodeRatingState(prefs[Keys.RATING_STATE_JSON])
    }

    val debugProOverrideFlow: Flow<Boolean> = appContext.karbanDataStore.data.map { prefs ->
        if (BuildConfig.DEBUG) prefs[Keys.DEBUG_PRO_OVERRIDE] ?: false else false
    }

    suspend fun consumeFirstLaunchProPreviewIfEligible(): Boolean {
        var grantedThisSession = false
        appContext.karbanDataStore.edit { prefs ->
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
        appContext.karbanDataStore.edit { prefs ->
            val migrated = prefs[Keys.COLLAPSED_DEFAULT_MIGRATED_V2] ?: false
            if (!migrated) {
                prefs[Keys.COLLAPSED_CARDS] = CardCollapseIds.ALL_DEFAULT_COLLAPSED
                prefs[Keys.COLLAPSED_DEFAULT_MIGRATED_V2] = true
                result = CardCollapseIds.ALL_DEFAULT_COLLAPSED
            } else {
                val existing = prefs[Keys.COLLAPSED_CARDS]
                if (existing == null) {
                    prefs[Keys.COLLAPSED_CARDS] = CardCollapseIds.ALL_DEFAULT_COLLAPSED
                    result = CardCollapseIds.ALL_DEFAULT_COLLAPSED
                } else {
                    result = existing
                }
            }
        }
        return result
    }

    suspend fun toggleCardCollapsed(cardId: String): Set<String> {
        var updated: Set<String> = CardCollapseIds.ALL_DEFAULT_COLLAPSED
        appContext.karbanDataStore.edit { prefs ->
            val migrated = prefs[Keys.COLLAPSED_DEFAULT_MIGRATED_V2] ?: false
            val current = if (!migrated) {
                CardCollapseIds.ALL_DEFAULT_COLLAPSED
            } else {
                prefs[Keys.COLLAPSED_CARDS] ?: CardCollapseIds.ALL_DEFAULT_COLLAPSED
            }
            updated = if (cardId in current) current - cardId else current + cardId
            prefs[Keys.COLLAPSED_CARDS] = updated
            prefs[Keys.COLLAPSED_DEFAULT_MIGRATED_V2] = true
        }
        return updated
    }

    suspend fun setCardCollapsed(cardId: String, collapsed: Boolean): Set<String> {
        var updated: Set<String> = CardCollapseIds.ALL_DEFAULT_COLLAPSED
        appContext.karbanDataStore.edit { prefs ->
            val migrated = prefs[Keys.COLLAPSED_DEFAULT_MIGRATED_V2] ?: false
            val current = if (!migrated) {
                CardCollapseIds.ALL_DEFAULT_COLLAPSED
            } else {
                prefs[Keys.COLLAPSED_CARDS] ?: CardCollapseIds.ALL_DEFAULT_COLLAPSED
            }
            updated = if (collapsed) current + cardId else current - cardId
            prefs[Keys.COLLAPSED_CARDS] = updated
            prefs[Keys.COLLAPSED_DEFAULT_MIGRATED_V2] = true
        }
        return updated
    }

    suspend fun getRatingState(): RatingPromptState = ratingStateFlow.first()

    suspend fun saveRatingState(state: RatingPromptState): RatingPromptState {
        appContext.karbanDataStore.edit { prefs ->
            prefs[Keys.RATING_STATE_JSON] = json.encodeToString(RatingPromptState.serializer(), state)
        }
        return state
    }

    suspend fun recordAppLaunch(nowMillis: Long = System.currentTimeMillis()): RatingPromptState {
        var updated = RatingPromptState()
        appContext.karbanDataStore.edit { prefs ->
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
        appContext.karbanDataStore.edit { prefs ->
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
        appContext.karbanDataStore.edit { prefs ->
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
        appContext.karbanDataStore.edit { prefs ->
            prefs[Keys.DEBUG_PRO_OVERRIDE] = enabled
        }
    }

    internal suspend fun seedLegacyPreV2CollapsedCardsForTest(cards: Set<String>) {
        appContext.karbanDataStore.edit { prefs ->
            prefs[Keys.COLLAPSED_CARDS] = cards
            prefs.remove(Keys.COLLAPSED_DEFAULT_MIGRATED_V2)
        }
    }

    internal suspend fun clearAllForTest() {
        appContext.karbanDataStore.edit { it.clear() }
    }

    suspend fun getSettings(): WorkSettings = settingsFlow.first()

    suspend fun saveSettings(settings: WorkSettings): WorkSettings {
        appContext.karbanDataStore.edit { prefs ->
            prefs[Keys.SETTINGS_JSON] = json.encodeToString(WorkSettings.serializer(), settings)
        }
        return settings
    }

    suspend fun updateSettings(transform: (WorkSettings) -> WorkSettings): WorkSettings {
        var result = WorkSettings()
        appContext.karbanDataStore.edit { prefs ->
            val current = decodeSettings(prefs[Keys.SETTINGS_JSON])
            result = transform(current)
            prefs[Keys.SETTINGS_JSON] = json.encodeToString(WorkSettings.serializer(), result)
        }
        return result
    }

    suspend fun getProEntitlement(): ProEntitlement = proEntitlementFlow.first()

    suspend fun saveProEntitlement(entitlement: ProEntitlement): ProEntitlement {
        appContext.karbanDataStore.edit { prefs ->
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
        val prefs = appContext.karbanDataStore.data.first()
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
        appContext.karbanDataStore.edit { prefs ->
            prefs[Keys.PRAYER_CACHE_JSON] = json.encodeToString(trimmed)
        }
    }

    private fun decodeSettings(raw: String?): WorkSettings {
        if (raw.isNullOrBlank()) return WorkSettings()
        return runCatching {
            json.decodeFromString(WorkSettings.serializer(), raw)
        }.getOrDefault(WorkSettings())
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
