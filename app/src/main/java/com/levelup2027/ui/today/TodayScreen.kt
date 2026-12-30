package com.levelup2027.ui.today

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.levelup2027.R
import com.levelup2027.data.AppContainer
import com.levelup2027.domain.BlockTap
import com.levelup2027.domain.LateNightAdvisor
import com.levelup2027.domain.PlannedBlock
import com.levelup2027.domain.XpEngine
import com.levelup2027.ui.BlockEditorSheet
import com.levelup2027.ui.ButtonRow
import com.levelup2027.ui.DropdownPicker
import com.levelup2027.ui.FocusCard
import com.levelup2027.ui.GameOutlinedButton
import com.levelup2027.ui.MessageEffect
import com.levelup2027.ui.NewBlock
import com.levelup2027.ui.PageTitle
import com.levelup2027.ui.ScreenColumn
import com.levelup2027.ui.TimeDialog
import com.levelup2027.ui.formatDate
import com.levelup2027.ui.formatTime
import com.levelup2027.ui.life.ChoresCard
import com.levelup2027.ui.life.LifeViewModel
import com.levelup2027.ui.life.ReviewCard
import java.time.LocalTime

@Composable
fun TodayScreen(container: AppContainer, snackbar: SnackbarHostState) {
    val viewModel = viewModel { TodayViewModel(container) }
    val loaded by viewModel.state.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<PlannedBlock?>(null) }
    var adding by remember { mutableStateOf(false) }
    var pickingFinish by remember { mutableStateOf(false) }
    var finish by remember { mutableStateOf<Int?>(null) }
    var sheetHabit by rememberSaveable { mutableStateOf<String?>(null) }

    LifecycleResumeEffect(Unit) {
        viewModel.onResume()
        onPauseOrDispose { }
    }
    MessageEffect(viewModel.messages, snackbar, viewModel::undo)

    val lifeViewModel = viewModel { LifeViewModel(container) }
    val life by lifeViewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        lifeViewModel.onResume()
        lifeViewModel.evaluateBadges()
        onPauseOrDispose { }
    }
    MessageEffect(lifeViewModel.messages, snackbar, lifeViewModel::undo)

    val state = loaded ?: return

    ScreenColumn {
        DayHeader(state, viewModel)
        life?.takeIf { state.date == state.today }?.let { FocusCard(it, lifeViewModel) }
        StatPills(state)
        TodayHero(state)

        val done = state.rows.count { it.log != null }
        Text(
            stringResource(
                if (state.date == state.today) R.string.quests_today else R.string.quests_day,
                done,
                state.rows.size,
            ),
            style = MaterialTheme.typography.titleLarge,
        )
        if (state.isFuture) Text(stringResource(R.string.future_no_log))
        HabitGrid(state, viewModel::tapLevel, viewModel::setSleep, sheetHabit) { sheetHabit = it }

        state.suggestion?.let { suggestion ->
            SuggestionCard(
                suggestion,
                onAdd = { viewModel.addSuggested(it.habit) },
                onNotNow = viewModel::dismiss,
            )
        }
        val cards = life?.takeIf { state.date == state.today }
        cards?.let {
            ReviewCard(it, lifeViewModel)
            ChoresCard(it, lifeViewModel)
        }

        if (!state.isFuture) {
            ActivityCard(container, state) { row -> viewModel.tapLevel(row, XpEngine.defaultLevel(row.levels)) }
        }

        val planned = state.blockStates.size
        Text(
            if (planned == 0) {
                stringResource(R.string.plan)
            } else {
                stringResource(R.string.plan_progress, state.blockStates.count { it.done }, planned)
            },
            style = MaterialTheme.typography.titleLarge,
        )
        if (state.isPast) Text(stringResource(R.string.past_read_only))
        state.warnings.forEach { WarningText(it) }
        TrainingCard(state)
        state.blockStates.forEach { item ->
            key(item.key) {
                val tick = TickControl(state.date, item.done, enabled = !state.isFuture) {
                    when (val tap = item.tap) {
                        is BlockTap.OpenHabit -> sheetHabit = tap.habitId
                        is BlockTap.LogHabit -> state.rows.firstOrNull { it.habit.id == tap.habitId }
                            ?.let { viewModel.tapLevel(it, XpEngine.defaultLevel(it.levels)) }
                        is BlockTap.Tick, BlockTap.Untick -> viewModel.tickBlock(item)
                    }
                    Unit
                }
                BlockRow(item.block, editable = !state.isPast, tick = tick) { editing = item.block }
            }
        }
        if (!state.isPast) {
            GameOutlinedButton(onClick = { adding = true }) { Text(stringResource(R.string.add_block)) }
        }
        if (state.date == state.today && state.settings.lateSuggestions) {
            GameOutlinedButton(onClick = { pickingFinish = true }) { Text(stringResource(R.string.finished_late)) }
        }
    }

    val block = editing
    if ((block != null || adding) && !state.isPast) {
        val close = {
            editing = null
            adding = false
        }
        BlockEditorSheet(
            initial = block?.fields ?: NewBlock,
            habits = state.habits,
            templateName = state.template?.name.orEmpty(),
            onDismiss = close,
            onSaveDay = { fields ->
                viewModel.saveForDay(block, fields)
                close()
            },
            onSaveEvery = if (state.template == null) {
                null
            } else {
                { fields ->
                    viewModel.saveEvery(block, fields)
                    close()
                }
            },
            onSkip = if (block == null) {
                null
            } else {
                {
                    viewModel.skip(block)
                    close()
                }
            },
            // A one-day block has nothing to delete beyond "skip".
            onDelete = if (block?.lineageId == null || state.template == null) {
                null
            } else {
                {
                    viewModel.delete(block)
                    close()
                }
            },
        )
    }

    if (pickingFinish) {
        TimeDialog(stringResource(R.string.finish_time), 1290, onDismiss = { pickingFinish = false }) {
            pickingFinish = false
            finish = it
        }
    }

    finish?.let { time ->
        val advice = LateNightAdvisor.advise(time, state.settings.usualWakeMin, state.settings.commuteMin)
        if (advice.wakeMin <= state.settings.usualWakeMin) {
            AlertDialog(
                onDismissRequest = { finish = null },
                title = { Text(stringResource(R.string.no_change_title)) },
                text = {
                    Text(stringResource(R.string.no_change_message, formatTime(state.settings.usualWakeMin)))
                },
                confirmButton = { TextButton(onClick = { finish = null }) { Text(stringResource(R.string.ok)) } },
            )
        } else AlertDialog(
            onDismissRequest = { finish = null },
            title = { Text(stringResource(R.string.late_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.late_message,
                        formatTime(advice.homeMin),
                        formatTime(advice.asleepMin),
                        formatTime(advice.wakeMin),
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    finish = null
                    viewModel.applyLate(advice.wakeMin)
                }) { Text(stringResource(R.string.apply)) }
            },
            dismissButton = { TextButton(onClick = { finish = null }) { Text(stringResource(R.string.ignore)) } },
        )
    }
}

@Composable
private fun DayHeader(state: TodayState, viewModel: TodayViewModel) {
    if (state.date == state.today) {
        val greeting = when (LocalTime.now().hour) {
            in 4..11 -> R.string.greeting_morning
            in 12..16 -> R.string.greeting_afternoon
            else -> R.string.greeting_evening
        }
        PageTitle(stringResource(greeting))
    }
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { viewModel.shiftDay(-1) }) {
            Icon(
                painterResource(R.drawable.ic_chevron_left),
                contentDescription = stringResource(R.string.previous_day),
            )
        }
        Text(
            formatDate(state.date),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        IconButton(onClick = { viewModel.shiftDay(1) }) {
            Icon(
                painterResource(R.drawable.ic_chevron_right),
                contentDescription = stringResource(R.string.next_day),
            )
        }
    }
    ButtonRow {
        val name = state.template?.name ?: stringResource(R.string.no_day_type)
        if (state.isPast) {
            Text(name)
        } else {
            DropdownPicker(name, state.templates.map { it.id to it.name }, viewModel::chooseTemplate)
        }
        if (state.date != state.today) {
            TextButton(onClick = viewModel::goToToday) { Text(stringResource(R.string.jump_today)) }
        }
    }
}
