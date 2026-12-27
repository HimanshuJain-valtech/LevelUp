package com.levelup2027.ui.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.levelup2027.R
import com.levelup2027.ui.NumberEntry
import com.levelup2027.ui.SwitchRow
import com.levelup2027.ui.TimeButton

@Composable
fun RulesPage(state: MoreState, viewModel: MoreViewModel) {
    val settings = state.settings
    val policy = state.policy
    var cap by remember(settings) { mutableStateOf(settings.dailyCap.toString()) }
    var sleep by remember(settings) { mutableStateOf(settings.sleepTargetMin.toString()) }
    var commute by remember(settings) { mutableStateOf(settings.commuteMin.toString()) }
    var wake by remember(settings) { mutableStateOf(settings.usualWakeMin) }
    var rollover by remember(settings) { mutableStateOf(settings.rolloverMin) }
    var late by remember(settings) { mutableStateOf(settings.lateSuggestions) }
    var progression by remember(settings) { mutableStateOf(settings.progressionSuggestions) }
    var minHabits by remember(policy) { mutableStateOf(policy.minHabits.toString()) }
    var days by remember(policy) { mutableStateOf(policy.daysPerWeek.toString()) }
    var passes by remember(policy) { mutableStateOf(policy.passesPerMonth.toString()) }
    var budget by remember(settings) { mutableStateOf(settings.rewardBudget?.toString().orEmpty()) }

    NumberEntry(stringResource(R.string.daily_cap), cap) { cap = it }
    NumberEntry(stringResource(R.string.min_habits), minHabits) { minHabits = it }
    NumberEntry(stringResource(R.string.days_per_week), days) { days = it }
    NumberEntry(stringResource(R.string.passes_per_month), passes) { passes = it }
    Text(stringResource(R.string.policy_note))
    NumberEntry(stringResource(R.string.sleep_target), sleep) { sleep = it }
    NumberEntry(stringResource(R.string.commute_minutes), commute) { commute = it }
    TimeButton(stringResource(R.string.usual_wake), wake, wake) { wake = it }
    TimeButton(stringResource(R.string.rollover), rollover, rollover) { rollover = it.coerceAtMost(719) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = late, role = Role.Switch, onValueChange = { late = it }),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.late_suggestions), modifier = Modifier.weight(1f))
        Switch(checked = late, onCheckedChange = null)
    }
    SwitchRow(stringResource(R.string.progression_suggestions), progression) { progression = it }
    NumberEntry(stringResource(R.string.reward_budget), budget) { budget = it }
    Button(onClick = {
        viewModel.saveRules(
            settings.copy(
                dailyCap = (cap.toIntOrNull() ?: settings.dailyCap).coerceIn(0, 10_000),
                sleepTargetMin = (sleep.toIntOrNull() ?: settings.sleepTargetMin).coerceIn(60, 900),
                commuteMin = (commute.toIntOrNull() ?: settings.commuteMin).coerceIn(0, 300),
                usualWakeMin = wake,
                rolloverMin = rollover,
                lateSuggestions = late,
                progressionSuggestions = progression,
                rewardBudget = budget.toIntOrNull(),
            ),
            minHabits = (minHabits.toIntOrNull() ?: policy.minHabits).coerceIn(1, 50),
            daysPerWeek = (days.toIntOrNull() ?: policy.daysPerWeek).coerceIn(1, 7),
            passes = (passes.toIntOrNull() ?: policy.passesPerMonth).coerceIn(0, 31),
        )
    }) { Text(stringResource(R.string.save)) }
}
