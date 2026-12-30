package com.levelup2027.data

import android.content.Context
import androidx.room.Room
import com.levelup2027.ai.CoachService
import com.levelup2027.ai.KeyVault
import com.levelup2027.data.health.HealthConnectReader
import com.levelup2027.data.health.HealthImporter
import com.levelup2027.reminders.ReminderScheduler

class AppContainer(context: Context) {
    val db = Room.databaseBuilder(context, LevelUpDatabase::class.java, "levelup.db")
        .addMigrations(MIGRATION_2_3)
        .build()

    val settings = SettingsStore(context)
    val seed = SeedLoader(context, db, settings)
    val plans = PlanRepository(db, seed)
    val logs = LogRepository(db, settings)
    val life = LifeRepository(db, plans)
    val train = TrainRepository(db, plans, logs, seed, settings)
    val backup = BackupManager(context, db, settings, seed)
    val health = HealthImporter(HealthConnectReader(context), db, logs, settings)
    val scheduler = ReminderScheduler(context)
    val coach = CoachService(KeyVault(context))
    val reset = ResetManager(db, settings, seed, backup, health, coach)

    suspend fun reminders(): List<Reminder> = db.lifeDao().allReminders()
}
