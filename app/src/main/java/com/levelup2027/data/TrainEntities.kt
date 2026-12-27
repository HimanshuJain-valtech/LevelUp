package com.levelup2027.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.levelup2027.domain.DataSource
import com.levelup2027.domain.EventType
import com.levelup2027.domain.ExerciseUnit
import com.levelup2027.domain.RoutineSource
import com.levelup2027.domain.RunType
import kotlinx.serialization.Serializable

// Plan tables (undo, reset, backup). Ids are uuid strings, or short fixed ids for seed rows.

@Serializable
@Entity(tableName = "event")
data class Event(
    @PrimaryKey val id: String,
    val name: String,
    val type: EventType,
    val date: Long? = null,
    val goal: String = "",
    val result: String = "",
    val sort: Int = 0,
)

@Serializable
@Entity(tableName = "run_session")
data class RunSession(
    @PrimaryKey val id: String,
    val eventId: String? = null,
    val date: Long,
    val type: RunType,
    val distanceM: Int,
    val note: String = "",
    val userEdited: Boolean = false,
)

/** Counts back from the event date; [startWeeksBefore] is the larger number. */
@Serializable
@Entity(tableName = "training_block")
data class TrainingBlock(
    @PrimaryKey val id: String,
    val eventId: String,
    val name: String,
    val focus: String = "",
    val startWeeksBefore: Int,
    val endWeeksBefore: Int,
    val sort: Int = 0,
)

@Serializable
@Entity(tableName = "exercise")
data class Exercise(
    @PrimaryKey val id: String,
    val name: String,
    val unit: ExerciseUnit,
    val equipment: String = "",
    val ladder: String? = null,
    val ladderStep: Int = 0,
    val archived: Boolean = false,
    val builtIn: Boolean = false,
)

@Serializable
@Entity(tableName = "routine")
data class Routine(
    @PrimaryKey val id: String,
    val name: String,
    val note: String = "",
    val source: RoutineSource = RoutineSource.USER,
    val archived: Boolean = false,
    val builtIn: Boolean = false,
    val sort: Int = 0,
)

@Serializable
@Entity(tableName = "routine_item")
data class RoutineItem(
    @PrimaryKey val id: String,
    val routineId: String,
    val exerciseId: String,
    val sort: Int = 0,
    val sets: Int,
    val minTarget: Int,
    val maxTarget: Int,
    val restSec: Int = 60,
    val loadText: String = "",
)

/** The routine for a weekday from a date on. A null routine means none. */
@Serializable
@Entity(tableName = "routine_day", primaryKeys = ["weekday", "validFrom"])
data class RoutineDay(
    val weekday: Int,
    val validFrom: Long,
    val routineId: String? = null,
)

// Log tables (backup only; undo and reset never touch them).

@Serializable
@Entity(tableName = "run_log", indices = [Index(value = ["externalId"], unique = true)])
data class RunLog(
    @PrimaryKey val id: String,
    val date: Long,
    val distanceM: Int,
    val durationSec: Int? = null,
    val effort: Int? = null,
    val pain: Boolean = false,
    val note: String = "",
    val sessionId: String? = null,
    val source: DataSource = DataSource.MANUAL,
    val externalId: String? = null,
    val userEdited: Boolean = false,
    /** Imported runs are hidden rather than deleted, so they are not imported again. */
    val hidden: Boolean = false,
)

@Serializable
@Entity(tableName = "strength_set")
data class StrengthSet(
    @PrimaryKey val id: String,
    val date: Long,
    val routineId: String? = null,
    val exerciseId: String,
    val exerciseName: String,
    val unit: ExerciseUnit,
    val setIndex: Int,
    val value: Int,
    val loadKg: Double? = null,
)
