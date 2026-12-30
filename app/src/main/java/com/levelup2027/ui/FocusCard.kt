package com.levelup2027.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.levelup2027.R
import com.levelup2027.domain.ConsistencyStats
import com.levelup2027.domain.FocusGoals
import com.levelup2027.domain.FocusView
import com.levelup2027.domain.Period
import com.levelup2027.ui.life.EditDialog
import com.levelup2027.ui.life.LifeState
import com.levelup2027.ui.life.LifeViewModel

/** The highlighted goals for this week and this month. */
@Composable
fun FocusCard(state: LifeState, viewModel: LifeViewModel) {
    var editing by remember { mutableStateOf<Period?>(null) }
    val week = FocusGoals.resolve(Period.WEEK, state.settings, state.data, state.today)
    val month = FocusGoals.resolve(Period.MONTH, state.settings, state.data, state.today)
    val colors = MaterialTheme.colorScheme

    ChunkyCard(
        face = colors.primaryContainer,
        edge = lerp(colors.primaryContainer, Color.Black, 0.25f),
        contentColor = colors.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (week == null && month == null) {
                ButtonRow {
                    FocusButton(stringResource(R.string.focus_set_week)) { editing = Period.WEEK }
                    FocusButton(stringResource(R.string.focus_set_month)) { editing = Period.MONTH }
                }
            } else {
                Period.entries.forEach { period ->
                    val view = if (period == Period.WEEK) week else month
                    if (view == null) {
                        val label = if (period == Period.WEEK) R.string.focus_set_week else R.string.focus_set_month
                        FocusButton(stringResource(label)) { editing = period }
                    } else {
                        FocusRow(
                            period,
                            view,
                            onEdit = { editing = period },
                            onToggle = {
                                viewModel.updateSettings { settings ->
                                    val goal = FocusGoals.goal(settings, period)
                                    FocusGoals.set(settings, period, goal?.copy(done = !view.done))
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    editing?.let { period -> FocusEditor(period, state, viewModel) { editing = null } }
}

@Composable
private fun FocusButton(text: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onPrimaryContainer),
    ) { Text(text) }
}

@Composable
private fun FocusRow(period: Period, view: FocusView, onEdit: () -> Unit, onToggle: () -> Unit) {
    val value = view.value
    val target = view.target
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_flag), contentDescription = null, modifier = Modifier.size(20.dp))
            Text(
                stringResource(if (period == Period.WEEK) R.string.this_week else R.string.focus_month),
                style = MaterialTheme.typography.titleSmall,
            )
        }
        Text(view.title, style = MaterialTheme.typography.titleLarge)
        val measured = value != null && target != null
        if (value != null && target != null) {
            val progress = stringResource(R.string.challenge_progress, value, target)
            XpBar(value.toFloat() / target.coerceAtLeast(1), progress)
            Text(progress)
        }
        ButtonRow {
            if (view.done && measured) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(R.drawable.ic_check), contentDescription = null)
                    Text(stringResource(R.string.done))
                }
            } else if (!measured) {
                TextButton(
                    onClick = onToggle,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                ) {
                    if (view.done) {
                        Icon(painterResource(R.drawable.ic_check), contentDescription = null)
                        Text(stringResource(R.string.done))
                    } else {
                        Text(stringResource(R.string.focus_mark_done))
                    }
                }
            }
            FocusButton(stringResource(R.string.edit), onEdit)
        }
    }
}

@Composable
private fun FocusEditor(period: Period, state: LifeState, viewModel: LifeViewModel, onClose: () -> Unit) {
    val start = ConsistencyStats.periodStart(period, state.today)
    val offered = FocusGoals.offered(period, state.data.plan.challenges, state.today)
    // A goal from an earlier week or month is not offered for editing.
    val current = FocusGoals.goal(state.settings, period)?.takeIf { it.start == start }
    var challengeId by remember {
        mutableStateOf(current?.challengeId?.takeIf { id -> offered.any { it.id == id } })
    }
    var text by remember { mutableStateOf(current?.text.orEmpty()) }

    EditDialog(
        title = stringResource(
            if (period == Period.WEEK) R.string.focus_title_week else R.string.focus_title_month,
        ),
        canSave = challengeId != null || text.isNotBlank(),
        onDismiss = onClose,
        onSave = {
            val picked = challengeId
            val own = text
            onClose()
            viewModel.updateSettings {
                val goal = FocusGoals.chosen(FocusGoals.goal(it, period), start, picked, own)
                FocusGoals.set(it, period, goal)
            }
        },
        onDelete = if (current == null) {
            null
        } else {
            {
                onClose()
                viewModel.updateSettings { FocusGoals.set(it, period, null) }
            }
        },
    ) {
        if (offered.isNotEmpty()) {
            val ownLabel = stringResource(R.string.focus_own)
            val options: List<Pair<String?, String>> =
                listOf(null to ownLabel) + offered.map { it.id to it.title }
            DropdownPicker(offered.firstOrNull { it.id == challengeId }?.title ?: ownLabel, options) {
                challengeId = it
            }
        }
        if (challengeId == null) {
            TextEntry(stringResource(R.string.focus_text), text) { text = it.take(FocusGoals.MAX_TEXT) }
        }
    }
}
