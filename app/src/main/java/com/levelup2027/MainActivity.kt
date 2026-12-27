package com.levelup2027

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.levelup2027.ui.LevelUpApp
import com.levelup2027.ui.LevelUpTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            LevelUpTheme {
                LevelUpApp()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        (application as LevelUpApplication).container.health.syncInBackground()
    }
}
