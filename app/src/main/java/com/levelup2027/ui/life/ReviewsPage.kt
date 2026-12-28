package com.levelup2027.ui.life

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.levelup2027.R
import com.levelup2027.domain.ConsistencyStats
import com.levelup2027.domain.Period
import com.levelup2027.ui.GameOutlinedButton
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.formatDate

@Composable
fun ReviewsPage(state: LifeState, viewModel: LifeViewModel) {
    var open by remember { mutableStateOf<Pair<Period, Long>?>(null) }
    val week = ConsistencyStats.periodStart(Period.WEEK, state.today)
    val month = ConsistencyStats.periodStart(Period.MONTH, state.today)

    listOf(
        R.string.review_this_week to (Period.WEEK to week),
        R.string.review_last_week to (Period.WEEK to ConsistencyStats.shift(Period.WEEK, week, -1)),
        R.string.review_this_month to (Period.MONTH to month),
        R.string.review_last_month to (Period.MONTH to ConsistencyStats.shift(Period.MONTH, month, -1)),
    ).forEach { (label, target) ->
        GameOutlinedButton(onClick = { open = target }) { Text(stringResource(label)) }
    }

    Text(stringResource(R.string.saved_reviews), style = MaterialTheme.typography.titleLarge)
    if (state.data.reviews.isEmpty()) Text(stringResource(R.string.nothing_yet))
    state.data.reviews.sortedByDescending { it.start }.forEach { review ->
        SectionCard {
            val name = if (review.period == Period.WEEK) R.string.weekly_review else R.string.monthly_review
            Text(
                stringResource(name) + " · " + formatDate(review.start),
                style = MaterialTheme.typography.titleSmall,
            )
            if (review.wentWell.isNotBlank()) Text(stringResource(R.string.went_well_line, review.wentWell))
            if (review.change.isNotBlank()) Text(stringResource(R.string.change_line, review.change))
            TextButton(onClick = { open = review.period to review.start }) { Text(stringResource(R.string.edit)) }
        }
    }

    open?.let { (period, start) ->
        ReviewDialog(state, viewModel, period, start) { open = null }
    }
}
