package com.levelup2027.domain

/** What tapping a plan row's done control does. */
sealed interface BlockTap {
    /** Log the linked habit at its default level. */
    data class LogHabit(val habitId: String) : BlockTap

    /** Open the habit's level sheet (or the sleep sheet), so nothing is removed by accident. */
    data class OpenHabit(val habitId: String) : BlockTap

    /** Tick the block and, if [alsoLog] has no log yet, log it too. */
    data class Tick(val alsoLog: String?) : BlockTap

    /** Remove the tick only. */
    data object Untick : BlockTap
}

data class BlockState(val block: PlannedBlock, val key: String, val done: Boolean, val tap: BlockTap)

/**
 * A block that is the only one of its day linked to a shown habit mirrors that habit. Every
 * other block has a tick of its own.
 */
object BlockProgress {
    fun resolve(
        blocks: List<PlannedBlock>,
        shownHabits: Set<String>,
        loggedHabits: Set<String>,
        ticked: Set<String>,
    ): List<BlockState> {
        val links = blocks.mapNotNull { it.fields.habitId }.groupingBy { it }.eachCount()
        return blocks.map { block ->
            val key = block.lineageId ?: block.overrideId.orEmpty()
            val habit = block.fields.habitId?.takeIf { it in shownHabits }
            if (habit != null && links[habit] == 1) {
                val done = habit in loggedHabits
                val tap = if (done || habit == HabitIds.SLEEP) {
                    BlockTap.OpenHabit(habit)
                } else {
                    BlockTap.LogHabit(habit)
                }
                BlockState(block, key, done, tap)
            } else if (key in ticked) {
                BlockState(block, key, true, BlockTap.Untick)
            } else {
                // Sleep needs times, so a tick never logs it.
                val alsoLog = habit?.takeIf { it != HabitIds.SLEEP && it !in loggedHabits }
                BlockState(block, key, false, BlockTap.Tick(alsoLog))
            }
        }
    }
}
