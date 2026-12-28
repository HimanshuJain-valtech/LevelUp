package com.levelup2027.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.levelup2027.R
import com.levelup2027.data.AppContainer
import com.levelup2027.domain.AppDay
import com.levelup2027.domain.AppSettings
import com.levelup2027.domain.Badge
import com.levelup2027.domain.BadgeRules
import com.levelup2027.domain.Celebration
import com.levelup2027.domain.CelebrationInput
import com.levelup2027.domain.CelebrationMarks
import com.levelup2027.domain.CelebrationRules
import java.time.LocalDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Long enough to see the tile react, and for a restore to finish writing. */
private const val SETTLE_MS = 600L

/** Watches all data for the whole app, so celebrations work on every tab. */
class CelebrationViewModel(private val container: AppContainer) : ViewModel() {
    var pending by mutableStateOf<Celebration?>(null)
        private set
    var confettiDue by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            combine(container.life.snapshot, container.settings.flow) { data, settings -> data to settings }
                .collectLatest { (_, settings) ->
                    if (settings.seeded && settings.seededV2) {
                        delay(SETTLE_MS)
                        evaluate(settings)
                    }
                }
        }
    }

    private suspend fun evaluate(settings: AppSettings) {
        val input = withContext(Dispatchers.Default) {
            // Award first, so the first run records every badge already reached.
            container.life.awardBadges(settings)
            val data = container.life.snapshot.first()
            val today = AppDay.today(LocalDateTime.now(), settings.rolloverMin).toEpochDay()
            CelebrationInput(
                level = BadgeRules.level(data, settings.dailyCap),
                badges = data.badges.map { it.badgeId }.toSet(),
                today = today,
                allDone = CelebrationRules.allDone(data.plan.habits, data.logs, today),
            )
        }
        // Once the marks are saved, the dialog must follow.
        withContext(NonCancellable) {
            var found = Celebration()
            container.settings.update { current ->
                val decision = CelebrationRules.decide(
                    CelebrationMarks(current.celebratedLevel, current.celebratedBadges, current.celebratedDay),
                    input,
                )
                found = decision.celebration
                current.copy(
                    celebratedLevel = decision.marks.level,
                    celebratedBadges = decision.marks.badges,
                    celebratedDay = decision.marks.day,
                )
            }
            if (!found.isEmpty) {
                pending = pending?.plus(found) ?: found
                confettiDue = true
            }
        }
    }

    fun confettiShown() {
        confettiDue = false
    }

    fun dismiss() {
        pending = null
        confettiDue = false
    }
}

@Composable
fun CelebrationHost(container: AppContainer) {
    val viewModel = viewModel { CelebrationViewModel(container) }
    val celebration = viewModel.pending ?: return
    // A full-window dialog, so that the confetti falls in front of the card.
    Dialog(onDismissRequest = viewModel::dismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CelebrationCard(celebration, viewModel::dismiss)
            if (viewModel.confettiDue && motionEnabled()) {
                ConfettiOverlay(Modifier.fillMaxSize(), viewModel::confettiShown)
            }
        }
    }
}

@Composable
private fun CelebrationCard(celebration: Celebration, onClose: () -> Unit) {
    Surface(
        shape = CardShape,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth().padding(24.dp),
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(shape = CardShape, color = RewardYellow, contentColor = OnReward) {
                Icon(
                    painterResource(R.drawable.ic_trophy),
                    contentDescription = null,
                    modifier = Modifier.padding(16.dp).size(48.dp),
                )
            }
            Text(stringResource(R.string.celebrate_title), style = MaterialTheme.typography.headlineSmall)
            celebration.level?.let {
                Text(stringResource(R.string.celebrate_level, it), textAlign = TextAlign.Center)
            }
            Badge.entries.filter { it.id in celebration.badges }.forEach { badge ->
                Text(
                    stringResource(R.string.celebrate_badge, stringResource(badge.labelRes())),
                    textAlign = TextAlign.Center,
                )
            }
            if (celebration.day) Text(stringResource(R.string.celebrate_day), textAlign = TextAlign.Center)
            GameButton(onClick = onClose) { Text(stringResource(R.string.celebrate_close)) }
        }
    }
}
