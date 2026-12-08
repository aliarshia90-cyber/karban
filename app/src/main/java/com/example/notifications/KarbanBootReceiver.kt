package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.repository.AttendanceRepository
import com.example.domain.pro.ProEntitlementVerifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class KarbanBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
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
