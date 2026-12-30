package com.levelup2027.ui.more

import android.content.ComponentName
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.levelup2027.MainActivity
import com.levelup2027.R
import com.levelup2027.ui.GameOutlinedButton
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.TextEntry

/** Reset, behind a warning and a typed word. [onExport] opens the backup file picker. */
@Composable
fun ResetCard(viewModel: MoreViewModel, onExport: () -> Unit) {
    val context = LocalContext.current
    val resetting by viewModel.resetting.collectAsStateWithLifecycle()
    var asking by rememberSaveable { mutableStateOf(false) }
    var typed by rememberSaveable { mutableStateOf("") }

    // A fresh task, so that no screen keeps what it had before the reset.
    LaunchedEffect(viewModel) {
        viewModel.restart.collect {
            context.startActivity(
                Intent.makeRestartActivityTask(ComponentName(context, MainActivity::class.java)),
            )
        }
    }

    SectionCard {
        Text(stringResource(R.string.reset_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.reset_explain))
        GameOutlinedButton(
            onClick = {
                typed = ""
                asking = true
            },
            color = MaterialTheme.colorScheme.error,
        ) { Text(stringResource(R.string.reset_button)) }
    }

    if (asking || resetting) {
        val word = stringResource(R.string.reset_word)
        val close: () -> Unit = { if (!resetting) asking = false }
        AlertDialog(
            onDismissRequest = close,
            title = { Text(stringResource(R.string.reset_button)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(stringResource(R.string.reset_warning))
                    if (resetting) {
                        Text(stringResource(R.string.reset_running))
                    } else {
                        GameOutlinedButton(onClick = {
                            asking = false
                            onExport()
                        }) { Text(stringResource(R.string.reset_export_first)) }
                        TextEntry(stringResource(R.string.reset_type, word), typed) { typed = it }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !resetting && typed.trim().equals(word, ignoreCase = true),
                    onClick = viewModel::reset,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(R.string.reset_confirm)) }
            },
            dismissButton = {
                TextButton(enabled = !resetting, onClick = close) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}
