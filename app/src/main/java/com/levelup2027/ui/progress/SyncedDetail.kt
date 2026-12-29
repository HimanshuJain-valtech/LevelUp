package com.levelup2027.ui.progress

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.levelup2027.R
import com.levelup2027.domain.ActivityStats
import com.levelup2027.domain.Bucket
import com.levelup2027.domain.ConsistencyStats
import com.levelup2027.domain.DataSource
import com.levelup2027.domain.MetricType
import com.levelup2027.domain.Period
import com.levelup2027.domain.SleepXp
import com.levelup2027.domain.Snapshot
import com.levelup2027.ui.BarChart
import com.levelup2027.ui.ButtonRow
import com.levelup2027.ui.ChartSeries
import com.levelup2027.ui.GameOutlinedButton
import com.levelup2027.ui.LineChart
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.StoredRunRow
import com.levelup2027.ui.WorkoutRow
import com.levelup2027.ui.bucketLabels
import com.levelup2027.ui.formatDate
import com.levelup2027.ui.formatTime

private const val MAX_DAYS = 31

/** Steps or distance not allowed yet. */
@Composable
internal fun SyncedBlocked(type: SyncedType, onAllow: () -> Unit) {
    val steps = type == SyncedType.STEPS
    SectionCard {
        Text(stringResource(type.label), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(if (steps) R.string.synced_steps_blocked else R.string.synced_distance_blocked))
        ButtonRow {
            GameOutlinedButton(onClick = onAllow) {
                Text(stringResource(if (steps) R.string.activity_allow_steps else R.string.activity_allow_distance))
            }
        }
    }
}

/** The chart of one type, then its entries, newest day first. */
@Composable
internal fun SyncedDetail(type: SyncedType, shown: SyncedPeriod, data: Snapshot, period: Period) {
    SyncedChart(type, shown, data, period)
    SyncedEntries(type, shown)
}

@Composable
private fun SyncedChart(type: SyncedType, shown: SyncedPeriod, data: Snapshot, period: Period) {
    val buckets = ConsistencyStats.buckets(period, shown.range.from)
    val labels = bucketLabels(period, buckets)
    val color = MaterialTheme.colorScheme.primary
    val name = stringResource(type.label)

    @Composable
    fun bars(unit: Int, value: (Bucket) -> Double?) {
        BarChart(name, stringResource(unit), labels, listOf(ChartSeries(name, buckets.map(value), color)))
    }

    @Composable
    fun line(title: Int, unit: Int, value: (Bucket) -> Double?) {
        val text = stringResource(title)
        LineChart(text, stringResource(unit), labels, ChartSeries(text, buckets.map(value), color))
    }

    when (type) {
        SyncedType.STEPS -> bars(R.string.unit_steps) { ActivityStats.total(shown.steps, it)?.toDouble() }
        SyncedType.DISTANCE -> bars(R.string.unit_km) { bucket ->
            ActivityStats.total(shown.distanceM, bucket)?.let { it / 1000.0 }
        }
        SyncedType.WORKOUTS -> {
            val counts = ActivityStats.workoutCounts(shown.movements)
            bars(R.string.unit_workouts) { ActivityStats.total(counts, it)?.toDouble() }
        }
        SyncedType.ACTIVE -> {
            val seconds = ActivityStats.activeSeconds(shown.movements)
            bars(R.string.unit_minutes) { bucket ->
                ActivityStats.total(seconds, bucket)?.let { (it / 60).toDouble() }
            }
        }
        SyncedType.SLEEP -> line(R.string.chart_sleep, R.string.unit_hours) { bucket ->
            ConsistencyStats.sleepAvgMin(data, bucket)?.let { it / 60.0 }
        }
        SyncedType.WEIGHT -> line(R.string.chart_weight_average, R.string.unit_kg) {
            ConsistencyStats.metricAvg(data, MetricType.WEIGHT_KG, it)
        }
    }
}

@Composable
private fun SyncedEntries(type: SyncedType, shown: SyncedPeriod) {
    val dates = when (type) {
        SyncedType.STEPS -> shown.steps.keys
        SyncedType.DISTANCE -> shown.distanceM.keys
        SyncedType.WORKOUTS, SyncedType.ACTIVE -> shown.movements.keys
        SyncedType.SLEEP -> shown.nights.map { it.date }
        SyncedType.WEIGHT -> shown.weights.map { it.date }
    }.distinct().sortedDescending().take(MAX_DAYS)

    SectionCard {
        Text(stringResource(R.string.synced_entries), style = MaterialTheme.typography.titleMedium)
        if (dates.isEmpty()) Text(stringResource(R.string.no_data))
        dates.forEach { date ->
            Text(
                formatDate(date),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.semantics { heading() },
            )
            DayEntries(type, shown, date)
        }
    }
}

@Composable
private fun DayEntries(type: SyncedType, shown: SyncedPeriod, date: Long) {
    when (type) {
        SyncedType.STEPS -> shown.steps[date]?.let {
            Text(stringResource(R.string.synced_steps_line, wholeNumber(it)))
        }
        SyncedType.DISTANCE -> shown.distanceM[date]?.let { Text(kilometres(it)) }
        SyncedType.WORKOUTS, SyncedType.ACTIVE -> shown.movements[date]?.let { day ->
            day.workouts.forEach { WorkoutRow(it) }
            day.runs.forEach { StoredRunRow(it) }
        }
        SyncedType.SLEEP -> shown.nights.filter { it.date == date }.forEach { night ->
            val bed = night.bedMin
            val wake = night.wakeMin
            if (bed != null && wake != null) {
                val times = formatTime(bed) + "–" + formatTime(wake)
                val duration = hoursMinutes(SleepXp.durationMin(bed, wake).toLong())
                Text(listOfNotNull(times, duration, sourceText(night.sleepSource)).joinToString(" · "))
            }
        }
        SyncedType.WEIGHT -> shown.weights.filter { it.date == date }.forEach { weight ->
            val value = stringResource(
                R.string.kg_value,
                "%.1f".format(LocalLocale.current.platformLocale, weight.value),
            )
            Text(listOfNotNull(value, sourceText(weight.source)).joinToString(" · "))
        }
    }
}

/** Nothing when the source was not recorded. */
@Composable
private fun sourceText(source: DataSource?): String? = when (source) {
    DataSource.HEALTH -> stringResource(R.string.via_health_connect)
    DataSource.MANUAL -> stringResource(R.string.activity_entered)
    null -> null
}
