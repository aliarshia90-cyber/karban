package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.jalali.JalaliDateFormat
import com.example.domain.model.OvertimeRule
import com.example.domain.model.WorkSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.karbanDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "karban_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val DAILY_REQUIRED_MINUTES = intPreferencesKey("daily_required_minutes")
        val WORKING_DAYS = stringPreferencesKey("working_days")
        val WEEKEND_DAYS = stringPreferencesKey("weekend_days")
        val USE_CUSTOM_SCHEDULE = booleanPreferencesKey("use_custom_schedule")
        val CUSTOM_SCHEDULE = stringPreferencesKey("custom_schedule")
        val OVERTIME_RULE = stringPreferencesKey("overtime_rule")
        val OVERTIME_THRESHOLD_MINUTES = intPreferencesKey("overtime_threshold_minutes")
        val COUNT_HOLIDAY_AS_OVERTIME = booleanPreferencesKey("count_holiday_as_overtime")
        val ANNUAL_LEAVE_QUOTA_DAYS = intPreferencesKey("annual_leave_quota_days")
        val JALALI_DATE_FORMAT = stringPreferencesKey("jalali_date_format")
        val DEMO_MODE_ENABLED = booleanPreferencesKey("demo_mode_enabled")
    }

    val settingsFlow: Flow<WorkSettings> = context.karbanDataStore.data.map { prefs ->
        fromPreferences(prefs)
    }

    suspend fun getSnapshot(): WorkSettings = settingsFlow.first()

    suspend fun updateSettings(transform: (WorkSettings) -> WorkSettings) {
        context.karbanDataStore.edit { prefs ->
            val current = fromPreferences(prefs)
            val updated = transform(current)
            writeToPreferences(prefs, updated)
        }
    }

    suspend fun replaceSettings(settings: WorkSettings) {
        context.karbanDataStore.edit { prefs ->
            writeToPreferences(prefs, settings)
        }
    }

    private fun fromPreferences(prefs: Preferences): WorkSettings {
        val defaults = WorkSettings()
        val workingDays = prefs[Keys.WORKING_DAYS]
            ?.split(",")
            ?.mapNotNull { it.toIntOrNull() }
            ?.filter { it in 0..6 }
            ?.toSet()
            ?: defaults.workingDays

        val weekendDays = prefs[Keys.WEEKEND_DAYS]
            ?.split(",")
            ?.mapNotNull { it.toIntOrNull() }
            ?.filter { it in 0..6 }
            ?.toSet()
            ?: defaults.weekendDays

        val customSchedule = prefs[Keys.CUSTOM_SCHEDULE]
            ?.split(";")
            ?.mapNotNull { entry ->
                val parts = entry.split(":")
                if (parts.size == 2) {
                    val day = parts[0].toIntOrNull()
                    val mins = parts[1].toIntOrNull()
                    if (day != null && mins != null && day in 0..6) day to mins else null
                } else null
            }
            ?.toMap()
            ?.takeIf { it.isNotEmpty() }
            ?: defaults.customScheduleMinutes

        val overtimeRule = prefs[Keys.OVERTIME_RULE]
            ?.let { runCatching { OvertimeRule.valueOf(it) }.getOrNull() }
            ?: defaults.overtimeRule

        val dateFormat = prefs[Keys.JALALI_DATE_FORMAT]
            ?.let { runCatching { JalaliDateFormat.valueOf(it) }.getOrNull() }
            ?: defaults.dateFormat

        return WorkSettings(
            dailyRequiredMinutes = prefs[Keys.DAILY_REQUIRED_MINUTES] ?: defaults.dailyRequiredMinutes,
            workingDays = workingDays,
            weekendDays = weekendDays,
            useCustomSchedule = prefs[Keys.USE_CUSTOM_SCHEDULE] ?: defaults.useCustomSchedule,
            customScheduleMinutes = customSchedule,
            overtimeRule = overtimeRule,
            overtimeThresholdMinutes = prefs[Keys.OVERTIME_THRESHOLD_MINUTES] ?: defaults.overtimeThresholdMinutes,
            countHolidayWorkAsOvertime = prefs[Keys.COUNT_HOLIDAY_AS_OVERTIME] ?: defaults.countHolidayWorkAsOvertime,
            annualLeaveQuotaDays = prefs[Keys.ANNUAL_LEAVE_QUOTA_DAYS] ?: defaults.annualLeaveQuotaDays,
            dateFormat = dateFormat,
            isDemoModeEnabled = prefs[Keys.DEMO_MODE_ENABLED] ?: defaults.isDemoModeEnabled
        )
    }

    private fun writeToPreferences(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        settings: WorkSettings
    ) {
        prefs[Keys.DAILY_REQUIRED_MINUTES] = settings.dailyRequiredMinutes.coerceIn(60, 960)
        prefs[Keys.WORKING_DAYS] = settings.workingDays.sorted().joinToString(",")
        prefs[Keys.WEEKEND_DAYS] = settings.weekendDays.sorted().joinToString(",")
        prefs[Keys.USE_CUSTOM_SCHEDULE] = settings.useCustomSchedule
        prefs[Keys.CUSTOM_SCHEDULE] = settings.customScheduleMinutes.entries
            .sortedBy { it.key }
            .joinToString(";") { "${it.key}:${it.value}" }
        prefs[Keys.OVERTIME_RULE] = settings.overtimeRule.name
        prefs[Keys.OVERTIME_THRESHOLD_MINUTES] = settings.overtimeThresholdMinutes.coerceIn(0, 240)
        prefs[Keys.COUNT_HOLIDAY_AS_OVERTIME] = settings.countHolidayWorkAsOvertime
        prefs[Keys.ANNUAL_LEAVE_QUOTA_DAYS] = settings.annualLeaveQuotaDays.coerceIn(0, 120)
        prefs[Keys.JALALI_DATE_FORMAT] = settings.dateFormat.name
        prefs[Keys.DEMO_MODE_ENABLED] = settings.isDemoModeEnabled
    }
}
