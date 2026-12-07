package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.KarbanDatabase
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.AttendanceRepository
import com.example.ui.KarbanApp
import com.example.ui.KarbanViewModel
import com.example.ui.theme.KarbanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = KarbanDatabase.getInstance(applicationContext)
        val settingsRepository = SettingsRepository(applicationContext)
        val repository = AttendanceRepository(
            dao = database.attendanceDao(),
            settingsRepository = settingsRepository
        )

        setContent {
            KarbanTheme {
                val vm: KarbanViewModel = viewModel(
                    factory = KarbanViewModel.Factory(repository)
                )
                KarbanApp(viewModel = vm)
            }
        }
    }
}
