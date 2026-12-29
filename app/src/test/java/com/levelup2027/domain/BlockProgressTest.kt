package com.levelup2027.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class BlockProgressTest {
    private fun planned(id: String, habit: String?, oneDay: Boolean = false) = PlannedBlock(
        BlockFields(0, 30, id, BlockKind.NORMAL, habit),
        lineageId = if (oneDay) null else id,
        overrideId = if (oneDay) id else null,
        userEdited = false,
    )

    private fun resolve(
        vararg blocks: PlannedBlock,
        logged: Set<String> = emptySet(),
        ticked: Set<String> = emptySet(),
    ) = BlockProgress.resolve(blocks.toList(), setOf("move", "read", HabitIds.SLEEP), logged, ticked)

    @Test
    fun singleLinkMirrorsTheHabit() {
        val open = resolve(planned("a", "read"), ticked = setOf("a")).single()
        assertEquals(false, open.done)
        assertEquals(BlockTap.LogHabit("read"), open.tap)
        val done = resolve(planned("a", "read"), logged = setOf("read")).single()
        assertEquals(true, done.done)
        assertEquals(BlockTap.OpenHabit("read"), done.tap)
    }

    @Test
    fun sharedLinkTicksEachBlock() {
        val (first, second) = resolve(planned("a", "move"), planned("b", "move"), ticked = setOf("b"))
        assertEquals(BlockTap.Tick("move"), first.tap)
        assertEquals(false, first.done)
        assertEquals(true, second.done)
        assertEquals(BlockTap.Untick, second.tap)
    }

    @Test
    fun unlinkedAndHiddenHabitsOnlyTick() {
        val (none, hidden) = resolve(planned("a", null), planned("b", "later"))
        assertEquals(BlockTap.Tick(null), none.tap)
        assertEquals(BlockTap.Tick(null), hidden.tap)
    }

    @Test
    fun oneDayBlockUsesItsOverrideId() {
        val state = resolve(planned("o", null, oneDay = true), ticked = setOf("o")).single()
        assertEquals("o", state.key)
        assertEquals(true, state.done)
    }

    @Test
    fun untickKeepsTheLog() {
        val blocks = arrayOf(planned("a", "move"), planned("b", "move"))
        val ticked = resolve(*blocks, logged = setOf("move"), ticked = setOf("a")).first()
        assertEquals(BlockTap.Untick, ticked.tap)
        val after = resolve(*blocks, logged = setOf("move")).first()
        assertEquals(false, after.done)
        assertEquals(BlockTap.Tick(null), after.tap)
    }

    @Test
    fun sleepOpensItsSheetAndIsNeverLoggedByATick() {
        assertEquals(BlockTap.OpenHabit(HabitIds.SLEEP), resolve(planned("a", HabitIds.SLEEP)).single().tap)
        val shared = resolve(planned("a", HabitIds.SLEEP), planned("b", HabitIds.SLEEP))
        assertEquals(BlockTap.Tick(null), shared.first().tap)
    }
}
