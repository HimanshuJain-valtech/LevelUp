package com.levelup2027.data

import androidx.room.AutoMigration
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface PlanDao {
    @Query("SELECT * FROM day_template ORDER BY sort, name")
    fun templates(): Flow<List<DayTemplate>>

    @Query("SELECT * FROM template_block")
    fun blocks(): Flow<List<TemplateBlock>>

    @Query("SELECT * FROM weekday_assignment")
    fun assignments(): Flow<List<WeekdayAssignment>>

    @Query("SELECT * FROM day_choice")
    fun choices(): Flow<List<DayChoice>>

    @Query("SELECT * FROM block_override")
    fun overrides(): Flow<List<BlockOverride>>

    @Query("SELECT * FROM habit ORDER BY sort, name")
    fun habits(): Flow<List<Habit>>

    @Query("SELECT * FROM streak_policy")
    fun policies(): Flow<List<StreakPolicy>>

    @Query("SELECT * FROM day_template ORDER BY sort, name")
    suspend fun allTemplates(): List<DayTemplate>

    @Query("SELECT * FROM template_block")
    suspend fun allBlocks(): List<TemplateBlock>

    @Query("SELECT * FROM weekday_assignment")
    suspend fun allAssignments(): List<WeekdayAssignment>

    @Query("SELECT * FROM day_choice")
    suspend fun allChoices(): List<DayChoice>

    @Query("SELECT * FROM block_override")
    suspend fun allOverrides(): List<BlockOverride>

    @Query("SELECT * FROM habit ORDER BY sort, name")
    suspend fun allHabits(): List<Habit>

    @Query("SELECT * FROM streak_policy")
    suspend fun allPolicies(): List<StreakPolicy>

    @Upsert
    suspend fun putTemplates(items: List<DayTemplate>)

    @Upsert
    suspend fun putBlocks(items: List<TemplateBlock>)

    @Upsert
    suspend fun putAssignments(items: List<WeekdayAssignment>)

    @Upsert
    suspend fun putChoices(items: List<DayChoice>)

    @Upsert
    suspend fun putOverrides(items: List<BlockOverride>)

    @Upsert
    suspend fun putHabits(items: List<Habit>)

    @Upsert
    suspend fun putPolicies(items: List<StreakPolicy>)

    @Delete
    suspend fun deleteBlocks(items: List<TemplateBlock>)

    @Delete
    suspend fun deleteOverrides(items: List<BlockOverride>)

    @Query("DELETE FROM day_template")
    suspend fun clearTemplates()

    @Query("DELETE FROM template_block")
    suspend fun clearBlocks()

    @Query("DELETE FROM weekday_assignment")
    suspend fun clearAssignments()

    @Query("DELETE FROM day_choice")
    suspend fun clearChoices()

    @Query("DELETE FROM block_override")
    suspend fun clearOverrides()

    @Query("DELETE FROM habit")
    suspend fun clearHabits()

    @Query("DELETE FROM streak_policy")
    suspend fun clearPolicies()
}

@Dao
interface LogDao {
    @Query("SELECT * FROM habit_log")
    fun logs(): Flow<List<HabitLog>>

    @Query("SELECT * FROM day_record")
    fun days(): Flow<List<DayRecord>>

    @Query("SELECT * FROM habit_log ORDER BY date, habitId")
    suspend fun allLogs(): List<HabitLog>

    @Query("SELECT * FROM day_record ORDER BY date")
    suspend fun allDays(): List<DayRecord>

    @Query("SELECT * FROM habit_log WHERE date = :date AND habitId = :habitId")
    suspend fun log(date: Long, habitId: String): HabitLog?

    @Query("SELECT * FROM day_record WHERE date = :date")
    suspend fun day(date: Long): DayRecord?

    @Upsert
    suspend fun putLogs(items: List<HabitLog>)

    @Upsert
    suspend fun putDays(items: List<DayRecord>)

    @Query("DELETE FROM habit_log WHERE date = :date AND habitId = :habitId")
    suspend fun deleteLog(date: Long, habitId: String)

    @Query("DELETE FROM habit_log")
    suspend fun clearLogs()

    @Query("DELETE FROM day_record")
    suspend fun clearDays()

    @Query("SELECT * FROM block_tick")
    fun ticks(): Flow<List<BlockTick>>

    @Query("SELECT * FROM block_tick ORDER BY date, blockKey")
    suspend fun allTicks(): List<BlockTick>

    @Upsert
    suspend fun putTicks(items: List<BlockTick>)

    @Query("DELETE FROM block_tick WHERE date = :date AND blockKey = :blockKey")
    suspend fun deleteTick(date: Long, blockKey: String)

    @Query("DELETE FROM block_tick")
    suspend fun clearTicks()
}

@Dao
interface UndoDao {
    @Insert
    suspend fun insert(item: UndoSnapshot)

    @Query("SELECT * FROM undo_snapshot ORDER BY id DESC LIMIT 1")
    suspend fun latest(): UndoSnapshot?

    @Query("DELETE FROM undo_snapshot WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM undo_snapshot WHERE id NOT IN (SELECT id FROM undo_snapshot ORDER BY id DESC LIMIT 10)")
    suspend fun trim()

    @Query("DELETE FROM undo_snapshot")
    suspend fun clear()
}

/** Exactly what Room generates for the block_tick table; a unit test compares it with 3.json. */
internal const val CREATE_BLOCK_TICK =
    "CREATE TABLE IF NOT EXISTS `block_tick` (`date` INTEGER NOT NULL, `blockKey` TEXT NOT NULL, " +
        "`title` TEXT NOT NULL, `doneAt` INTEGER NOT NULL, PRIMARY KEY(`date`, `blockKey`))"

/** By hand, because there is no exported version 2 schema for Room to build it from. */
internal val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(CREATE_BLOCK_TICK)
    }
}

// No destructive migration fallback, ever: a missing migration must fail loudly.
@Database(
    entities = [
        DayTemplate::class,
        TemplateBlock::class,
        WeekdayAssignment::class,
        DayChoice::class,
        BlockOverride::class,
        Habit::class,
        HabitLog::class,
        DayRecord::class,
        StreakPolicy::class,
        UndoSnapshot::class,
        Event::class,
        RunSession::class,
        TrainingBlock::class,
        Exercise::class,
        Routine::class,
        RoutineItem::class,
        RoutineDay::class,
        RunLog::class,
        StrengthSet::class,
        RoadmapItem::class,
        Challenge::class,
        Reward::class,
        VisionItem::class,
        Chore::class,
        Meal::class,
        MealPlan::class,
        Project::class,
        Reminder::class,
        BodyMetric::class,
        ChoreLog::class,
        Book::class,
        Trip::class,
        CareerLog::class,
        Review::class,
        BadgeEarned::class,
        BlockTick::class,
    ],
    version = 3,
    autoMigrations = [AutoMigration(from = 1, to = 3)],
    exportSchema = true,
)
abstract class LevelUpDatabase : RoomDatabase() {
    abstract fun planDao(): PlanDao
    abstract fun logDao(): LogDao
    abstract fun undoDao(): UndoDao
    abstract fun trainDao(): TrainDao
    abstract fun lifeDao(): LifeDao
}
