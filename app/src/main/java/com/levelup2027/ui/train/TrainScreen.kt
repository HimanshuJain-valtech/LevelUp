package com.levelup2027.ui.train

import androidx.activity.compose.BackHandler
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.levelup2027.R
import com.levelup2027.data.AppContainer
import com.levelup2027.ui.MessageEffect
import com.levelup2027.ui.ScreenColumn
import com.levelup2027.ui.coach.CoachPage
import com.levelup2027.ui.coach.CoachSetup
import com.levelup2027.ui.coach.CoachViewModel

enum class TrainPage(val title: Int) {
    HOME(R.string.tab_train),
    RUN_PLAN(R.string.run_plan),
    RUNS(R.string.run_log),
    ROUTINES(R.string.routines),
    ROUTINE(R.string.edit_routine),
    SESSION(R.string.strength_session),
    EVENTS(R.string.events),
    BESTS(R.string.personal_bests),
    COACH(R.string.coach),
    COACH_SETUP(R.string.coach_setup),
}

@Composable
fun TrainScreen(container: AppContainer, snackbar: SnackbarHostState) {
    val viewModel = viewModel { TrainViewModel(container) }
    val coachViewModel = viewModel { CoachViewModel(container) }
    val loaded by viewModel.state.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf(TrainPage.HOME) }
    var routineId by rememberSaveable { mutableStateOf("") }

    LifecycleResumeEffect(Unit) {
        viewModel.onResume()
        onPauseOrDispose { }
    }
    MessageEffect(viewModel.messages, snackbar, viewModel::undo)
    MessageEffect(coachViewModel.messages, snackbar, coachViewModel::undo)
    val parent = if (page == TrainPage.COACH_SETUP) TrainPage.COACH else TrainPage.HOME
    BackHandler(enabled = page != TrainPage.HOME) { page = parent }

    val state = loaded ?: return
    fun open(target: TrainPage, routine: String) {
        routineId = routine
        page = target
    }

    ScreenColumn {
        if (page != TrainPage.HOME) {
            TextButton(onClick = { page = parent }) { Text(stringResource(R.string.back)) }
        }
        Text(
            stringResource(page.title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        when (page) {
            TrainPage.HOME -> TrainHome(state, viewModel, ::open)
            TrainPage.RUN_PLAN -> RunPlanPage(state, viewModel)
            TrainPage.RUNS -> RunsPage(state, viewModel)
            TrainPage.ROUTINES -> RoutinesPage(state, viewModel, ::open)
            TrainPage.ROUTINE -> RoutineEditorPage(state, viewModel, routineId)
            TrainPage.SESSION -> SessionPage(state, viewModel, routineId)
            TrainPage.EVENTS -> EventsPage(state, viewModel)
            TrainPage.BESTS -> BestsPage(state)
            TrainPage.COACH -> CoachPage(container) { page = TrainPage.COACH_SETUP }
            TrainPage.COACH_SETUP -> CoachSetup(container)
        }
    }
}
