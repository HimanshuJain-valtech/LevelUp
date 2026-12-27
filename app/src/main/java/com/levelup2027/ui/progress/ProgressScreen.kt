package com.levelup2027.ui.progress

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.levelup2027.R
import com.levelup2027.data.AppContainer
import com.levelup2027.domain.Bucket
import com.levelup2027.domain.Category
import com.levelup2027.domain.ConsistencyStats
import com.levelup2027.domain.MetricType
import com.levelup2027.domain.Period
import com.levelup2027.domain.WeightAdvice
import com.levelup2027.domain.WeightTrend
import com.levelup2027.ui.BarChart
import com.levelup2027.ui.ChartSeries
import com.levelup2027.ui.ChipRow
import com.levelup2027.ui.LineChart
import com.levelup2027.ui.MessageEffect
import com.levelup2027.ui.MetricSection
import com.levelup2027.ui.ScreenColumn
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.life.LifeState
import com.levelup2027.ui.life.LifeViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.min

private const val TREND_WEEKS = 8

private fun Category.labelRes(): Int = when (this) {
    Category.FITNESS -> R.string.category_fitness
    Category.MIND -> R.string.category_mind
    Category.CAREER -> R.string.category_career
    Category.LIFE -> R.string.category_life
}

@Composable
fun ProgressScreen(container: AppContainer, snackbar: SnackbarHostState) {
    val viewModel = viewModel { LifeViewModel(container) }
    val loaded by viewModel.state.collectAsStateWithLifecycle()
    var period by rememberSaveable { mutableStateOf(Period.WEEK) }
    /** Periods back from the current one. */
    var back by rememberSaveable { mutableStateOf(0) }

    LifecycleResumeEffect(Unit) {
        viewModel.onResume()
        onPauseOrDispose { }
    }
    MessageEffect(viewModel.messages, snackbar, viewModel::undo)

    val state = loaded ?: return
    val current = ConsistencyStats.periodStart(period, state.today)
    val start = ConsistencyStats.shift(period, current, -back.toLong())

    ScreenColumn {
        Text(
            stringResource(R.string.tab_progress),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        ChipRow(
            listOf(Period.WEEK to stringResource(R.string.week), Period.MONTH to stringResource(R.string.month)),
            period,
        ) {
            period = it
            back = 0
        }
        PeriodHeader(period, start, canGoForward = back > 0, onBack = { back++ }, onForward = { back-- })
        Summary(state, period, start)
        PeriodCharts(state, period, start)
        Trends(state, period, start)

        val advice = WeightTrend.advice(state.data.metrics, state.today)
        if (advice != null) {
            SectionCard {
                Text(
                    stringResource(
                        when (advice) {
                            WeightAdvice.MORE -> R.string.weight_more
                            WeightAdvice.LESS -> R.string.weight_less
                            WeightAdvice.STEADY -> R.string.weight_steady
                        },
                    ),
                )
            }
        }
        MetricType.entries.forEach { type ->
            MetricSection(
                type,
                state.data.metrics,
                state.today,
                onAdd = { date, value -> viewModel.write { it.addMetric(date, type, value) } },
                onDelete = { metric -> viewModel.write { it.deleteMetric(metric) } },
            )
        }
    }
}

@Composable
private fun PeriodHeader(
    period: Period,
    start: Long,
    canGoForward: Boolean,
    onBack: () -> Unit,
    onForward: () -> Unit,
) {
    val locale = LocalLocale.current.platformLocale
    val previous = stringResource(R.string.previous_period)
    val next = stringResource(R.string.next_period)
    val pattern = if (period == Period.WEEK) "d MMM yyyy" else "MMMM yyyy"
    val date = LocalDate.ofEpochDay(start).format(DateTimeFormatter.ofPattern(pattern, locale))
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onBack, modifier = Modifier.semantics { contentDescription = previous }) { Text("‹") }
        Text(
            if (period == Period.WEEK) stringResource(R.string.from_date, date) else date,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
        )
        TextButton(
            onClick = onForward,
            enabled = canGoForward,
            modifier = Modifier.semantics { contentDescription = next },
        ) { Text("›") }
    }
}

@Composable
private fun Summary(state: LifeState, period: Period, start: Long) {
    val range = Bucket(start, ConsistencyStats.periodEnd(period, start))
    val consistency = ConsistencyStats.consistency(state.data, range, state.today)
    SectionCard {
        Text(stringResource(R.string.kept_days), style = MaterialTheme.typography.titleMedium)
        Text(
            if (consistency == null) {
                stringResource(R.string.no_logs_here)
            } else {
                stringResource(R.string.kept_of, consistency.kept, consistency.days)
            },
        )
    }
}

@Composable
private fun bucketLabels(period: Period, buckets: List<Bucket>): List<String> {
    val locale = LocalLocale.current.platformLocale
    val format = DateTimeFormatter.ofPattern(if (period == Period.WEEK) "EEE" else "d MMM", locale)
    return buckets.map { LocalDate.ofEpochDay(it.from).format(format) }
}

@Composable
private fun PeriodCharts(state: LifeState, period: Period, start: Long) {
    val data = state.data
    val buckets = ConsistencyStats.buckets(period, start)
    val labels = bucketLabels(period, buckets)
    val colors = MaterialTheme.colorScheme

    val xp = buckets.map { ConsistencyStats.xpByCategory(data, it) }
    val categoryColors = mapOf(
        Category.FITNESS to colors.primary,
        Category.MIND to colors.tertiary,
        Category.CAREER to colors.secondary,
        Category.LIFE to colors.outline,
    )
    val categories = Category.entries.map { category ->
        ChartSeries(
            stringResource(category.labelRes()),
            xp.map { day -> day?.let { (it[category] ?: 0).toDouble() } },
            categoryColors.getValue(category),
        )
    }
    BarChart(stringResource(R.string.chart_xp), stringResource(R.string.unit_xp), labels, categories, stacked = true)

    BarChart(
        stringResource(R.string.chart_run),
        stringResource(R.string.unit_km),
        labels,
        listOf(
            ChartSeries(
                stringResource(R.string.status_planned),
                buckets.map { bucket -> ConsistencyStats.runPlannedM(data, bucket)?.let { it / 1000.0 } },
                colors.outline,
            ),
            ChartSeries(
                stringResource(R.string.status_done),
                buckets.map { bucket -> ConsistencyStats.runDoneM(data, bucket)?.let { it / 1000.0 } },
                colors.primary,
            ),
        ),
    )

    val strength = stringResource(R.string.chart_strength)
    BarChart(
        strength,
        stringResource(R.string.unit_sessions),
        labels,
        listOf(
            ChartSeries(strength, buckets.map { ConsistencyStats.strengthSessions(data, it)?.toDouble() }, colors.primary),
        ),
    )

    val career = stringResource(R.string.chart_career)
    BarChart(
        career,
        stringResource(R.string.unit_hours),
        labels,
        listOf(
            ChartSeries(
                career,
                buckets.map { bucket -> ConsistencyStats.careerMin(data, bucket)?.let { it / 60.0 } },
                colors.tertiary,
            ),
        ),
    )

    val sleep = stringResource(R.string.chart_sleep)
    LineChart(
        sleep,
        stringResource(R.string.unit_hours),
        labels,
        ChartSeries(
            sleep,
            buckets.map { bucket -> ConsistencyStats.sleepAvgMin(data, bucket)?.let { it / 60.0 } },
            colors.primary,
        ),
    )
}

/** Weight and waist move slowly, so they are always shown as weekly averages over several weeks. */
@Composable
private fun Trends(state: LifeState, period: Period, start: Long) {
    val end = min(ConsistencyStats.periodEnd(period, start), state.today)
    val weeks = ConsistencyStats.weeksEndingAt(end, TREND_WEEKS)
    val labels = bucketLabels(Period.MONTH, weeks)
    val color = MaterialTheme.colorScheme.primary

    listOf(
        Triple(MetricType.WEIGHT_KG, R.string.chart_weight, R.string.unit_kg),
        Triple(MetricType.WAIST_CM, R.string.chart_waist, R.string.unit_cm),
    ).forEach { (type, title, unit) ->
        val name = stringResource(title)
        LineChart(
            name,
            stringResource(unit),
            labels,
            ChartSeries(name, weeks.map { ConsistencyStats.metricAvg(state.data, type, it) }, color),
        )
    }
}
