package com.levelup2027.ui.life

import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.levelup2027.R
import com.levelup2027.domain.ConsistencyStats
import com.levelup2027.domain.Period
import com.levelup2027.domain.ReviewFacts
import com.levelup2027.ui.ButtonRow
import com.levelup2027.ui.SectionCard

/** The Sunday nudge. It can be put away for the week. */
@Composable
fun ReviewCard(state: LifeState, viewModel: LifeViewModel) {
    var open by rememberSaveable { mutableStateOf(false) }
    val monday = ConsistencyStats.periodStart(Period.WEEK, state.today)
    val dismissId = "review-$monday"

    if (ReviewFacts.isWeeklyDue(state.data, state.today) && dismissId !in state.settings.dismissedSuggestions) {
        SectionCard {
            Text(stringResource(R.string.weekly_review), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.review_invite))
            ButtonRow {
                Button(onClick = { open = true }) { Text(stringResource(R.string.start)) }
                TextButton(onClick = {
                    viewModel.updateSettings {
                        it.copy(dismissedSuggestions = it.dismissedSuggestions + dismissId)
                    }
                }) { Text(stringResource(R.string.not_now)) }
            }
        }
    }
    if (open) ReviewDialog(state, viewModel, Period.WEEK, monday) { open = false }
}
