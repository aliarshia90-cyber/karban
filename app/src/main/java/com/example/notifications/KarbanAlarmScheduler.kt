package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AlertSoundOption
import com.example.domain.model.CustomAlarm
import com.example.domain.model.PrayerKey
import com.example.domain.model.WorkSettings
import com.example.domain.prayer.PrayerTimesCalculator
import com.example.update.RemoteUpdateInfo
import java.util.Calendar

object KarbanAlarmScheduler {
    const val CHANNEL_REMINDERS = "karban_reminders"
    const val CHANNEL_ADHAN = "karban_adhan"
    const val CHANNEL_CUSTOM = "karban_custom_alarms"
    const val CHANNEL_UPDATES = "karban_updates"
    const val NOTIF_ID_APP_UPDATE = 9101

    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_CHANNEL_ID = "extra_channel_id"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_SOUND = "extra_sound"
    const val EXTRA_VOLUME = "extra_volume"

    private const val ACTION_ALARM_FIRED = "com.example.action.KARBAN_ALARM_FIRED"

    private const val REQ_ARRIVAL = 1001
    private const val REQ_DEPARTURE = 1002
    private const val REQ_PRAYER_BASE = 2000
    private const val REQ_CUSTOM_BASE = 3000

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channels = listOf(
            NotificationChannel(
                CHANNEL_REMINDERS,
                "یادآور ورود و خروج",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "یادآورهای زمان ثبت ورود و خروج روزانه کاربان"
            },
            NotificationChannel(
                CHANNEL_ADHAN,
                "اوقات شرعی و اذان",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "اعلان‌های اوقات شرعی به افق شهر انتخاب‌شده"
            },
            NotificationChannel(
                CHANNEL_CUSTOM,
                "زنگ‌های سفارشی",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "یادآورهای متعدد اختصاصی نسخه حرفه‌ای"
            },
            NotificationChannel(
                CHANNEL_UPDATES,
                "به‌روزرسانی‌های برنامه",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "اطلاع‌رسانی انتشار نسخه جدید کاربان در بازار"
            },
        )
        manager.createNotificationChannels(channels)
    }

    fun notifyAppUpdateAvailable(context: Context, info: RemoteUpdateInfo): Boolean {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return false
        val versionFa = PersianFormatters.toPersianDigits(info.latestVersionName)
        val body = buildString {
            append("نسخه $versionFa کاربان در دسترس است.")
            if (info.changelogFa.isNotBlank()) {
                append(" ")
                append(info.changelogFa)
            }
        }
        showNotification(
            context = context,
            notificationId = NOTIF_ID_APP_UPDATE,
            channelId = CHANNEL_UPDATES,
            title = "به‌روزرسانی جدید کاربان رسید",
            body = body,
        )
        return true
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun showNotification(
        context: Context,
        notificationId: Int,
        channelId: String,
        title: String,
        body: String,
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(notificationId, notification)
    }

    fun rescheduleAll(
        context: Context,
        settings: WorkSettings,
        customAlarms: List<CustomAlarm>,
        isProUnlocked: Boolean,
    ) {
        ensureChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        // Cancel existing slots before re-scheduling
        cancelAlarm(context, alarmManager, REQ_ARRIVAL)
        cancelAlarm(context, alarmManager, REQ_DEPARTURE)
        PrayerKey.entries.forEachIndexed { idx, _ ->
            cancelAlarm(context, alarmManager, REQ_PRAYER_BASE + idx)
        }
        for (i in 0 until 50) {
            cancelAlarm(context, alarmManager, REQ_CUSTOM_BASE + i)
        }

        val now = System.currentTimeMillis()
        val today = JalaliDate.today()

        // 1. Attendance Reminders
        val rem = settings.reminders
        if (rem.masterEnabled && rem.activeWeekdays.isNotEmpty()) {
            if (rem.arrivalEnabled) {
                nextTriggerMillisForWeekdays(rem.arrivalMinutes, rem.activeWeekdays, today, now)?.let { triggerAt ->
                    scheduleAlarm(
                        context = context,
                        alarmManager = alarmManager,
                        requestCode = REQ_ARRIVAL,
                        triggerAtMillis = triggerAt,
                        channelId = CHANNEL_REMINDERS,
                        title = "یادآور ثبت ورود — کاربان",
                        body = "زمان ثبت ساعت ورود کاری شما فرا رسیده است.",
                        sound = rem.sound,
                        volume = rem.volume,
                    )
                }
            }
            if (rem.departureEnabled) {
                nextTriggerMillisForWeekdays(rem.departureMinutes, rem.activeWeekdays, today, now)?.let { triggerAt ->
                    scheduleAlarm(
                        context = context,
                        alarmManager = alarmManager,
                        requestCode = REQ_DEPARTURE,
                        triggerAtMillis = triggerAt,
                        channelId = CHANNEL_REMINDERS,
                        title = "یادآور ثبت خروج — کاربان",
                        body = "زمان ثبت ساعت خروج و پایان کار روزانه است.",
                        sound = rem.sound,
                        volume = rem.volume,
                    )
                }
            }
        }

        // 2. Pro Custom Alarms
        if (isProUnlocked) {
            customAlarms.take(50).forEachIndexed { idx, alarm ->
                if (alarm.isEnabled && alarm.activeWeekdays.isNotEmpty()) {
                    nextTriggerMillisForWeekdays(alarm.minutesOfDay, alarm.activeWeekdays, today, now)?.let { triggerAt ->
                        val timeText = PersianFormatters.formatTimeOfDay(alarm.minutesOfDay)
                        scheduleAlarm(
                            context = context,
                            alarmManager = alarmManager,
                            requestCode = REQ_CUSTOM_BASE + idx,
                            triggerAtMillis = triggerAt,
                            channelId = CHANNEL_CUSTOM,
                            title = alarm.label.trim().ifEmpty { "یادآور کاربان" },
                            body = "زنگ سفارشی ساعت $timeText فرا رسید.",
                            sound = alarm.sound,
                            volume = alarm.volume,
                        )
                    }
                }
            }
        }

        // 3. Prayer Times
        val prayer = settings.prayer
        if (prayer.adhanMasterEnabled) {
            PrayerKey.entries.forEachIndexed { idx, pk ->
                if (prayer.isPrayerKeyEnabled(pk)) {
                    val triggerAt = nextPrayerTriggerMillis(pk, settings, today, now)
                    if (triggerAt != null) {
                        scheduleAlarm(
                            context = context,
                            alarmManager = alarmManager,
                            requestCode = REQ_PRAYER_BASE + idx,
                            triggerAtMillis = triggerAt,
                            channelId = CHANNEL_ADHAN,
                            title = "${pk.labelFa} — ${prayer.cityName}",
                            body = "وقت ${pk.labelFa} به افق ${prayer.cityName} فرا رسید.",
                            sound = prayer.sound,
                            volume = prayer.volume,
                        )
                    }
                }
            }
        }
    }

    private fun nextTriggerMillisForWeekdays(
        minutesOfDay: Int,
        activeWeekdays: List<Int>,
        today: JalaliDate,
        nowMillis: Long,
    ): Long? {
        val h = (minutesOfDay / 60).coerceIn(0, 23)
        val m = (minutesOfDay % 60).coerceIn(0, 59)
        for (offset in 0..7) {
            val candidateDate = today.plusDays(offset)
            if (candidateDate.persianDayOfWeek() !in activeWeekdays) continue
            val (gy, gm, gd) = candidateDate.toGregorianTriple()
            val cal = Calendar.getInstance().apply {
                set(gy, gm - 1, gd, h, m, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (cal.timeInMillis > nowMillis + 1_000L) {
                return cal.timeInMillis
            }
        }
        return null
    }

    private fun nextPrayerTriggerMillis(
        key: PrayerKey,
        settings: WorkSettings,
        today: JalaliDate,
        nowMillis: Long,
    ): Long? {
        val prayer = settings.prayer
        for (offset in 0..1) {
            val date = today.plusDays(offset)
            val times = PrayerTimesCalculator.calculateForDate(
                date = date,
                cityId = prayer.cityId,
                cityName = prayer.cityName,
                latitude = prayer.latitude,
                longitude = prayer.longitude,
                method = prayer.method,
            )
            val minutes = times.getMinutes(key)
            val h = (minutes / 60).coerceIn(0, 23)
            val m = (minutes % 60).coerceIn(0, 59)
            val (gy, gm, gd) = date.toGregorianTriple()
            val cal = Calendar.getInstance().apply {
                set(gy, gm - 1, gd, h, m, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (cal.timeInMillis > nowMillis + 1_000L) {
                return cal.timeInMillis
            }
        }
        return null
    }

    private fun scheduleAlarm(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        triggerAtMillis: Long,
        channelId: String,
        title: String,
        body: String,
        sound: AlertSoundOption,
        volume: Float,
    ) {
        val intent = Intent(context, KarbanAlarmReceiver::class.java).apply {
            action = ACTION_ALARM_FIRED
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_CHANNEL_ID, channelId)
            putExtra(EXTRA_NOTIFICATION_ID, requestCode)
            putExtra(EXTRA_SOUND, sound.name)
            putExtra(EXTRA_VOLUME, volume)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
    }

    private fun cancelAlarm(context: Context, alarmManager: AlarmManager, requestCode: Int) {
        val intent = Intent(context, KarbanAlarmReceiver::class.java).apply {
            action = ACTION_ALARM_FIRED
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }
}
