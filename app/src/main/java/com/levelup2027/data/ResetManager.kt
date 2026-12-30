package com.levelup2027.data

import com.levelup2027.ai.CoachService
import com.levelup2027.data.health.HealthImporter
import com.levelup2027.domain.AppSettings
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** Removes everything on this phone and brings back the starting plan. */
class ResetManager(
    private val db: LevelUpDatabase,
    private val settings: SettingsStore,
    private val seed: SeedLoader,
    private val backup: BackupManager,
    private val health: HealthImporter,
    private val coach: CoachService,
) {
    /** Cannot be cancelled half way. No Health Connect import runs while it works. */
    suspend fun resetAll(): Boolean = withContext(NonCancellable) {
        try {
            health.whileIdle {
                // First, so that an interrupted reset seeds again on the next start.
                settings.update { AppSettings(healthImportFromMs = System.currentTimeMillis()) }
                // Not inside a transaction: Room does not allow that.
                withContext(Dispatchers.IO) { db.clearAllTables() }
                backup.deleteSafetyCopy()
                coach.deleteAllKeys()
                seed.seedIfNeeded()
            }
            true
        } catch (e: IOException) {
            false
        } catch (e: RuntimeException) {
            false
        }
    }
}
