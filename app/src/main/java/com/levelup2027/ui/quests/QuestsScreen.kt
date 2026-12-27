package com.levelup2027.ui.quests

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.levelup2027.R
import com.levelup2027.data.AppContainer
import com.levelup2027.domain.BadgeRules
import com.levelup2027.domain.LevelCurve
import com.levelup2027.domain.XpEngine
import com.levelup2027.ui.MessageEffect
import com.levelup2027.ui.ScreenColumn
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.life.LifeState
import com.levelup2027.ui.life.LifeViewModel

private enum class QuestPage(val title: Int) {
    HOME(R.string.tab_quests),
    BADGES(R.string.badges),
    CHALLENGES(R.string.challenges),
    REWARDS(R.string.rewards),
    ROADMAP(R.string.roadmap),
    VISION(R.string.vision_board),
}

@Composable
fun QuestsScreen(container: AppContainer, snackbar: SnackbarHostState) {
    val viewModel = viewModel { LifeViewModel(container) }
    val loaded by viewModel.state.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf(QuestPage.HOME) }

    LaunchedEffect(Unit) { viewModel.evaluateBadges() }
    LifecycleResumeEffect(Unit) {
        viewModel.onResume()
        onPauseOrDispose { }
    }
    MessageEffect(viewModel.messages, snackbar, viewModel::undo)
    BackHandler(enabled = page != QuestPage.HOME) { page = QuestPage.HOME }

    val state = loaded ?: return

    ScreenColumn {
        if (page != QuestPage.HOME) {
            TextButton(onClick = { page = QuestPage.HOME }) { Text(stringResource(R.string.back)) }
        }
        Text(
            stringResource(page.title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        when (page) {
            QuestPage.HOME -> {
                LevelSummary(state)
                QuestPage.entries.filter { it != QuestPage.HOME }.forEach { target ->
                    OutlinedButton(onClick = { page = target }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(target.title))
                    }
                }
            }
            QuestPage.BADGES -> BadgesPage(state)
            QuestPage.CHALLENGES -> ChallengesPage(state, viewModel)
            QuestPage.REWARDS -> RewardsPage(state, viewModel)
            QuestPage.ROADMAP -> RoadmapPage(state, viewModel)
            QuestPage.VISION -> VisionPage(state, viewModel)
        }
    }
}

@Composable
private fun LevelSummary(state: LifeState) {
    val level = LevelCurve.progress(XpEngine.totalXp(state.data.logs, state.data.days, state.settings.dailyCap))
    SectionCard {
        Text(stringResource(R.string.level_long, level.level), style = MaterialTheme.typography.titleLarge)
        LinearProgressIndicator(progress = { level.fraction }, modifier = Modifier.fillMaxWidth())
        Text(stringResource(R.string.level_progress, level.xpIntoLevel, level.xpNeededForNext))
        Text(stringResource(R.string.best_streak, BadgeRules.bestStreak(state.data, state.today)))
        Text(stringResource(R.string.badge_count, state.data.badges.size))
    }
}
