package com.levelup2027.data.health

import androidx.room.withTransaction
import com.levelup2027.data.LevelUpDatabase
import com.levelup2027.data.LogRepository
import com.levelup2027.data.SettingsStore
import com.levelup2027.domain.HealthMerge
import com.levelup2027.domain.ImportWindow
import java.time.Instant
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface SyncResult {
    data class Done(val runs: Int, val nights: Int, val weights: Int) : SyncResult
    data object Unavailable : SyncResult
    data object NoPermission : SyncResult
    data object Failed : SyncResult
}

/** Imports recent weeks ([ImportWindow]) while the app is open. There is no background reading. */
class HealthImporter(
    val reader: HealthConnectReader,
    private val db: LevelUpDatabase,
    private val logs: LogRepository,
    private val settings: SettingsStore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val mutex = Mutex()

    private val last = MutableStateFlow<SyncResult?>(null)
    val lastResult: StateFlow<SyncResult?> = last.asStateFlow()

    fun syncInBackground() {
        scope.launch { sync() }
    }

    suspend fun sync() {
        mutex.withLock {
            last.value = try {
                runImport()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The provider can fail in several ways; manual entry keeps working.
                SyncResult.Failed
            }
        }
    }

    /** Runs [block] while no import is running, and holds back new ones until it ends. */
    suspend fun <T> whileIdle(block: suspend () -> T): T = mutex.withLock { block() }

    private suspend fun runImport(): SyncResult {
        if (!reader.isAvailable()) return SyncResult.Unavailable
        val granted = reader.granted().intersect(reader.permissions)
        if (granted.isEmpty()) return SyncResult.NoPermission
        val now = Instant.now()
        val current = settings.current()
        val nowMs = now.toEpochMilli()
        val from = ImportWindow.start(current.lastHealthSyncAt, nowMs, current.healthImportFromMs)
        val cutoff = ImportWindow.resetCutoff(current.lastHealthSyncAt, nowMs, current.healthImportFromMs)
        val data = reader.read(Instant.ofEpochMilli(from), now, granted, cutoff?.let { Instant.ofEpochMilli(it) })

        val result = db.withTransaction {
            val train = db.trainDao()
            val runs = HealthMerge.runs(data.runs, train.allRunLogs(), train.allSessions()) {
                UUID.randomUUID().toString()
            }
            val newRuns = runs.filter { run -> train.allRunLogs().none { it.id == run.id } }
            train.putRunLogs(runs)
            newRuns.forEach { logs.logMoveIfMissing(it.date, current.dailyCap) }

            val nights = HealthMerge.sleep(data.sleep, db.logDao().allDays(), current.dailyCap)
            db.logDao().putDays(nights)
            nights.forEach { day ->
                val bed = day.bedMin
                val wake = day.wakeMin
                if (bed != null && wake != null) {
                    logs.scoreSleep(day.date, bed, wake, current.sleepTargetMin, day.capSnapshot)
                }
            }

            val life = db.lifeDao()
            val weights = HealthMerge.weights(data.weights, life.allBodyMetrics()) { UUID.randomUUID().toString() }
            life.putBodyMetrics(weights)
            SyncResult.Done(runs.size, nights.size, weights.size)
        }
        settings.update { it.copy(lastHealthSyncAt = System.currentTimeMillis()) }
        return result
    }
}
