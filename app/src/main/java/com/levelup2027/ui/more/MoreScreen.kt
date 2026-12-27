package com.levelup2027.ui.more

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.levelup2027.BuildConfig
import com.levelup2027.R
import com.levelup2027.data.AppContainer
import com.levelup2027.ui.MessageEffect
import com.levelup2027.ui.ScreenColumn

private enum class MorePage(val title: Int) {
    HOME(R.string.tab_more),
    TIMETABLE(R.string.timetable),
    HABITS(R.string.habits),
    RULES(R.string.rules),
    BACKUP(R.string.backup),
}

@Composable
fun MoreScreen(container: AppContainer, snackbar: SnackbarHostState) {
    val viewModel = viewModel { MoreViewModel(container) }
    val loaded by viewModel.state.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf(MorePage.HOME) }

    MessageEffect(viewModel.messages, snackbar, viewModel::undo)
    BackHandler(enabled = page != MorePage.HOME) { page = MorePage.HOME }

    val state = loaded ?: return

    ScreenColumn {
        if (page != MorePage.HOME) {
            TextButton(onClick = { page = MorePage.HOME }) { Text(stringResource(R.string.back)) }
        }
        Text(
            stringResource(page.title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        when (page) {
            MorePage.HOME -> {
                MorePage.entries.filter { it != MorePage.HOME }.forEach { target ->
                    OutlinedButton(onClick = { page = target }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(target.title))
                    }
                }
                OutlinedButton(onClick = viewModel::undo, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.undo_last))
                }
                Text(stringResource(R.string.version_label, BuildConfig.VERSION_NAME))
            }
            MorePage.TIMETABLE -> TimetablePage(state, viewModel)
            MorePage.HABITS -> HabitsPage(state, viewModel)
            MorePage.RULES -> RulesPage(state, viewModel)
            MorePage.BACKUP -> BackupPage(state, viewModel)
        }
    }
}
