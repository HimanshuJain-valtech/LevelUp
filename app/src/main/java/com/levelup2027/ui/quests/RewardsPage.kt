package com.levelup2027.ui.quests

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
import com.levelup2027.data.Reward
import com.levelup2027.domain.BadgeRules
import com.levelup2027.domain.ConsistencyStats
import com.levelup2027.domain.Period
import com.levelup2027.domain.RewardRule
import com.levelup2027.ui.ButtonRow
import com.levelup2027.ui.ChipRow
import com.levelup2027.ui.GameButton
import com.levelup2027.ui.NumberEntry
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.TextEntry
import com.levelup2027.ui.XpBar
import com.levelup2027.ui.formatDate
import com.levelup2027.ui.life.EditDialog
import com.levelup2027.ui.life.LifeState
import com.levelup2027.ui.life.LifeViewModel

private fun RewardRule.labelRes(): Int = when (this) {
    RewardRule.STREAK_WEEKS -> R.string.rule_streak
    RewardRule.LEVEL -> R.string.rule_level
    RewardRule.MANUAL -> R.string.rule_manual
}

/** Unlocking only marks a reward as available. The user claims it; nothing is bought. */
@Composable
fun RewardsPage(state: LifeState, viewModel: LifeViewModel) {
    var editing by remember { mutableStateOf<Reward?>(null) }
    val rewards = state.data.plan.rewards
    val budget = state.settings.rewardBudget
    val streak = BadgeRules.bestStreak(state.data, state.today)
    val level = BadgeRules.level(state.data, state.settings.dailyCap)
    val month = ConsistencyStats.periodStart(Period.MONTH, state.today)
    val spent = rewards
        .filter { reward -> reward.claimedOn?.let { it >= month } == true }
        .sumOf { (it.cost ?: 0).toLong() }

    if (budget == null) {
        Text(stringResource(R.string.budget_unset))
    } else {
        Text(stringResource(R.string.budget_line, spent, budget))
        if (spent > budget) Text(stringResource(R.string.budget_over))
    }
    GameButton(onClick = {
        editing = Reward(viewModel.newId(), "", RewardRule.MANUAL, 0, sort = rewards.size)
    }) { Text(stringResource(R.string.add_reward)) }
    if (rewards.isEmpty()) Text(stringResource(R.string.nothing_yet))

    rewards.forEach { reward ->
        val unlocked = when (reward.rule) {
            RewardRule.STREAK_WEEKS -> streak >= reward.threshold
            RewardRule.LEVEL -> level >= reward.threshold
            RewardRule.MANUAL -> true
        }
        SectionCard {
            Text(reward.title, style = MaterialTheme.typography.titleMedium)
            when (reward.rule) {
                RewardRule.STREAK_WEEKS -> Text(stringResource(R.string.reward_streak, reward.threshold))
                RewardRule.LEVEL -> Text(stringResource(R.string.reward_level, reward.threshold))
                RewardRule.MANUAL -> Text(stringResource(R.string.reward_manual))
            }
            val cost = reward.cost
            if (budget != null && cost != null) Text(stringResource(R.string.cost_line, cost))
            val claimed = reward.claimedOn
            Text(
                when {
                    claimed != null -> stringResource(R.string.claimed_on, formatDate(claimed))
                    unlocked -> stringResource(R.string.available)
                    else -> stringResource(R.string.locked)
                },
            )
            if (claimed == null && !unlocked && reward.threshold > 0) {
                val now = if (reward.rule == RewardRule.LEVEL) level else streak
                XpBar(
                    now.toFloat() / reward.threshold,
                    stringResource(R.string.challenge_progress, now, reward.threshold),
                )
                Text(stringResource(R.string.challenge_progress, now, reward.threshold))
            }
            if (claimed == null && unlocked && budget != null && cost != null && spent + cost > budget) {
                Text(stringResource(R.string.claim_over_budget))
            }
            ButtonRow {
                if (claimed != null) {
                    TextButton(onClick = { viewModel.planEdit { it.saveReward(reward.copy(claimedOn = null)) } }) {
                        Text(stringResource(R.string.unclaim))
                    }
                } else if (unlocked) {
                    GameButton(onClick = {
                        viewModel.planEdit { it.saveReward(reward.copy(claimedOn = state.today)) }
                    }) { Text(stringResource(R.string.claim)) }
                }
                TextButton(onClick = { editing = reward }) { Text(stringResource(R.string.edit)) }
            }
        }
    }

    editing?.let { reward ->
        var title by remember(reward) { mutableStateOf(reward.title) }
        var rule by remember(reward) { mutableStateOf(reward.rule) }
        var threshold by remember(reward) { mutableStateOf(reward.threshold.toString()) }
        var cost by remember(reward) { mutableStateOf(reward.cost?.toString().orEmpty()) }
        EditDialog(
            title = stringResource(R.string.reward),
            canSave = title.isNotBlank(),
            onDismiss = { editing = null },
            onSave = {
                editing = null
                val saved = reward.copy(
                    title = title.trim(),
                    rule = rule,
                    threshold = (threshold.toIntOrNull() ?: 0).coerceIn(0, 100_000),
                    cost = if (budget == null) reward.cost else cost.toIntOrNull(),
                )
                viewModel.planEdit { it.saveReward(saved) }
            },
            onDelete = if (rewards.none { it.id == reward.id }) {
                null
            } else {
                {
                    editing = null
                    viewModel.planEdit { it.deleteReward(reward) }
                }
            },
        ) {
            TextEntry(stringResource(R.string.block_title), title) { title = it }
            ChipRow(RewardRule.entries.map { it to stringResource(it.labelRes()) }, rule) { rule = it }
            if (rule != RewardRule.MANUAL) {
                NumberEntry(stringResource(R.string.threshold), threshold) { threshold = it }
            }
            if (budget != null) NumberEntry(stringResource(R.string.cost), cost) { cost = it }
        }
    }
}
