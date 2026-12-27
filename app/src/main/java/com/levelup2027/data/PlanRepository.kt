package com.levelup2027.data

import androidx.room.withTransaction
import com.levelup2027.domain.BlockFields
import com.levelup2027.domain.DayPlanner
import com.levelup2027.domain.HabitStatus
import com.levelup2027.domain.LateNightAdvisor
import com.levelup2027.domain.OverrideAction
import com.levelup2027.domain.PlannedBlock
import com.levelup2027.domain.RowChanges
import com.levelup2027.domain.VersionedEdit
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.jsonObject

/** Every change runs in one transaction and saves an undo snapshot first. */
class PlanRepository(private val db: LevelUpDatabase, private val seedLoader: SeedLoader) {
    private val dao = db.planDao()
    private val undo = db.undoDao()

    /** A consistent snapshot of every plan table, re-read when any of them changes. */
    val plan: Flow<PlanData> = db.invalidationTracker.createFlow(*PlanTableNames)
        .map { db.withTransaction { db.readPlan() } }
        .distinctUntilChanged()

    private fun newId(): String = UUID.randomUUID().toString()

    /** Every plan change, from any screen, goes through here. */
    suspend fun edit(label: String, change: suspend (PlanData) -> Unit) {
        // Seeding first, so an undo snapshot never predates the new seed rows.
        seedLoader.seedIfNeeded()
        db.withTransaction {
            val before = db.readPlan()
            undo.insert(
                UndoSnapshot(
                    label = label,
                    createdAt = System.currentTimeMillis(),
                    planJson = AppJson.encodeToString(before),
                ),
            )
            undo.trim()
            change(before)
        }
    }

    /** Restores plan tables only; logs and day records are never touched. */
    suspend fun undoLast(): Boolean {
        seedLoader.seedIfNeeded()
        return db.withTransaction {
            val snapshot = undo.latest()
            if (snapshot == null) {
                false
            } else {
                val before = AppJson.decodeFromString<PlanData>(snapshot.planJson)
                // A snapshot saved by the previous app version knows nothing of the newer
                // tables; restoring it must not empty them.
                if ("events" in AppJson.parseToJsonElement(snapshot.planJson).jsonObject) {
                    db.replacePlan(before)
                } else {
                    dao.replaceCorePlan(before)
                }
                undo.delete(snapshot.id)
                true
            }
        }
    }

    private suspend fun apply(changes: RowChanges) {
        dao.deleteBlocks(changes.deletes)
        dao.putBlocks(changes.upserts)
    }

    private suspend fun clearOverrides(plan: PlanData, date: Long, lineageId: String) {
        dao.deleteOverrides(plan.overrides.filter { it.date == date && it.lineageId == lineageId })
    }

    private fun dated(
        date: Long,
        id: String,
        lineageId: String?,
        action: OverrideAction,
        fields: BlockFields?,
    ) = BlockOverride(
        id = id,
        date = date,
        lineageId = lineageId,
        action = action,
        startMin = fields?.startMin,
        endMin = fields?.endMin,
        title = fields?.title,
        kind = fields?.kind,
        habitId = fields?.habitId,
        byUser = true,
    )

    /** "Just this day". A null [block] adds a new one. */
    suspend fun saveForDay(date: Long, block: PlannedBlock?, fields: BlockFields) = edit("day block") { plan ->
        val lineage = block?.lineageId
        if (lineage == null) {
            val id = block?.overrideId ?: newId()
            dao.putOverrides(listOf(dated(date, id, null, OverrideAction.ADD, fields)))
        } else {
            clearOverrides(plan, date, lineage)
            dao.putOverrides(listOf(dated(date, newId(), lineage, OverrideAction.EDIT, fields)))
        }
    }

    suspend fun skipForDay(date: Long, block: PlannedBlock) = edit("skip block") { plan ->
        val lineage = block.lineageId
        if (lineage == null) {
            dao.deleteOverrides(plan.overrides.filter { it.id == block.overrideId })
        } else {
            clearOverrides(plan, date, lineage)
            dao.putOverrides(listOf(dated(date, newId(), lineage, OverrideAction.SKIP, null)))
        }
    }

    /**
     * "Every <template> from today". [date] is the day being viewed (null from the timetable);
     * its one-day override is removed so the change shows there too.
     */
    suspend fun saveEvery(
        templateId: String,
        date: Long?,
        block: PlannedBlock?,
        fields: BlockFields,
        today: Long,
    ) = edit("template block") { plan ->
        val lineage = block?.lineageId
        val row = plan.blocks.firstOrNull {
            it.lineageId == lineage && it.templateId == templateId && VersionedEdit.isOpen(it, today)
        }
        if (row == null) {
            dao.putBlocks(
                listOf(
                    TemplateBlock(
                        rowId = newId(),
                        lineageId = newId(),
                        templateId = templateId,
                        startMin = fields.startMin,
                        endMin = fields.endMin,
                        title = fields.title,
                        kind = fields.kind,
                        habitId = fields.habitId,
                        validFrom = today,
                    ),
                ),
            )
            // A one-day addition that became permanent must not show twice.
            dao.deleteOverrides(plan.overrides.filter { it.id == block?.overrideId })
        } else {
            apply(VersionedEdit.edit(row, fields, today, newId()))
            if (date != null) clearOverrides(plan, date, row.lineageId)
        }
    }

    suspend fun deleteBlock(templateId: String, block: PlannedBlock, today: Long) = edit("delete block") { plan ->
        val lineage = block.lineageId
        if (lineage == null) {
            dao.deleteOverrides(plan.overrides.filter { it.id == block.overrideId })
        } else {
            plan.blocks
                .filter { it.lineageId == lineage && it.templateId == templateId && VersionedEdit.isOpen(it, today) }
                .forEach { apply(VersionedEdit.delete(it, today)) }
        }
    }

    suspend fun chooseTemplate(date: Long, templateId: String) = edit("day type") {
        dao.putChoices(listOf(DayChoice(date, templateId)))
    }

    suspend fun applyLate(date: Long, wakeMin: Int) = edit("late night") { plan ->
        val change = LateNightAdvisor.changesFor(date, wakeMin, plan, ::newId)
        change.choice?.let { dao.putChoices(listOf(it)) }
        dao.deleteOverrides(plan.overrides.filter { it.date == date && !it.byUser })
        dao.putOverrides(change.overrides)
    }

    suspend fun assignWeekday(weekday: Int, templateId: String, today: Long) = edit("weekday") {
        dao.putAssignments(listOf(WeekdayAssignment(weekday, today, templateId)))
    }

    suspend fun createTemplate(name: String) = edit("new day type") { plan ->
        val sort = (plan.templates.maxOfOrNull { it.sort } ?: 0) + 1
        dao.putTemplates(listOf(DayTemplate(id = newId(), name = name, sort = sort)))
    }

    suspend fun duplicateTemplate(source: DayTemplate, name: String, today: Long) = edit("duplicate") { plan ->
        val id = newId()
        val sort = (plan.templates.maxOfOrNull { it.sort } ?: 0) + 1
        dao.putTemplates(listOf(source.copy(id = id, name = name, builtIn = false, archived = false, sort = sort)))
        dao.putBlocks(
            plan.blocks
                .filter { it.templateId == source.id && VersionedEdit.isOpen(it, today) }
                .map {
                    it.copy(rowId = newId(), lineageId = newId(), templateId = id, validFrom = today, validTo = null)
                },
        )
    }

    suspend fun saveTemplate(template: DayTemplate) = edit("day type details") {
        dao.putTemplates(listOf(template))
    }

    /** False when the template is still used by a weekday. */
    suspend fun archiveTemplate(template: DayTemplate, today: Long): Boolean {
        val current = db.withTransaction { dao.readCorePlan() }
        val inUse = (today..today + 6).any { date ->
            DayPlanner.templateId(date, current.copy(choices = emptyList())) == template.id
        }
        if (inUse) return false
        saveTemplate(template.copy(archived = true))
        return true
    }

    suspend fun resetTemplate(templateId: String, today: Long) {
        val seed = seedLoader.read()
        val original = seed.templates.firstOrNull { it.id == templateId } ?: return
        edit("reset day type") { plan ->
            dao.putTemplates(listOf(original))
            apply(VersionedEdit.reset(templateId, plan.blocks, seed.blocks, today, ::newId))
        }
    }

    suspend fun saveHabit(habit: Habit) = edit("habit") {
        dao.putHabits(listOf(habit))
    }

    suspend fun addHabit(habit: Habit) = edit("new habit") { plan ->
        val sort = (plan.habits.maxOfOrNull { it.sort } ?: 0) + 1
        dao.putHabits(listOf(habit.copy(id = newId(), sort = sort)))
    }

    suspend fun setHabitStatus(habit: Habit, status: HabitStatus) = saveHabit(habit.copy(status = status))

    suspend fun moveHabit(habitId: String, up: Boolean) = edit("reorder") { plan ->
        val shown = plan.habits.filter { it.status != HabitStatus.ARCHIVED }.toMutableList()
        val from = shown.indexOfFirst { it.id == habitId }
        val to = if (up) from - 1 else from + 1
        if (from >= 0 && to in shown.indices) {
            val moved = shown.removeAt(from)
            shown.add(to, moved)
            dao.putHabits(shown.mapIndexed { index, h -> h.copy(sort = index) })
        }
    }

    /** Restores the original wording and XP; status and position stay. */
    suspend fun resetHabit(habit: Habit) {
        val original = seedLoader.read().habits.firstOrNull { it.id == habit.id } ?: return
        saveHabit(original.copy(status = habit.status, sort = habit.sort))
    }

    suspend fun savePolicy(policy: StreakPolicy) = edit("streak rule") {
        dao.putPolicies(listOf(policy))
    }
}
