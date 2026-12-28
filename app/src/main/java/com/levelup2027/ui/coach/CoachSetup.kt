package com.levelup2027.ui.coach

import android.view.View
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.levelup2027.R
import com.levelup2027.ai.CoachProviderId
import com.levelup2027.ai.KeyInfo
import com.levelup2027.data.AppContainer
import com.levelup2027.ui.ChipRow
import com.levelup2027.ui.ConfirmDialog
import com.levelup2027.ui.DropdownPicker
import com.levelup2027.ui.GameButton
import com.levelup2027.ui.GameOutlinedButton
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.TextEntry

/** No screenshots, recents preview or autofill while this is shown. */
@Composable
private fun SecureWindow() {
    val activity = LocalActivity.current
    val view = LocalView.current
    DisposableEffect(activity, view) {
        val autofill = view.importantForAutofill
        view.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            view.importantForAutofill = autofill
        }
    }
}

/** Provider, key and model. */
@Composable
fun CoachSetup(container: AppContainer) {
    SecureWindow()
    val viewModel = viewModel { CoachViewModel(container) }
    val loaded by viewModel.data.collectAsStateWithLifecycle()
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.onResume()
        onPauseOrDispose { }
    }
    val data = loaded ?: return
    val provider = data.provider
    val info = ui.keys[provider]

    ChipRow(CoachProviderId.entries.map { it to stringResource(it.labelRes()) }, provider) {
        viewModel.chooseProvider(it)
    }

    SectionCard {
        Text(stringResource(R.string.coach_key), style = MaterialTheme.typography.titleMedium)
        when (info) {
            is KeyInfo.Saved -> Text(stringResource(R.string.coach_key_saved, info.lastFour))
            KeyInfo.Lost -> Text(stringResource(R.string.coach_key_lost), color = MaterialTheme.colorScheme.error)
            KeyInfo.Missing -> Text(stringResource(R.string.coach_key_missing))
            null -> Unit
        }
        // Deliberately not saveable: the typed key is never written to saved state.
        var typed by remember(provider) { mutableStateOf("") }
        OutlinedTextField(
            value = typed,
            onValueChange = { typed = it.take(500) },
            label = { Text(stringResource(R.string.coach_key_new)) },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (ui.keySaveFailed) {
            Text(stringResource(R.string.coach_key_save_failed), color = MaterialTheme.colorScheme.error)
        }
        GameButton(
            enabled = typed.isNotBlank(),
            onClick = {
                viewModel.saveKey(provider, typed)
                typed = ""
            },
        ) { Text(stringResource(R.string.save)) }
        if (info != null && info != KeyInfo.Missing) {
            var deleting by remember { mutableStateOf(false) }
            TextButton(onClick = { deleting = true }) { Text(stringResource(R.string.coach_key_delete)) }
            if (deleting) {
                ConfirmDialog(
                    stringResource(R.string.coach_key_delete),
                    stringResource(R.string.coach_key_delete_message),
                    onDismiss = { deleting = false },
                ) {
                    deleting = false
                    viewModel.deleteKey(provider)
                }
            }
        }
    }

    SectionCard {
        var model by remember(provider, data.model) { mutableStateOf(data.model) }
        TextEntry(stringResource(R.string.coach_model), model) { model = it }
        GameOutlinedButton(
            enabled = model.trim() != data.model,
            onClick = { viewModel.saveModel(provider, model) },
        ) { Text(stringResource(R.string.save)) }
        if (provider == CoachProviderId.OPENAI) {
            GameOutlinedButton(enabled = !ui.busy, onClick = viewModel::loadModels) {
                Text(stringResource(R.string.coach_load_models))
            }
            if (ui.models.isNotEmpty()) {
                DropdownPicker(stringResource(R.string.coach_choose_model), ui.models.map { it to it }) {
                    viewModel.saveModel(provider, it)
                }
            }
        }
    }

    GameButton(enabled = !ui.busy, onClick = viewModel::test) { Text(stringResource(R.string.coach_test)) }
    if (ui.busy) {
        Text(stringResource(R.string.coach_waiting))
        TextButton(onClick = viewModel::cancel) { Text(stringResource(R.string.cancel)) }
    }
    if (ui.connected) Text(stringResource(R.string.coach_connected))
    CoachStatus(ui)
    Text(stringResource(R.string.coach_billing), style = MaterialTheme.typography.bodySmall)
}
