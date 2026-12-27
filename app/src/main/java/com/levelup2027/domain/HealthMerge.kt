package com.levelup2027.domain

import com.levelup2027.data.BodyMetric
import com.levelup2027.data.DayRecord
import com.levelup2027.data.RunLog
import com.levelup2027.data.RunSession
import kotlin.math.abs
import kotlin.math.max

data class ImportedRun(
    val externalId: String,
    val date: Long,
    val distanceM: Int,
    val durationSec: Int,
    val startMs: Long,
    val endMs: Long,
)

data class ImportedSleep(
    val externalId: String,
    val wakeDate: Long,
    val bedMin: Int,
    val wakeMin: Int,
    val durationMin: Int,
)

data class ImportedWeight(val externalId: String, val date: Long, val kg: Double)

/**
 * Decides what an import writes. Rows the user edited or hid are never changed, and each
 * function returns only the rows to store.
 */
object HealthMerge {
    fun runs(
        imported: List<ImportedRun>,
        existing: List<RunLog>,
        sessions: List<RunSession>,
        newId: () -> String,
    ): List<RunLog> {
        val known = existing.mapNotNull { row -> row.externalId?.let { it to row } }.toMap()
        // Two apps can record the same run. Keep the one already stored, else the longer one.
        val kept = mutableListOf<ImportedRun>()
        imported
            .filter { it.distanceM > 0 }
            .sortedWith(compareBy<ImportedRun> { it.externalId !in known }.thenByDescending { it.distanceM })
            .forEach { run ->
                if (kept.none { run.startMs < it.endMs && it.startMs < run.endMs }) kept += run
            }
        return kept.mapNotNull { run ->
            val old = known[run.externalId]
            if (old != null) {
                if (old.userEdited || old.hidden) return@mapNotNull null
                val updated = old.copy(date = run.date, distanceM = run.distanceM, durationSec = run.durationSec)
                updated.takeIf { it != old }
            } else if (existing.any { sameAsManual(it, run) }) {
                null
            } else {
                RunLog(
                    id = newId(),
                    date = run.date,
                    distanceM = run.distanceM,
                    durationSec = run.durationSec,
                    sessionId = sessions.firstOrNull { it.date == run.date }?.id,
                    source = DataSource.HEALTH,
                    externalId = run.externalId,
                )
            }
        }
    }

    private fun sameAsManual(row: RunLog, run: ImportedRun): Boolean =
        row.source == DataSource.MANUAL && !row.hidden && row.date == run.date &&
            abs(row.distanceM - run.distanceM) <= 0.1 * max(row.distanceM, run.distanceM)

    /** The longest sleep of each wake date fills empty or previously imported times only. */
    fun sleep(imported: List<ImportedSleep>, days: List<DayRecord>, defaultCap: Int): List<DayRecord> {
        val byDate = days.associateBy { it.date }
        return imported.groupBy { it.wakeDate }.mapNotNull { (date, list) ->
            val best = list.maxBy { it.durationMin }
            val old = byDate[date] ?: DayRecord(date = date, capSnapshot = defaultCap)
            val empty = old.bedMin == null && old.wakeMin == null
            if (!empty && old.sleepSource != DataSource.HEALTH) return@mapNotNull null
            val updated = old.copy(
                bedMin = best.bedMin,
                wakeMin = best.wakeMin,
                sleepSource = DataSource.HEALTH,
                sleepExternalId = best.externalId,
            )
            updated.takeIf { it != old }
        }
    }

    fun weights(imported: List<ImportedWeight>, existing: List<BodyMetric>, newId: () -> String): List<BodyMetric> {
        val known = existing.mapNotNull { row -> row.externalId?.let { it to row } }.toMap()
        return imported
            .filter { it.kg > 0.0 && it.kg <= 500.0 }
            .distinctBy { it.externalId }
            .mapNotNull { weight ->
                val old = known[weight.externalId]
                if (old == null) {
                    BodyMetric(
                        id = newId(),
                        date = weight.date,
                        type = MetricType.WEIGHT_KG,
                        value = weight.kg,
                        source = DataSource.HEALTH,
                        externalId = weight.externalId,
                    )
                } else if (old.userEdited || old.hidden) {
                    null
                } else {
                    old.copy(date = weight.date, value = weight.kg).takeIf { it != old }
                }
            }
    }
}
