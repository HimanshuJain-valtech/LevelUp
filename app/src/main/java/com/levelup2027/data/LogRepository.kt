package com.levelup2027.data

import androidx.room.withTransaction
import com.levelup2027.domain.DataSource
import com.levelup2027.domain.HabitIds
import com.levelup2027.domain.HabitStatus
import com.levelup2027.domain.Level
import com.levelup2027.domain.SleepXp
import com.levelup2027.domain.XpEngine
import kotlinx.coroutines.flow.Flow

class LogRepository(private val db: LevelUpDatabase, private val settings: SettingsStore) {
    private val dao = db.logDao()

    val logs: Flow<List<HabitLog>> = dao.logs()
    val days: Flow<List<DayRecord>> = dao.days()
    val ticks: Flow<List<BlockTick>> = dao.ticks()

    /** Ticks a plan block. [habit], if given and not logged yet that day, is logged at [level]. */
    suspend fun tick(date: Long, blockKey: String, title: String, habit: Habit?, level: Level?) {
        val cap = settings.current().dailyCap
        db.withTransaction {
            dao.putTicks(listOf(BlockTick(date, blockKey, title, System.currentTimeMillis())))
            if (habit != null && level != null && dao.log(date, habit.id) == null) write(date, habit, level, cap)
        }
    }

    /** Removes only the tick; any habit log stays. */
    suspend fun untick(date: Long, blockKey: String) {
        dao.deleteTick(date, blockKey)
    }

    /** A null [level] clears the log. */
    suspend fun setLevel(date: Long, habit: Habit, level: Level?) {
        val cap = settings.current().dailyCap
        db.withTransaction { write(date, habit, level, cap) }
    }

    suspend fun setSleep(date: Long, bedMin: Int?, wakeMin: Int?, sleepHabit: Habit?) {
        val current = settings.current()
        db.withTransaction {
            val record = dao.day(date) ?: DayRecord(date = date, capSnapshot = current.dailyCap)
            val source = if (bedMin == null && wakeMin == null) null else DataSource.MANUAL
            dao.putDays(
                listOf(record.copy(bedMin = bedMin, wakeMin = wakeMin, sleepSource = source, sleepExternalId = null)),
            )
            if (sleepHabit != null) {
                val level = if (bedMin != null && wakeMin != null) {
                    SleepXp.level(SleepXp.durationMin(bedMin, wakeMin), current.sleepTargetMin)
                } else {
                    null
                }
                write(date, sleepHabit, level, current.dailyCap)
            }
        }
    }

    /** Call inside a transaction. A saved run or strength session counts as Move. */
    suspend fun logMoveIfMissing(date: Long, cap: Int) {
        val move = db.planDao().allHabits()
            .firstOrNull { it.id == HabitIds.MOVE && it.status != HabitStatus.ARCHIVED } ?: return
        if (dao.log(date, move.id) == null) write(date, move, Level.NORMAL, cap)
    }

    /**
     * Call inside a transaction, after imported sleep times were stored for [date]. Scores
     * them like hand-entered ones.
     */
    suspend fun scoreSleep(date: Long, bedMin: Int, wakeMin: Int, targetMin: Int, cap: Int) {
        val habit = db.planDao().allHabits()
            .firstOrNull { it.id == HabitIds.SLEEP && it.status == HabitStatus.ACTIVE } ?: return
        write(date, habit, SleepXp.level(SleepXp.durationMin(bedMin, wakeMin), targetMin), cap)
    }

    /** A new cap applies from today; earlier days keep theirs. */
    suspend fun updateCap(today: Long, cap: Int) {
        db.withTransaction {
            dao.day(today)?.let { dao.putDays(listOf(it.copy(capSnapshot = cap))) }
        }
    }

    private suspend fun write(date: Long, habit: Habit, level: Level?, cap: Int) {
        if (level == null) {
            dao.deleteLog(date, habit.id)
            return
        }
        if (dao.day(date) == null) dao.putDays(listOf(DayRecord(date = date, capSnapshot = cap)))
        dao.putLogs(
            listOf(
                HabitLog(
                    date = date,
                    habitId = habit.id,
                    level = level,
                    xp = XpEngine.xpFor(level, habit.xpNormal),
                    category = habit.category,
                    habitName = habit.name,
                    updatedAt = System.currentTimeMillis(),
                ),
            ),
        )
    }
}
