package com.orokichi.backtrack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.orokichi.backtrack.data.BacktrackRepository
import com.orokichi.backtrack.ui.BacktrackApp
import com.orokichi.backtrack.ui.theme.BacktrackTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BacktrackTheme {
                BacktrackApp()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        BacktrackRepository.get(this).startLocationUpdates()
    }

    override fun onStop() {
        super.onStop()
        BacktrackRepository.get(this).stopLocationUpdatesIfIdle()
    }
}
