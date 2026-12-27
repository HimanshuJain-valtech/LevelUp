package com.levelup2027.data

import androidx.room.withTransaction
import com.levelup2027.domain.Level
import com.levelup2027.domain.SleepXp
import com.levelup2027.domain.XpEngine
import kotlinx.coroutines.flow.Flow

class LogRepository(private val db: LevelUpDatabase, private val settings: SettingsStore) {
    private val dao = db.logDao()

    val logs: Flow<List<HabitLog>> = dao.logs()
    val days: Flow<List<DayRecord>> = dao.days()

    /** A null [level] clears the log. */
    suspend fun setLevel(date: Long, habit: Habit, level: Level?) {
        val cap = settings.current().dailyCap
        db.withTransaction { write(date, habit, level, cap) }
    }

    suspend fun setSleep(date: Long, bedMin: Int?, wakeMin: Int?, sleepHabit: Habit?) {
        val current = settings.current()
        db.withTransaction {
            val record = dao.day(date) ?: DayRecord(date = date, capSnapshot = current.dailyCap)
            dao.putDays(listOf(record.copy(bedMin = bedMin, wakeMin = wakeMin)))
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
