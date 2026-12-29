package com.levelup2027.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.levelup2027.domain.BlockKind
import com.levelup2027.domain.Category
import com.levelup2027.domain.DataSource
import com.levelup2027.domain.HabitStatus
import com.levelup2027.domain.Level
import com.levelup2027.domain.OverrideAction
import kotlinx.serialization.Serializable

// Dates are epochDay values; times are minutes of the day.

@Serializable
@Entity(tableName = "day_template")
data class DayTemplate(
    @PrimaryKey val id: String,
    val name: String,
    val restDay: Boolean = false,
    val builtIn: Boolean = false,
    val archived: Boolean = false,
    val sort: Int = 0,
)

@Serializable
@Entity(tableName = "template_block")
data class TemplateBlock(
    @PrimaryKey val rowId: String,
    val lineageId: String,
    val templateId: String,
    val startMin: Int,
    val endMin: Int,
    val title: String,
    val kind: BlockKind = BlockKind.NORMAL,
    val habitId: String? = null,
    val validFrom: Long = 0L,
    val validTo: Long? = null,
)

@Serializable
@Entity(tableName = "weekday_assignment", primaryKeys = ["weekday", "validFrom"])
data class WeekdayAssignment(
    val weekday: Int,
    val validFrom: Long,
    val templateId: String,
)

@Serializable
@Entity(tableName = "day_choice")
data class DayChoice(
    @PrimaryKey val date: Long,
    val templateId: String,
)

@Serializable
@Entity(tableName = "block_override")
data class BlockOverride(
    @PrimaryKey val id: String,
    val date: Long,
    val lineageId: String? = null,
    val action: OverrideAction,
    val startMin: Int? = null,
    val endMin: Int? = null,
    val title: String? = null,
    val kind: BlockKind? = null,
    val habitId: String? = null,
    val byUser: Boolean = true,
)

@Serializable
@Entity(tableName = "habit")
data class Habit(
    @PrimaryKey val id: String,
    val name: String,
    val category: Category,
    val minText: String,
    val normalText: String,
    val bonusText: String,
    val xpNormal: Int,
    val targetPerWeek: Int,
    val status: HabitStatus,
    val suggestFrom: Long? = null,
    val sort: Int = 0,
    val builtIn: Boolean = false,
    val hasBonus: Boolean = true,
)

@Serializable
@Entity(tableName = "habit_log", primaryKeys = ["date", "habitId"])
data class HabitLog(
    val date: Long,
    val habitId: String,
    val level: Level,
    val xp: Int,
    val category: Category,
    val habitName: String,
    val updatedAt: Long,
)

@Serializable
@Entity(tableName = "day_record")
data class DayRecord(
    @PrimaryKey val date: Long,
    val bedMin: Int? = null,
    val wakeMin: Int? = null,
    val capSnapshot: Int,
    val note: String = "",
    /** Added in database version 2. Null when no times are recorded or for older rows. */
    val sleepSource: DataSource? = null,
    val sleepExternalId: String? = null,
)

/** A plan block ticked off on one day. [blockKey] is the lineage id, or the id of a one-day block. */
@Serializable
@Entity(tableName = "block_tick", primaryKeys = ["date", "blockKey"])
data class BlockTick(
    val date: Long,
    val blockKey: String,
    val title: String,
    val doneAt: Long,
)

@Serializable
@Entity(tableName = "streak_policy")
data class StreakPolicy(
    @PrimaryKey val effectiveFrom: Long,
    val minHabits: Int,
    val daysPerWeek: Int,
    val passesPerMonth: Int,
)

@Entity(tableName = "undo_snapshot")
data class UndoSnapshot(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val createdAt: Long,
    val planJson: String,
)

/** All editable plan tables: the seed files, undo snapshots and backups use this shape. */
@Serializable
data class PlanData(
    val templates: List<DayTemplate> = emptyList(),
    val blocks: List<TemplateBlock> = emptyList(),
    val assignments: List<WeekdayAssignment> = emptyList(),
    val choices: List<DayChoice> = emptyList(),
    val overrides: List<BlockOverride> = emptyList(),
    val habits: List<Habit> = emptyList(),
    val policies: List<StreakPolicy> = emptyList(),
    // Database version 2.
    val events: List<Event> = emptyList(),
    val sessions: List<RunSession> = emptyList(),
    val trainingBlocks: List<TrainingBlock> = emptyList(),
    val exercises: List<Exercise> = emptyList(),
    val routines: List<Routine> = emptyList(),
    val routineItems: List<RoutineItem> = emptyList(),
    val routineDays: List<RoutineDay> = emptyList(),
    val roadmap: List<RoadmapItem> = emptyList(),
    val challenges: List<Challenge> = emptyList(),
    val rewards: List<Reward> = emptyList(),
    val visionItems: List<VisionItem> = emptyList(),
    val chores: List<Chore> = emptyList(),
    val meals: List<Meal> = emptyList(),
    val mealPlan: List<MealPlan> = emptyList(),
    val projects: List<Project> = emptyList(),
    val reminders: List<Reminder> = emptyList(),
)
