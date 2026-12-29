package com.levelup2027.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.levelup2027.R
import com.levelup2027.domain.Bucket
import com.levelup2027.domain.Period
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToLong

/** One value per x label; null means there is no data there. */
data class ChartSeries(val label: String, val values: List<Double?>, val color: Color)

/** Weekday names for the days of a week, else the first day of each bucket. */
@Composable
fun bucketLabels(period: Period, buckets: List<Bucket>): List<String> {
    val locale = LocalLocale.current.platformLocale
    val format = DateTimeFormatter.ofPattern(if (period == Period.WEEK) "EEE" else "d MMM", locale)
    return buckets.map { LocalDate.ofEpochDay(it.from).format(format) }
}

/** Bars side by side per label, or on top of each other when [stacked]. They start at zero. */
@Composable
fun BarChart(
    title: String,
    unit: String,
    labels: List<String>,
    series: List<ChartSeries>,
    stacked: Boolean = false,
) {
    val top = labels.indices.maxOfOrNull { index ->
        val here = series.mapNotNull { it.values.getOrNull(index) }
        if (stacked) here.sum() else here.maxOrNull() ?: 0.0
    }?.takeIf { it > 0.0 } ?: 1.0

    ChartFrame(title, unit, labels, series, 0.0, top) {
        val slot = size.width / labels.size
        val width = if (stacked) slot * 0.6f else slot * 0.7f / series.size
        labels.indices.forEach { index ->
            var base = size.height
            series.forEachIndexed { number, one ->
                val value = one.values.getOrNull(index) ?: return@forEachIndexed
                val tall = (value / top).toFloat() * size.height
                val left = slot * index + if (stacked) slot * 0.2f else slot * 0.15f + width * number
                val floor = if (stacked) base else size.height
                drawRect(one.color, Offset(left, floor - tall), Size(width, tall))
                base -= tall
            }
        }
    }
}

/** A line that breaks where data is missing. The scale follows the values. */
@Composable
fun LineChart(title: String, unit: String, labels: List<String>, series: ChartSeries) {
    val values = series.values.filterNotNull()
    val low = (values.minOrNull() ?: 0.0) - 0.5
    val high = (values.maxOrNull() ?: 1.0) + 0.5

    ChartFrame(title, unit, labels, listOf(series), low, high) {
        val slot = size.width / labels.size
        var previous: Offset? = null
        series.values.forEachIndexed { index, value ->
            val point = value?.let {
                Offset(slot * (index + 0.5f), size.height * (1f - ((it - low) / (high - low)).toFloat()))
            }
            if (point != null) {
                drawCircle(series.color, radius = 4.dp.toPx(), center = point)
                previous?.let { drawLine(series.color, it, point, strokeWidth = 2.dp.toPx()) }
            }
            previous = point
        }
    }
}

@Composable
private fun ChartFrame(
    title: String,
    unit: String,
    labels: List<String>,
    series: List<ChartSeries>,
    low: Double,
    high: Double,
    draw: DrawScope.() -> Unit,
) {
    val locale = LocalLocale.current.platformLocale
    fun number(value: Double): String {
        val rounded = value.roundToLong()
        return if (rounded.toDouble() == value) rounded.toString() else "%.1f".format(locale, value)
    }
    val noData = stringResource(R.string.no_data)
    val summary = buildString {
        append(title).append(", ").append(unit).append(". ")
        labels.forEachIndexed { index, label ->
            append(label).append(": ")
            append(
                series.joinToString(", ") { one ->
                    val value = one.values.getOrNull(index)?.let { number(it) } ?: noData
                    if (series.size > 1) one.label + " " + value else value
                },
            )
            append(". ")
        }
    }
    val axis = MaterialTheme.colorScheme.outline
    val small = MaterialTheme.typography.bodySmall

    SectionCard {
        Text(title, style = MaterialTheme.typography.titleMedium)
        if (series.all { one -> one.values.all { it == null } }) {
            Text(noData)
            return@SectionCard
        }
        Column(
            modifier = Modifier.clearAndSetSemantics { contentDescription = summary },
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(stringResource(R.string.chart_top, number(high), unit), style = small)
            Canvas(modifier = Modifier.fillMaxWidth().height(140.dp)) {
                drawLine(axis, Offset(0f, 0f), Offset(0f, size.height), strokeWidth = 1.dp.toPx())
                drawLine(axis, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
                draw()
            }
            Text(stringResource(R.string.chart_bottom, number(low), unit), style = small)
            // Too many or too large labels would be cut off, so only the ends are named.
            if (labels.size <= 7 && LocalDensity.current.fontScale < 1.3f) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    labels.forEach {
                        Text(it, modifier = Modifier.weight(1f), style = small, textAlign = TextAlign.Center)
                    }
                }
            } else {
                Text(stringResource(R.string.chart_range, labels.first(), labels.last()), style = small)
            }
        }
        if (series.size > 1) {
            ButtonRow {
                series.forEach { one ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.size(12.dp).background(one.color))
                        val total = one.values.filterNotNull()
                        Text(
                            one.label + " " + if (total.isEmpty()) noData else number(total.sum()),
                            style = small,
                        )
                    }
                }
            }
        }
    }
}
