package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.KarbanDatabase
import com.example.data.preferences.SettingsRepository
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.PrayerKey
import com.example.domain.pro.ProEntitlementVerifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AttendanceAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = intent.getStringExtra(AlarmScheduler.EXTRA_REMINDER_KIND) ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = SettingsRepository(context.applicationContext).getSnapshot()
                val rem = settings.reminders
                val todayDow = JalaliDate.today().persianDayOfWeek()
                if (rem.masterEnabled && rem.activeWeekdays.contains(todayDow)) {
                    when (kind) {
                        AlarmScheduler.KIND_ARRIVAL -> if (rem.arrivalEnabled) {
                            NotificationHelper.showNotification(
                                context = context.applicationContext,
                                channelId = NotificationHelper.CHANNEL_REMINDERS,
                                notificationId = 1001,
                                title = "یادآور ثبت ورود — کاربان",
                                body = "زمان ثبت ساعت ورود کاری شما فرا رسیده است.",
                                soundOption = rem.sound,
                                volume = rem.volume
                            )
                        }
                        AlarmScheduler.KIND_DEPARTURE -> if (rem.departureEnabled) {
                            NotificationHelper.showNotification(
                                context = context.applicationContext,
                                channelId = NotificationHelper.CHANNEL_REMINDERS,
                                notificationId = 1002,
                                title = "یادآور ثبت خروج — کاربان",
                                body = "زمان ثبت ساعت خروج و پایان کار روزانه است.",
                                soundOption = rem.sound,
                                volume = rem.volume
                            )
                        }
                    }
                }
                AlarmScheduler.syncAttendanceReminders(context.applicationContext, rem)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class CustomAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_CUSTOM_ALARM_ID, -1L)
        if (alarmId <= 0L) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val appContext = context.applicationContext
                val settingsRepo = SettingsRepository(appContext)
                val entitlement = settingsRepo.proEntitlementFlow.first()
                val isPro = ProEntitlementVerifier.isEntitlementValid(entitlement)
                val dao = KarbanDatabase.getInstance(appContext).attendanceDao()
                val alarm = dao.getCustomAlarmById(alarmId)?.toDomain()

                if (isPro && alarm != null && alarm.isEnabled) {
                    val todayDow = JalaliDate.today().persianDayOfWeek()
                    if (alarm.activeWeekdays.contains(todayDow)) {
                        val timeText = PersianFormatters.formatTimeOfDay(alarm.minutesOfDay)
                        NotificationHelper.showNotification(
                            context = appContext,
                            channelId = NotificationHelper.CHANNEL_CUSTOM_ALARMS,
                            notificationId = 3000 + (alarm.id % 500_000L).toInt(),
                            title = alarm.label.ifBlank { "یادآور کاربان" },
                            body = "زنگ سفارشی ساعت $timeText فرا رسید.",
                            soundOption = alarm.sound,
                            volume = alarm.volume
                        )
                    }
                    AlarmScheduler.syncCustomAlarms(appContext, listOf(alarm), isProUnlocked = true)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val keyName = intent.getStringExtra(AlarmScheduler.EXTRA_PRAYER_KEY) ?: return
        val prayerKey = runCatching { PrayerKey.valueOf(keyName) }.getOrNull() ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = SettingsRepository(context.applicationContext).getSnapshot()
                val prayer = settings.prayer
                if (prayer.adhanMasterEnabled && prayer.isPrayerEnabled(prayerKey)) {
                    NotificationHelper.showNotification(
                        context = context.applicationContext,
                        channelId = NotificationHelper.CHANNEL_PRAYERS,
                        notificationId = prayerKey.notificationId,
                        title = "${prayerKey.titleFa} — ${prayer.cityName}",
                        body = "وقت ${prayerKey.titleFa} به افق ${prayer.cityName} فرا رسید.",
                        soundOption = prayer.sound,
                        volume = prayer.volume
                    )
                }
                AlarmScheduler.syncPrayerAlarms(context.applicationContext, prayer)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val appContext = context.applicationContext
                val settingsRepo = SettingsRepository(appContext)
                val settings = settingsRepo.getSnapshot()
                val isPro = ProEntitlementVerifier.isEntitlementValid(settingsRepo.proEntitlementFlow.first())
                AlarmScheduler.syncAttendanceReminders(appContext, settings.reminders)
                AlarmScheduler.syncPrayerAlarms(appContext, settings.prayer)
                val customAlarms = KarbanDatabase.getInstance(appContext)
                    .attendanceDao()
                    .getEnabledCustomAlarmsSnapshot()
                    .map { it.toDomain() }
                AlarmScheduler.syncCustomAlarms(appContext, customAlarms, isProUnlocked = isPro)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
