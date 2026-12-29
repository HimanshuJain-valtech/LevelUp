package com.levelup2027.ui.progress

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.levelup2027.R
import com.levelup2027.data.BodyMetric
import com.levelup2027.data.DayRecord
import com.levelup2027.domain.ActivityStats
import com.levelup2027.domain.Bucket
import com.levelup2027.domain.ConsistencyStats
import com.levelup2027.domain.DayMovement
import com.levelup2027.domain.Snapshot
import com.levelup2027.ui.ChunkyCard
import com.levelup2027.ui.TileGrid
import java.text.NumberFormat

/** [movement] types come from the live reading; the others from what the app has stored. */
internal enum class SyncedType(@StringRes val label: Int, @DrawableRes val icon: Int, val movement: Boolean) {
    STEPS(R.string.synced_steps, R.drawable.ic_run, true),
    DISTANCE(R.string.synced_distance, R.drawable.ic_map, true),
    WORKOUTS(R.string.synced_workouts, R.drawable.ic_dumbbell, true),
    ACTIVE(R.string.synced_active, R.drawable.ic_flame, true),
    SLEEP(R.string.sleep, R.drawable.ic_moon, false),
    WEIGHT(R.string.weight, R.drawable.ic_heart, false),
}

/** The data of one week or month. [nights] have both times; [weights] are visible weights. */
internal data class SyncedPeriod(
    val range: Bucket,
    val loading: Boolean,
    val steps: Map<Long, Long>,
    val distanceM: Map<Long, Long>,
    val movements: Map<Long, DayMovement>,
    val nights: List<DayRecord>,
    val weights: List<BodyMetric>,
)

private data class TileText(val value: String?, val detail: String? = null)

@Composable
internal fun wholeNumber(value: Long): String =
    NumberFormat.getIntegerInstance(LocalLocale.current.platformLocale).format(value)

@Composable
internal fun hoursMinutes(minutes: Long): String =
    stringResource(R.string.hours_minutes, (minutes / 60).toInt(), (minutes % 60).toInt())

@Composable
internal fun kilometres(meters: Long): String = stringResource(
    R.string.km_value,
    "%.1f".format(LocalLocale.current.platformLocale, meters / 1000.0),
)

@Composable
internal fun SyncedTiles(shown: SyncedPeriod, data: Snapshot, selected: SyncedType, onSelect: (SyncedType) -> Unit) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        // The same rule as the habit tiles.
        val columns = if (fontScale >= 1.3f || maxWidth < 308.dp) 1 else 2
        TileGrid(SyncedType.entries.toList(), columns) { type, modifier ->
            val text = if (shown.loading && type.movement) {
                TileText(stringResource(R.string.synced_reading))
            } else {
                tileText(type, shown, data)
            }
            SyncedTile(type, text, type == selected, modifier) { onSelect(type) }
        }
    }
}

@Composable
private fun tileText(type: SyncedType, shown: SyncedPeriod, data: Snapshot): TileText = when (type) {
    SyncedType.STEPS -> {
        val total = ActivityStats.total(shown.steps, shown.range)
        val average = ActivityStats.dailyAverage(shown.steps, shown.range)
        TileText(
            total?.let { wholeNumber(it) },
            average?.let { stringResource(R.string.synced_daily_average, wholeNumber(it)) },
        )
    }
    SyncedType.DISTANCE -> {
        val total = ActivityStats.total(shown.distanceM, shown.range)
        val average = ActivityStats.dailyAverage(shown.distanceM, shown.range)
        val daily = average?.let { stringResource(R.string.synced_daily_average, kilometres(it)) }
        TileText(
            total?.let { kilometres(it) },
            listOfNotNull(daily, stringResource(R.string.synced_all_movement)).joinToString("\n"),
        )
    }
    SyncedType.WORKOUTS -> TileText(
        ActivityStats.total(ActivityStats.workoutCounts(shown.movements), shown.range)?.let { wholeNumber(it) },
    )
    SyncedType.ACTIVE -> TileText(
        ActivityStats.total(ActivityStats.activeSeconds(shown.movements), shown.range)
            ?.let { hoursMinutes(it / 60) },
    )
    SyncedType.SLEEP -> TileText(
        ConsistencyStats.sleepAvgMin(data, shown.range)?.let { hoursMinutes(it.toLong()) },
        stringResource(R.string.synced_night_average),
    )
    SyncedType.WEIGHT -> TileText(
        shown.weights.sortedBy { it.date }.lastOrNull()?.let {
            stringResource(R.string.kg_value, "%.1f".format(LocalLocale.current.platformLocale, it.value))
        },
        stringResource(R.string.synced_latest),
    )
}

/** The selected tile has a thicker border and a tick, so colour is not the only signal. */
@Composable
private fun SyncedTile(type: SyncedType, text: TileText, chosen: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val edge = if (chosen) colors.primary else colors.outlineVariant
    ChunkyCard(
        face = colors.surface,
        edge = edge,
        contentColor = colors.onSurface,
        border = BorderStroke(if (chosen) 4.dp else 2.dp, edge),
        modifier = modifier,
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 96.dp)
                .semantics { selected = chosen }
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painterResource(type.icon),
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    stringResource(type.label),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                if (chosen) {
                    Icon(painterResource(R.drawable.ic_check), contentDescription = null, modifier = Modifier.size(20.dp))
                }
            }
            Text(text.value ?: stringResource(R.string.no_data), style = MaterialTheme.typography.headlineSmall)
            val detail = text.detail
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
        }
    }
}
