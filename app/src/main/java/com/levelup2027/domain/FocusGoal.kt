package com.levelup2027.domain

import com.levelup2027.data.Challenge
import kotlinx.serialization.Serializable

/**
 * The goal highlighted for one week or month, starting on [start]. It is either a challenge
 * or the user's own [text].
 */
@Serializable
data class FocusGoal(
    val start: Long,
    val challengeId: String? = null,
    val text: String = "",
    val done: Boolean = false,
)

/** What to show. [value] and [target] are set only when the app can measure the goal. */
data class FocusView(
    val title: String,
    val value: Int?,
    val target: Int?,
    val done: Boolean,
)

object FocusGoals {
    const val MAX_TEXT = 200

    fun goal(settings: AppSettings, period: Period): FocusGoal? = when (period) {
        Period.WEEK -> settings.focusWeek
        Period.MONTH -> settings.focusMonth
    }

    fun set(settings: AppSettings, period: Period, goal: FocusGoal?): AppSettings = when (period) {
        Period.WEEK -> settings.copy(focusWeek = goal)
        Period.MONTH -> settings.copy(focusMonth = goal)
    }

    /** The goal to save. Saving the same one again keeps whether it is done. */
    fun chosen(previous: FocusGoal?, start: Long, challengeId: String?, text: String): FocusGoal {
        val own = if (challengeId == null) text.trim().take(MAX_TEXT) else ""
        val same = previous != null && previous.start == start &&
            previous.challengeId == challengeId && previous.text == own
        return FocusGoal(start, challengeId, own, same && previous?.done == true)
    }

    /** Challenges of the current week or month that can be highlighted. */
    fun offered(period: Period, challenges: List<Challenge>, today: Long): List<Challenge> {
        val start = ConsistencyStats.periodStart(period, today)
        return challenges.filter { !it.archived && it.period == period && it.start == start }
    }

    /** Null when nothing is set, the week or month has ended, or the challenge is gone. */
    fun resolve(period: Period, settings: AppSettings, data: Snapshot, today: Long): FocusView? {
        val goal = goal(settings, period) ?: return null
        if (goal.start != ConsistencyStats.periodStart(period, today)) return null
        val id = goal.challengeId
            ?: return if (goal.text.isBlank()) null else FocusView(goal.text, null, null, goal.done)
        val challenge = offered(period, data.plan.challenges, today).firstOrNull { it.id == id } ?: return null
        if (challenge.metric == ChallengeMetric.MANUAL) return FocusView(challenge.title, null, null, goal.done)
        val value = ChallengeProgress.value(challenge, data)
        return FocusView(challenge.title, value, challenge.target, value >= challenge.target)
    }
}
