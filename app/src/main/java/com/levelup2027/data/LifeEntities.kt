package com.levelup2027.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.levelup2027.domain.BookStatus
import com.levelup2027.domain.ChallengeMetric
import com.levelup2027.domain.ChoreArea
import com.levelup2027.domain.DataSource
import com.levelup2027.domain.MealSlot
import com.levelup2027.domain.MetricType
import com.levelup2027.domain.Period
import com.levelup2027.domain.ProjectStage
import com.levelup2027.domain.ReminderKind
import com.levelup2027.domain.RewardRule
import com.levelup2027.domain.RoadmapArea
import com.levelup2027.domain.TripStatus
import kotlinx.serialization.Serializable

// Plan tables (undo, reset, backup).

/** [month] is yyyymm. */
@Serializable
@Entity(tableName = "roadmap_item")
data class RoadmapItem(
    @PrimaryKey val id: String,
    val month: Int,
    val area: RoadmapArea,
    val text: String,
    val done: Boolean = false,
    val sort: Int = 0,
)

@Serializable
@Entity(tableName = "challenge")
data class Challenge(
    @PrimaryKey val id: String,
    val title: String,
    val period: Period,
    val start: Long,
    val metric: ChallengeMetric,
    val target: Int,
    val archived: Boolean = false,
)

@Serializable
@Entity(tableName = "reward")
data class Reward(
    @PrimaryKey val id: String,
    val title: String,
    val rule: RewardRule,
    val threshold: Int,
    val cost: Int? = null,
    val claimedOn: Long? = null,
    val sort: Int = 0,
)

@Serializable
@Entity(tableName = "vision_item")
data class VisionItem(
    @PrimaryKey val id: String,
    val area: RoadmapArea,
    val emoji: String,
    val text: String,
    val sort: Int = 0,
)

/** [daysMask] bit 0 is Monday. */
@Serializable
@Entity(tableName = "chore")
data class Chore(
    @PrimaryKey val id: String,
    val title: String,
    val area: ChoreArea,
    val daysMask: Int,
    val active: Boolean = true,
    val note: String = "",
    val sort: Int = 0,
    val builtIn: Boolean = false,
)

/** Protein and calories are approximate. */
@Serializable
@Entity(tableName = "meal")
data class Meal(
    @PrimaryKey val id: String,
    val name: String,
    val slot: MealSlot,
    val proteinG: Int,
    val kcal: Int,
    val ingredients: String = "",
    val archived: Boolean = false,
    val builtIn: Boolean = false,
    val sort: Int = 0,
)

@Serializable
@Entity(tableName = "meal_plan", primaryKeys = ["weekday", "slot"])
data class MealPlan(
    val weekday: Int,
    val slot: MealSlot,
    val mealId: String,
)

@Serializable
@Entity(tableName = "project")
data class Project(
    @PrimaryKey val id: String,
    val title: String,
    val stage: ProjectStage,
    val note: String = "",
    val month: Int? = null,
    val done: Boolean = false,
    val sort: Int = 0,
)

@Serializable
@Entity(tableName = "reminder")
data class Reminder(
    @PrimaryKey val id: String,
    val kind: ReminderKind,
    val title: String,
    val timeMin: Int,
    val daysMask: Int,
    val habitId: String? = null,
    val enabled: Boolean = false,
)

// Log tables (backup only; undo and reset never touch them).

@Serializable
@Entity(tableName = "body_metric", indices = [Index(value = ["externalId"], unique = true)])
data class BodyMetric(
    @PrimaryKey val id: String,
    val date: Long,
    val type: MetricType,
    val value: Double,
    val source: DataSource = DataSource.MANUAL,
    val externalId: String? = null,
    val userEdited: Boolean = false,
    val hidden: Boolean = false,
)

@Serializable
@Entity(tableName = "chore_log", primaryKeys = ["date", "choreId"])
data class ChoreLog(
    val date: Long,
    val choreId: String,
    val title: String,
)

@Serializable
@Entity(tableName = "book")
data class Book(
    @PrimaryKey val id: String,
    val title: String,
    val author: String = "",
    val technical: Boolean = false,
    val status: BookStatus = BookStatus.WANT,
    val finishedOn: Long? = null,
    val note: String = "",
)

@Serializable
@Entity(tableName = "trip")
data class Trip(
    @PrimaryKey val id: String,
    val title: String,
    val date: Long? = null,
    val status: TripStatus = TripStatus.IDEA,
    val cost: Int? = null,
    val note: String = "",
)

@Serializable
@Entity(tableName = "career_log")
data class CareerLog(
    @PrimaryKey val id: String,
    val date: Long,
    val minutes: Int,
    val projectId: String? = null,
    val note: String = "",
)

@Serializable
@Entity(tableName = "review", primaryKeys = ["period", "start"])
data class Review(
    val period: Period,
    val start: Long,
    val wentWell: String = "",
    val change: String = "",
    val note: String = "",
)

@Serializable
@Entity(tableName = "badge_earned")
data class BadgeEarned(
    @PrimaryKey val badgeId: String,
    val date: Long,
)
