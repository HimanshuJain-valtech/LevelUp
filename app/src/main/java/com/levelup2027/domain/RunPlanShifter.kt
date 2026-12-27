package com.levelup2027.domain

import com.levelup2027.data.RunSession

data class ShiftResult(
    val updates: List<RunSession>,
    val removes: List<RunSession>,
    /** Fewer than four weeks remain. Distances are never squeezed to make up for it. */
    val shortNotice: Boolean,
)

/** Moves one event's run plan after its date changed. Past, logged and hand-edited rows stay. */
object RunPlanShifter {
    private const val SHORT_NOTICE_DAYS = 28L

    fun shift(
        sessions: List<RunSession>,
        loggedIds: Set<String>,
        oldDate: Long,
        newDate: Long,
        today: Long,
    ): ShiftResult {
        val delta = monday(newDate) - monday(oldDate)

        fun fixed(s: RunSession) =
            s.date < today || s.id in loggedIds || (s.userEdited && s.type != RunType.RACE)

        val taken = sessions.filter { fixed(it) }.map { it.date }.toSet()
        val updates = mutableListOf<RunSession>()
        val removes = mutableListOf<RunSession>()
        sessions.filterNot { fixed(it) }.forEach { session ->
            if (session.type == RunType.RACE) {
                if (session.date != newDate) updates += session.copy(date = newDate)
            } else {
                val date = session.date + delta
                // Never stacked: a run that no longer fits is dropped, not squeezed in.
                if (date < today || date >= newDate || date in taken) {
                    removes += session
                } else if (date != session.date) {
                    updates += session.copy(date = date)
                }
            }
        }
        return ShiftResult(updates, removes, newDate - today < SHORT_NOTICE_DAYS)
    }

    private fun monday(date: Long): Long = date - Math.floorMod(date + 3, 7L)
}
