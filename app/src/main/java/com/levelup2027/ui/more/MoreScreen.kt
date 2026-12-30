package com.levelup2027.ui.more

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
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
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.levelup2027.BuildConfig
import com.levelup2027.R
import com.levelup2027.data.AppContainer
import com.levelup2027.ui.ChipRow
import com.levelup2027.ui.GameOutlinedButton
import com.levelup2027.ui.MenuTile
import com.levelup2027.ui.MessageEffect
import com.levelup2027.ui.PageTitle
import com.levelup2027.ui.ScreenColumn
import com.levelup2027.ui.coach.CoachSetup
import com.levelup2027.ui.life.BooksPage
import com.levelup2027.ui.life.CareerPage
import com.levelup2027.ui.life.ChoresPage
import com.levelup2027.ui.life.LifeViewModel
import com.levelup2027.ui.life.MealsPage
import com.levelup2027.ui.life.ReviewsPage
import com.levelup2027.ui.life.TripsPage

private enum class MoreGroup(val title: Int) {
    PLAN(R.string.plan),
    LIFE(R.string.category_life),
    APP(R.string.group_app),
}

private enum class MorePage(val title: Int, val group: MoreGroup?, val icon: Int) {
    HOME(R.string.tab_more, null, R.drawable.ic_tab_more),
    TIMETABLE(R.string.timetable, MoreGroup.PLAN, R.drawable.ic_calendar),
    HABITS(R.string.habits, MoreGroup.PLAN, R.drawable.ic_list),
    RULES(R.string.rules, MoreGroup.PLAN, R.drawable.ic_sliders),
    CHORES(R.string.home_and_grooming, MoreGroup.LIFE, R.drawable.ic_home),
    MEALS(R.string.meals, MoreGroup.LIFE, R.drawable.ic_bowl),
    CAREER(R.string.category_career, MoreGroup.LIFE, R.drawable.ic_briefcase),
    BOOKS(R.string.books, MoreGroup.LIFE, R.drawable.ic_book),
    TRIPS(R.string.trips, MoreGroup.LIFE, R.drawable.ic_pin),
    REVIEWS(R.string.reviews, MoreGroup.LIFE, R.drawable.ic_pencil),
    REMINDERS(R.string.reminders, MoreGroup.APP, R.drawable.ic_bell),
    HEALTH(R.string.health_connect, MoreGroup.APP, R.drawable.ic_heart),
    COACH(R.string.coach_setup, MoreGroup.APP, R.drawable.ic_sparkle),
    BACKUP(R.string.backup, MoreGroup.APP, R.drawable.ic_download),
    WIDGET(R.string.widget_title, MoreGroup.APP, R.drawable.ic_phone),
}

@Composable
fun MoreScreen(container: AppContainer, snackbar: SnackbarHostState) {
    val viewModel = viewModel { MoreViewModel(container) }
    val loaded by viewModel.state.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf(MorePage.HOME) }
    val lifeViewModel = viewModel { LifeViewModel(container) }
    val life by lifeViewModel.state.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        lifeViewModel.onResume()
        onPauseOrDispose { }
    }
    MessageEffect(lifeViewModel.messages, snackbar, lifeViewModel::undo)

    MessageEffect(viewModel.messages, snackbar, viewModel::undo)
    BackHandler(enabled = page != MorePage.HOME) { page = MorePage.HOME }

    val state = loaded ?: return

    ScreenColumn {
        if (page != MorePage.HOME) {
            TextButton(onClick = { page = MorePage.HOME }) { Text(stringResource(R.string.back)) }
        }
        PageTitle(stringResource(page.title))
        when (page) {
            MorePage.HOME -> {
                Text(stringResource(R.string.appearance), style = MaterialTheme.typography.titleLarge)
                val mode = state.settings.themeMode.takeIf { it == "LIGHT" || it == "DARK" } ?: "SYSTEM"
                ChipRow(
                    listOf(
                        "SYSTEM" to stringResource(R.string.theme_system),
                        "LIGHT" to stringResource(R.string.theme_light),
                        "DARK" to stringResource(R.string.theme_dark),
                    ),
                    mode,
                ) { picked -> lifeViewModel.updateSettings { it.copy(themeMode = picked) } }
                MoreGroup.entries.forEach { group ->
                    Text(stringResource(group.title), style = MaterialTheme.typography.titleLarge)
                    MorePage.entries.filter { it.group == group }.forEach { target ->
                        MenuTile(target.icon, stringResource(target.title)) { page = target }
                    }
                }
                GameOutlinedButton(onClick = viewModel::undo, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.undo_last))
                }
                Text(stringResource(R.string.version_label, BuildConfig.VERSION_NAME))
            }
            MorePage.TIMETABLE -> TimetablePage(state, viewModel)
            MorePage.HABITS -> HabitsPage(state, viewModel)
            MorePage.RULES -> RulesPage(state, viewModel)
            MorePage.REMINDERS -> RemindersPage(state, viewModel)
            MorePage.HEALTH -> HealthPage(container, state)
            MorePage.BACKUP -> BackupPage(state, viewModel)
            MorePage.COACH -> CoachSetup(container)
            MorePage.WIDGET -> WidgetPage()
            MorePage.CHORES -> life?.let { ChoresPage(it, lifeViewModel) }
            MorePage.MEALS -> life?.let { MealsPage(it, lifeViewModel) }
            MorePage.CAREER -> life?.let { CareerPage(it, lifeViewModel) }
            MorePage.BOOKS -> life?.let { BooksPage(it, lifeViewModel) }
            MorePage.TRIPS -> life?.let { TripsPage(it, lifeViewModel) }
            MorePage.REVIEWS -> life?.let { ReviewsPage(it, lifeViewModel) }
        }
    }
}
