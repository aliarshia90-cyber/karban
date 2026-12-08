package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.audio.KarbanAudioManager
import com.example.data.repository.AttendanceRepository
import com.example.domain.model.AlertSoundOption
import com.example.domain.pro.ProEntitlementVerifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class KarbanAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(KarbanAlarmScheduler.EXTRA_TITLE) ?: return
        val body = intent.getStringExtra(KarbanAlarmScheduler.EXTRA_BODY).orEmpty()
        val channelId = intent.getStringExtra(KarbanAlarmScheduler.EXTRA_CHANNEL_ID)
            ?: KarbanAlarmScheduler.CHANNEL_REMINDERS
        val notificationId = intent.getIntExtra(KarbanAlarmScheduler.EXTRA_NOTIFICATION_ID, 1001)
        val soundName = intent.getStringExtra(KarbanAlarmScheduler.EXTRA_SOUND)
        val volume = intent.getFloatExtra(KarbanAlarmScheduler.EXTRA_VOLUME, 0.8f)

        KarbanAlarmScheduler.showNotification(
            context = context,
            notificationId = notificationId,
            channelId = channelId,
            title = title,
            body = body,
        )

        val sound = soundName?.let { runCatching { AlertSoundOption.valueOf(it) }.getOrNull() }
            ?: AlertSoundOption.SOFT_CHIME
        if (sound != AlertSoundOption.SILENT) {
            val audio = KarbanAudioManager(context)
            audio.playAlertPreview(sound, volume)
        }

        // Reschedule subsequent occurrences
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = AttendanceRepository(context)
                val settings = repo.getSettings()
                val alarms = repo.getCustomAlarms()
                val isPro = ProEntitlementVerifier.isEntitlementValid(repo.getProEntitlement())
                KarbanAlarmScheduler.rescheduleAll(context, settings, alarms, isPro)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
