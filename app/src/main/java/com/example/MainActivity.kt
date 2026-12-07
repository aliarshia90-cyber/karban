package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.KarbanAudioManager
import com.example.data.local.KarbanDatabase
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.AttendanceRepository
import com.example.ui.KarbanApp
import com.example.ui.KarbanViewModel
import com.example.ui.theme.KarbanTheme

class MainActivity : ComponentActivity() {

    private lateinit var audioManager: KarbanAudioManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        audioManager = KarbanAudioManager(applicationContext)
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

            KarbanTheme(themeMode = settings.themeMode) {
                KarbanApp(
                    viewModel = vm,
                    audioManager = audioManager
                )
            }
        }
    }

    override fun onDestroy() {
        if (::audioManager.isInitialized) {
            audioManager.release()
        }
        super.onDestroy()
    }
}
