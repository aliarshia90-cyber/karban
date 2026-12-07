package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.KarbanAudioManager
import com.example.billing.PoolakeyBillingManager
import com.example.data.local.KarbanDatabase
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.AttendanceRepository
import com.example.ui.KarbanApp
import com.example.ui.KarbanViewModel
import com.example.ui.theme.KarbanTheme

class MainActivity : FragmentActivity() {

    private lateinit var audioManager: KarbanAudioManager
    private lateinit var billingManager: PoolakeyBillingManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        audioManager = KarbanAudioManager(applicationContext)
        billingManager = PoolakeyBillingManager(applicationContext)
        val database = KarbanDatabase.getInstance(applicationContext)
        val settingsRepository = SettingsRepository(applicationContext)
        val repository = AttendanceRepository(
            dao = database.attendanceDao(),
            settingsRepository = settingsRepository
        )

        setContent {
            val vm: KarbanViewModel = viewModel(
                factory = KarbanViewModel.Factory(repository)
            )
            val settings by vm.settings.collectAsStateWithLifecycle()
            val isProUnlocked by vm.isProUnlocked.collectAsStateWithLifecycle()

            KarbanTheme(
                themeMode = settings.themeMode,
                appThemeOption = settings.appThemeOption,
                cornerStyle = settings.cornerStyle,
                compactCards = settings.compactCards,
                isProUnlocked = isProUnlocked
            ) {
                KarbanApp(
                    viewModel = vm,
                    audioManager = audioManager,
                    billingManager = billingManager,
                    activity = this@MainActivity
                )
            }
        }
    }

    override fun onDestroy() {
        if (::audioManager.isInitialized) {
            audioManager.release()
        }
        if (::billingManager.isInitialized) {
            billingManager.disconnect()
        }
        super.onDestroy()
    }
}
