package com.levelup2027.ui.life

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.levelup2027.R
import com.levelup2027.domain.isDueOn
import com.levelup2027.ui.SectionCard

/** A labelled checkbox that is one large touch target. */
@Composable
fun CheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(label, modifier = Modifier.weight(1f))
    }
}

/** Today's chores. Ticking is optional and earns nothing. Shows nothing when none are due. */
@Composable
fun ChoresCard(state: LifeState, viewModel: LifeViewModel) {
    val due = state.data.plan.chores.filter { it.isDueOn(state.today) }
    if (due.isEmpty()) return
    val done = state.data.choreLogs.filter { it.date == state.today }.map { it.choreId }.toSet()
    SectionCard {
        Text(stringResource(R.string.chores_today), style = MaterialTheme.typography.titleMedium)
        due.forEach { chore ->
            CheckRow(chore.title, chore.id in done) { checked ->
                viewModel.write { it.setChoreDone(state.today, chore, checked) }
            }
        }
    }
}
