package com.levelup2027.data

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString

class SeedLoader(
    private val context: Context,
    private val db: LevelUpDatabase,
    private val settings: SettingsStore,
) {
    private val mutex = Mutex()

    suspend fun read(): PlanData = load("seed/plan.json")

    /** The version 2 content: training, life and reminder rows. */
    suspend fun readV2(): PlanData = load("seed/plan2.json")

    private suspend fun load(path: String): PlanData = withContext(Dispatchers.IO) {
        val text = context.assets.open(path).bufferedReader().use { it.readText() }
        AppJson.decodeFromString<PlanData>(text)
    }

    /**
     * Safe to call on every launch. The first part fills only an empty database. The second
     * adds the version 2 rows once, without touching existing rows; if it is interrupted the
     * flag stays unset and it runs again.
     */
    suspend fun seedIfNeeded(): Unit = mutex.withLock {
        val current = settings.current()
        if (!current.seeded || db.planDao().allTemplates().isEmpty()) {
            val seed = read()
            db.withTransaction {
                if (db.planDao().allTemplates().isEmpty()) db.planDao().replaceCorePlan(seed)
            }
            settings.update { it.copy(seeded = true) }
        }
        if (!current.seededV2) {
            val seed = readV2()
            db.withTransaction {
                val habits = db.planDao().allHabits().map { it.id }.toSet()
                db.addNewPlanRows(
                    seed.copy(reminders = seed.reminders.filter { it.habitId == null || it.habitId in habits }),
                )
            }
            settings.update { it.copy(seededV2 = true) }
        }
    }
}
