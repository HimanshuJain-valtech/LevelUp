package com.levelup2027.ui.train

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.levelup2027.R
import com.levelup2027.domain.Progression
import com.levelup2027.ui.SectionCard

@Composable
fun BestsPage(state: TrainState) {
    val bests = Progression.bests(state.sets)
    val longest = state.runs.maxOfOrNull { it.distanceM }
    if (bests.isEmpty() && longest == null) Text(stringResource(R.string.no_bests))
    if (longest != null) {
        SectionCard {
            Text(stringResource(R.string.longest_run), style = MaterialTheme.typography.titleMedium)
            Text(kmText(longest))
        }
    }
    bests.forEach { best ->
        SectionCard {
            Text(best.name, style = MaterialTheme.typography.titleMedium)
            Text(best.value.toString() + " " + stringResource(best.unit.labelRes()))
            best.loadKg?.let { Text(stringResource(R.string.best_load, it.toString())) }
        }
    }
}
