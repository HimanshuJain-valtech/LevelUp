package com.levelup2027.data

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString

class SeedLoader(
    private val context: Context,
    private val db: LevelUpDatabase,
    private val settings: SettingsStore,
) {
    suspend fun read(): PlanData = withContext(Dispatchers.IO) {
        val text = context.assets.open("seed/plan.json").bufferedReader().use { it.readText() }
        AppJson.decodeFromString<PlanData>(text)
    }

    /** Safe to call on every launch: only an empty database is filled. */
    suspend fun seedIfNeeded() {
        val seed = read()
        db.withTransaction {
            if (db.planDao().allTemplates().isEmpty()) db.planDao().replacePlan(seed)
        }
        settings.update { it.copy(seeded = true) }
    }
}
