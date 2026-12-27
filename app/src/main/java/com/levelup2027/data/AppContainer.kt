package com.levelup2027.data

import android.content.Context
import androidx.room.Room

class AppContainer(context: Context) {
    private val db = Room.databaseBuilder(context, LevelUpDatabase::class.java, "levelup.db").build()

    val settings = SettingsStore(context)
    val seed = SeedLoader(context, db, settings)
    val plans = PlanRepository(db, seed)
    val logs = LogRepository(db, settings)
    val backup = BackupManager(context, db, settings)
}
