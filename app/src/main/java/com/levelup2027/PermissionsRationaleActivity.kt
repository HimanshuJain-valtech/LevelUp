package com.levelup2027

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.levelup2027.ui.LevelUpTheme
import com.levelup2027.ui.ScreenColumn

/** Health Connect opens this to explain why the app asks to read data. */
class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LevelUpTheme {
                Scaffold { padding ->
                    Box(modifier = Modifier.padding(padding)) {
                        ScreenColumn {
                            Text(stringResource(R.string.health_connect), style = MaterialTheme.typography.headlineMedium)
                            Text(stringResource(R.string.health_rationale))
                            TextButton(onClick = { finish() }) { Text(stringResource(R.string.ok)) }
                        }
                    }
                }
            }
        }
    }
}
