package com.levelup2027

import android.app.UiModeManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.levelup2027.domain.AppSettings
import com.levelup2027.ui.LevelUpApp
import com.levelup2027.ui.LevelUpTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            ApplyThemeMode()
            LevelUpTheme {
                LevelUpApp()
            }
        }
    }

    /** The system then updates the configuration, which the theme and system bars follow. */
    @Composable
    private fun ApplyThemeMode() {
        val flow = (application as LevelUpApplication).container.settings.flow
        val settings by flow.collectAsStateWithLifecycle<AppSettings?>(initialValue = null)
        val mode = settings?.themeMode
        LaunchedEffect(mode) {
            if (mode == null) return@LaunchedEffect
            val night = when (mode) {
                "LIGHT" -> UiModeManager.MODE_NIGHT_NO
                "DARK" -> UiModeManager.MODE_NIGHT_YES
                else -> UiModeManager.MODE_NIGHT_AUTO
            }
            getSystemService(UiModeManager::class.java).setApplicationNightMode(night)
        }
    }

    override fun onStart() {
        super.onStart()
        (application as LevelUpApplication).container.health.syncInBackground()
    }
}
