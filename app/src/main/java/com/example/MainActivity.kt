package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.ui.KarbanAppRoot
import com.example.ui.state.KarbanViewModel

class MainActivity : FragmentActivity() {
    private val viewModel: KarbanViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        lifecycle.addObserver(
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> {
                        viewModel.refreshToday()
                        viewModel.onForegroundChanged(true)
                    }
                    Lifecycle.Event.ON_STOP -> {
                        viewModel.onForegroundChanged(false)
                    }
                    else -> Unit
                }
            },
        )

        setContent {
            KarbanAppRoot(viewModel = viewModel)
        }
    }
}
