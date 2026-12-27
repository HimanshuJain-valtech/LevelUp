package com.levelup2027.ui

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.stringResource
import com.levelup2027.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest

enum class UiMessage { PLAN_UPDATED, UNDONE, NOTHING_TO_UNDO, TEMPLATE_IN_USE, DONE, FAILED }

@Composable
fun MessageEffect(messages: Flow<UiMessage>, host: SnackbarHostState, onUndo: () -> Unit) {
    val texts = mapOf(
        UiMessage.PLAN_UPDATED to stringResource(R.string.msg_plan_updated),
        UiMessage.UNDONE to stringResource(R.string.msg_undone),
        UiMessage.NOTHING_TO_UNDO to stringResource(R.string.msg_nothing_to_undo),
        UiMessage.TEMPLATE_IN_USE to stringResource(R.string.msg_template_in_use),
        UiMessage.DONE to stringResource(R.string.msg_done),
        UiMessage.FAILED to stringResource(R.string.msg_failed),
    )
    val undo = stringResource(R.string.undo)
    LaunchedEffect(messages) {
        messages.collectLatest { message ->
            val result = host.showSnackbar(
                message = texts.getValue(message),
                actionLabel = if (message == UiMessage.PLAN_UPDATED) undo else null,
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) onUndo()
        }
    }
}
