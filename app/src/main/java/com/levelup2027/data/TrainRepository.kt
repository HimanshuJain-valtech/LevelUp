package com.levelup2027.data

import androidx.room.withTransaction
import com.levelup2027.domain.CoachApply
import com.levelup2027.domain.CoachRoutine
import com.levelup2027.domain.DataSource
import com.levelup2027.domain.RoutineSource
import com.levelup2027.domain.RoutineValidator
import com.levelup2027.domain.RunPlanShifter
import java.util.UUID
import kotlinx.coroutines.flow.Flow

/** Run and strength logs, plus the training plan edits (each one undoable). */
class TrainRepository(
    private val db: LevelUpDatabase,
    private val plans: PlanRepository,
    private val logs: LogRepository,
    private val seedLoader: SeedLoader,
    private val settings: SettingsStore,
) {
    private val dao = db.trainDao()

    /** Includes hidden imported runs; screens filter them out. */
    val runs: Flow<List<RunLog>> = dao.runLogs()
    val sets: Flow<List<StrengthSet>> = dao.strengthSets()

    fun newId(): String = UUID.randomUUID().toString()

    suspend fun saveRun(run: RunLog) {
        val cap = settings.current().dailyCap
        db.withTransaction {
            val session = dao.allSessions().firstOrNull { it.date == run.date }
            val edited = run.source == DataSource.HEALTH
            dao.putRunLogs(listOf(run.copy(sessionId = session?.id, userEdited = edited)))
            logs.logMoveIfMissing(run.date, cap)
        }
    }

    /** An imported run is only hidden, so the next import does not bring it back. */
    suspend fun deleteRun(run: RunLog) {
        if (run.source == DataSource.HEALTH) {
            dao.putRunLogs(listOf(run.copy(hidden = true)))
        } else {
            dao.deleteRunLogs(listOf(run))
        }
    }

    /**
     * Stores the ticked sets of a session and removes the ones that were unticked. [all]
     * are every set shown on the screen; ids are stable, so saving twice changes nothing.
     */
    suspend fun saveSets(date: Long, done: List<StrengthSet>, all: List<StrengthSet>) {
        val cap = settings.current().dailyCap
        db.withTransaction {
            val keep = done.map { it.id }.toSet()
            dao.deleteStrengthSets(all.filter { it.id !in keep })
            dao.putStrengthSets(done)
            if (done.isNotEmpty()) logs.logMoveIfMissing(date, cap)
        }
    }

    suspend fun saveSession(session: RunSession) = plans.edit("run plan") {
        dao.putSessions(listOf(session.copy(userEdited = true)))
    }

    suspend fun deleteSession(session: RunSession) = plans.edit("delete run") {
        dao.deleteSessions(listOf(session))
    }

    /** Saves the event; with [movePlan] its run plan follows the new date. */
    suspend fun saveEvent(event: Event, movePlan: Boolean, today: Long) = plans.edit("event") { plan ->
        val old = plan.events.firstOrNull { it.id == event.id }
        dao.putEvents(listOf(event))
        val from = old?.date
        val to = event.date
        if (movePlan && from != null && to != null) {
            val runs = dao.allRunLogs().filter { !it.hidden }
            val sessions = plan.sessions.filter { it.eventId == event.id }
            val runDates = runs.map { it.date }.toSet()
            val logged = sessions.filter { s -> s.date in runDates || runs.any { it.sessionId == s.id } }
            val result = RunPlanShifter.shift(sessions, logged.map { it.id }.toSet(), from, to, today)
            dao.deleteSessions(result.removes)
            dao.putSessions(result.updates)
        }
    }

    /** Restores the original 10K plan from today on. Past and logged sessions stay. */
    suspend fun resetRunPlan(eventId: String, today: Long) {
        val seed = seedLoader.readV2()
        val original = seed.events.firstOrNull { it.id == eventId } ?: return
        plans.edit("reset run plan") { plan ->
            val runs = dao.allRunLogs().filter { !it.hidden }
            val runDates = runs.map { it.date }.toSet()
            fun stays(s: RunSession) = s.date < today || s.date in runDates || runs.any { it.sessionId == s.id }
            val mine = plan.sessions.filter { it.eventId == eventId }
            val kept = mine.filter { stays(it) }
            dao.deleteSessions(mine.filterNot { stays(it) })
            dao.putEvents(listOf(original))
            dao.putSessions(
                seed.sessions.filter { s ->
                    s.eventId == eventId && s.date >= today && kept.none { it.id == s.id || it.date == s.date }
                },
            )
        }
    }

    /**
     * Removes the event, its training blocks and its upcoming runs that are not logged.
     * Past and logged runs stay, no longer linked to an event.
     */
    suspend fun deleteEvent(event: Event, today: Long) = plans.edit("delete event") { plan ->
        val runs = dao.allRunLogs().filter { !it.hidden }
        val runDates = runs.map { it.date }.toSet()
        fun stays(s: RunSession) = s.date < today || s.date in runDates || runs.any { it.sessionId == s.id }
        val mine = plan.sessions.filter { it.eventId == event.id }
        dao.deleteSessions(mine.filterNot { stays(it) })
        dao.putSessions(mine.filter { stays(it) }.map { it.copy(eventId = null) })
        dao.deleteTrainingBlocks(plan.trainingBlocks.filter { it.eventId == event.id })
        dao.deleteEvents(listOf(event))
    }

    suspend fun saveBlock(block: TrainingBlock) = plans.edit("training block") {
        dao.putTrainingBlocks(listOf(block))
    }

    suspend fun deleteBlock(block: TrainingBlock) = plans.edit("delete training block") {
        dao.deleteTrainingBlocks(listOf(block))
    }

    suspend fun addRoutine(name: String) = plans.edit("new routine") { plan ->
        val sort = (plan.routines.maxOfOrNull { it.sort } ?: 0) + 1
        dao.putRoutines(listOf(Routine(id = newId(), name = name, source = RoutineSource.USER, sort = sort)))
    }

    suspend fun saveRoutine(routine: Routine) = plans.edit("routine") {
        dao.putRoutines(listOf(routine))
    }

    /** Frees the weekdays that used the routine, from today. */
    suspend fun archiveRoutine(routine: Routine, today: Long) = plans.edit("archive routine") { plan ->
        dao.putRoutines(listOf(routine.copy(archived = true)))
        val cleared = (1..7).filter { weekday ->
            // A change dated later counts too.
            plan.routineDays.any { it.weekday == weekday && it.routineId == routine.id }
        }
        dao.putRoutineDays(
            cleared.mapNotNull { weekday ->
                val current = plan.routineDays
                    .filter { it.weekday == weekday && it.validFrom <= today }
                    .maxByOrNull { it.validFrom }
                if (current?.routineId == routine.id) RoutineDay(weekday, today, null) else null
            },
        )
    }

    suspend fun assignDay(weekday: Int, routineId: String?, today: Long) = plans.edit("routine day") {
        dao.putRoutineDays(listOf(RoutineDay(weekday, today, routineId)))
    }

    suspend fun saveItem(item: RoutineItem) = plans.edit("routine exercise") {
        dao.putRoutineItems(listOf(item))
    }

    suspend fun addItem(item: RoutineItem) = plans.edit("add exercise") { plan ->
        val sort = (plan.routineItems.filter { it.routineId == item.routineId }.maxOfOrNull { it.sort } ?: -1) + 1
        dao.putRoutineItems(listOf(item.copy(id = newId(), sort = sort)))
    }

    suspend fun deleteItem(item: RoutineItem) = plans.edit("remove exercise") {
        dao.deleteRoutineItems(listOf(item))
    }

    suspend fun moveItem(item: RoutineItem, up: Boolean) = plans.edit("reorder exercises") { plan ->
        val items = plan.routineItems.filter { it.routineId == item.routineId }.sortedBy { it.sort }.toMutableList()
        val from = items.indexOfFirst { it.id == item.id }
        val to = if (up) from - 1 else from + 1
        if (from >= 0 && to in items.indices) {
            val moved = items.removeAt(from)
            items.add(to, moved)
            dao.putRoutineItems(items.mapIndexed { index, it -> it.copy(sort = index) })
        }
    }

    suspend fun saveExercise(exercise: Exercise) = plans.edit("exercise") {
        dao.putExercises(listOf(exercise))
    }

    /** A new AI routine takes over the days; the replaced one is only archived. */
    suspend fun applyCoachRoutine(draft: CoachRoutine, replacedId: String?, today: Long) {
        require(RoutineValidator.problems(draft).isEmpty())
        plans.edit("coach routine") { plan ->
            val changes = CoachApply.changes(plan, draft, replacedId, today, ::newId)
            dao.putExercises(changes.newExercises)
            dao.putRoutines(listOfNotNull(changes.routine, changes.archived))
            dao.putRoutineItems(changes.items)
            dao.putRoutineDays(changes.days)
        }
    }

    suspend fun resetRoutine(routineId: String) {
        val seed = seedLoader.readV2()
        val original = seed.routines.firstOrNull { it.id == routineId } ?: return
        plans.edit("reset routine") { plan ->
            dao.deleteRoutineItems(plan.routineItems.filter { it.routineId == routineId })
            dao.putRoutines(listOf(original))
            dao.putRoutineItems(seed.routineItems.filter { it.routineId == routineId })
        }
    }
}
