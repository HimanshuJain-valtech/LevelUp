package com.levelup2027.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.levelup2027.BuildConfig
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** Backup files are plain, unencrypted text. */
class BackupManager(
    private val context: Context,
    private val db: LevelUpDatabase,
    private val settings: SettingsStore,
) {
    private suspend fun snapshot(): BackupData {
        val current = settings.current()
        return db.withTransaction {
            BackupData(
                schemaVersion = BackupCodec.SCHEMA_VERSION,
                exportedAt = Instant.now().toString(),
                appVersion = BuildConfig.VERSION_NAME,
                plan = db.planDao().readPlan(),
                logs = db.logDao().allLogs(),
                days = db.logDao().allDays(),
                settings = current,
            )
        }
    }

    suspend fun export(uri: Uri): Boolean {
        val written = write(uri, BackupCodec.encode(snapshot()))
        if (written) settings.update { it.copy(lastBackupAt = System.currentTimeMillis()) }
        return written
    }

    suspend fun exportCsv(uri: Uri): Boolean = write(uri, Csv.habitLogs(db.logDao().allLogs()))

    suspend fun read(uri: Uri): BackupResult = withContext(Dispatchers.IO) {
        try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var count = input.read(buffer)
                while (count >= 0 && out.size() <= MAX_BYTES) {
                    out.write(buffer, 0, count)
                    count = input.read(buffer)
                }
                out.toByteArray()
            }
            if (bytes == null || bytes.size > MAX_BYTES) {
                BackupResult.Rejected(BackupProblem.UNREADABLE)
            } else {
                BackupCodec.decode(bytes.decodeToString())
            }
        } catch (e: IOException) {
            BackupResult.Rejected(BackupProblem.UNREADABLE)
        } catch (e: SecurityException) {
            BackupResult.Rejected(BackupProblem.UNREADABLE)
        }
    }

    private val safetyFile: File get() = File(context.filesDir, SAFETY_FILE)

    fun hasSafetyCopy(): Boolean = safetyFile.exists()

    /** The data as it was before the last restore. */
    suspend fun readSafetyCopy(): BackupResult = withContext(Dispatchers.IO) {
        try {
            BackupCodec.decode(safetyFile.readText())
        } catch (e: IOException) {
            BackupResult.Rejected(BackupProblem.UNREADABLE)
        }
    }

    /**
     * Saves a safety copy, then replaces everything in one transaction. Cannot be cancelled
     * half way. If the settings cannot be saved, the previous data is put back.
     */
    suspend fun restore(data: BackupData): Boolean = withContext(NonCancellable) {
        try {
            val previous = snapshot()
            val safety = BackupCodec.encode(previous)
            withContext(Dispatchers.IO) { safetyFile.writeText(safety) }
            replaceData(data)
            try {
                settings.update { data.settings.copy(seeded = true, lastBackupAt = it.lastBackupAt) }
            } catch (e: Exception) {
                replaceData(previous)
                throw e
            }
            db.undoDao().clear()
            true
        } catch (e: IOException) {
            false
        } catch (e: RuntimeException) {
            false
        }
    }

    private suspend fun replaceData(data: BackupData) {
        db.withTransaction {
            db.planDao().replacePlan(data.plan)
            db.logDao().clearLogs()
            db.logDao().clearDays()
            db.logDao().putLogs(data.logs)
            db.logDao().putDays(data.days)
        }
    }

    private suspend fun write(uri: Uri, text: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val stream = context.contentResolver.openOutputStream(uri, "wt")
            if (stream == null) {
                false
            } else {
                stream.use { it.write(text.toByteArray()) }
                true
            }
        } catch (e: IOException) {
            false
        } catch (e: SecurityException) {
            false
        }
    }

    private companion object {
        const val MAX_BYTES = 20 * 1024 * 1024
        const val SAFETY_FILE = "safety-before-restore.json"
    }
}
