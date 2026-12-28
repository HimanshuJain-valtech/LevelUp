package com.levelup2027.ui.today

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.levelup2027.R
import com.levelup2027.domain.Category
import com.levelup2027.domain.HabitIds
import com.levelup2027.domain.Level
import com.levelup2027.domain.SleepXp
import com.levelup2027.domain.XpEngine
import com.levelup2027.ui.CategoryColors
import com.levelup2027.ui.CategoryStyle
import com.levelup2027.ui.ChunkyCard
import com.levelup2027.ui.OnReward
import com.levelup2027.ui.RewardYellow
import com.levelup2027.ui.TileGrid
import com.levelup2027.ui.TimeButton
import com.levelup2027.ui.habitIcon
import com.levelup2027.ui.motionEnabled

private fun Level.labelRes(): Int = when (this) {
    Level.MIN -> R.string.level_min
    Level.NORMAL -> R.string.level_normal
    Level.BONUS -> R.string.level_bonus
    Level.REST -> R.string.level_rest
}

private data class Tile(
    val habitId: String,
    val name: String,
    @DrawableRes val icon: Int,
    val style: CategoryStyle,
    val level: Level?,
    val xp: Int,
    val status: String,
    val enabled: Boolean,
    val onClick: () -> Unit,
    val onOptions: (() -> Unit)?,
)

/** The habit tiles, with sleep last, and the sheets they open. */
@Composable
fun HabitGrid(state: TodayState, onLevel: (HabitRow, Level) -> Unit, onSleep: (Int?, Int?) -> Unit) {
    var sheetHabit by rememberSaveable { mutableStateOf<String?>(null) }
    val tiles = state.rows.map { row ->
        habitTile(row, !state.isFuture, onLevel) { sheetHabit = row.habit.id }
    } + sleepTile(state) { sheetHabit = HabitIds.SLEEP }
    val fontScale = LocalDensity.current.fontScale

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        // 340dp of screen less the page padding.
        val columns = if (fontScale >= 1.3f || maxWidth < 308.dp) 1 else 2
        TileGrid(tiles, columns) { tile, modifier ->
            key(tile.habitId) { HabitTile(tile, state.date, modifier) }
        }
    }

    val open = sheetHabit ?: return
    val close = { sheetHabit = null }
    if (open == HabitIds.SLEEP) {
        Sheet(close) { SleepControls(state, onSleep) }
    } else {
        val row = state.rows.firstOrNull { it.habit.id == open } ?: return
        Sheet(close) {
            LevelChoices(row, enabled = !state.isFuture) { level ->
                onLevel(row, level)
                close()
            }
        }
    }
}

@Composable
private fun habitTile(
    row: HabitRow,
    enabled: Boolean,
    onLevel: (HabitRow, Level) -> Unit,
    onOptions: () -> Unit,
): Tile {
    val log = row.log
    val status = when {
        log == null -> stringResource(
            R.string.tile_tap,
            XpEngine.xpFor(XpEngine.defaultLevel(row.levels), row.habit.xpNormal),
        )
        log.level == Level.NORMAL -> stringResource(R.string.tile_done, log.xp)
        else -> stringResource(R.string.tile_done_level, log.xp, stringResource(log.level.labelRes()))
    }
    return Tile(
        habitId = row.habit.id,
        name = row.habit.name,
        icon = habitIcon(row.habit.id, row.habit.category),
        style = CategoryColors.of(row.habit.category),
        level = log?.level,
        xp = log?.xp ?: 0,
        status = status,
        enabled = enabled,
        onClick = { if (log == null) onLevel(row, XpEngine.defaultLevel(row.levels)) else onOptions() },
        onOptions = onOptions,
    )
}

@Composable
private fun sleepTile(state: TodayState, onOpen: () -> Unit): Tile {
    val log = state.sleepLog
    val bed = state.record?.bedMin
    val wake = state.record?.wakeMin
    val status = when {
        log != null -> stringResource(R.string.tile_done, log.xp)
        bed != null && wake != null -> {
            val duration = SleepXp.durationMin(bed, wake)
            stringResource(R.string.slept, duration / 60, duration % 60)
        }
        else -> stringResource(R.string.tile_sleep)
    }
    val category = state.sleepHabit?.category ?: Category.LIFE
    return Tile(
        habitId = HabitIds.SLEEP,
        name = state.sleepHabit?.name ?: stringResource(R.string.sleep),
        icon = habitIcon(HabitIds.SLEEP, category),
        style = CategoryColors.of(category),
        level = log?.level,
        xp = log?.xp ?: 0,
        status = status,
        enabled = !state.isFuture,
        onClick = onOpen,
        onOptions = null,
    )
}

@Composable
private fun HabitTile(tile: Tile, date: Long, modifier: Modifier) {
    val done = tile.level != null
    val colors = MaterialTheme.colorScheme
    val style = tile.style
    val content = if (done) style.onFill else colors.onSurface

    // A new log (not a change of day) gets a light buzz and a floating "+XP".
    var seen by remember(date) { mutableStateOf(tile.level) }
    val pop = remember(date) { Animatable(1f) }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(date, tile.level) {
        val logged = tile.level != null && tile.level != seen
        seen = tile.level
        if (logged) haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        if (logged && motionEnabled()) {
            pop.snapTo(0f)
            pop.animateTo(1f, tween(900))
        } else {
            pop.snapTo(1f)
        }
    }

    Box(modifier = modifier, propagateMinConstraints = true) {
        ChunkyCard(
            face = if (done) style.fill else colors.surface,
            edge = style.edge,
            contentColor = content,
            border = if (done) null else BorderStroke(2.dp, style.edge),
            enabled = tile.enabled,
            onClick = tile.onClick,
            modifier = Modifier.alpha(if (tile.enabled) 1f else 0.5f),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painterResource(tile.icon),
                        contentDescription = null,
                        tint = if (done) content else style.edge,
                        modifier = Modifier.size(32.dp),
                    )
                    if (done) Icon(painterResource(R.drawable.ic_check), contentDescription = null)
                    Spacer(Modifier.weight(1f))
                    val onOptions = tile.onOptions
                    if (onOptions != null) {
                        IconButton(onClick = onOptions) {
                            Icon(
                                painterResource(R.drawable.ic_options),
                                contentDescription = stringResource(R.string.tile_options, tile.name),
                            )
                        }
                    }
                }
                Text(tile.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    tile.status,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (done) content else colors.onSurfaceVariant,
                )
            }
        }
        if (pop.value < 1f) {
            Box(contentAlignment = Alignment.TopCenter) {
                Surface(
                    shape = CircleShape,
                    color = RewardYellow,
                    contentColor = OnReward,
                    modifier = Modifier.graphicsLayer {
                        translationY = -24.dp.toPx() * pop.value
                        alpha = 1f - pop.value * pop.value
                    },
                ) {
                    Text(
                        stringResource(R.string.xp_pop, tile.xp),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Sheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content,
        )
    }
}

/** Every allowed level with its description; the logged one is marked. */
@Composable
private fun LevelChoices(row: HabitRow, enabled: Boolean, onChoose: (Level) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val log = row.log
    Text(row.habit.name, style = MaterialTheme.typography.titleLarge)
    if (!enabled) Text(stringResource(R.string.future_no_log))
    row.levels.forEach { level ->
        val marked = log?.level == level
        val xp = log?.takeIf { marked }?.xp ?: XpEngine.xpFor(level, row.habit.xpNormal)
        val description = when (level) {
            Level.MIN -> row.habit.minText
            Level.NORMAL -> row.habit.normalText
            Level.BONUS -> row.habit.bonusText
            Level.REST -> stringResource(R.string.rest_description)
        }
        val face = if (marked) colors.primaryContainer else colors.surface
        ChunkyCard(
            face = face,
            edge = colors.outlineVariant,
            contentColor = if (marked) colors.onPrimaryContainer else colors.onSurface,
            border = BorderStroke(2.dp, if (marked) colors.primary else colors.outlineVariant),
            enabled = enabled,
            // Tapping the marked level again only closes the sheet; "Clear" removes it.
            onClick = { onChoose(level) },
            modifier = Modifier.fillMaxWidth().semantics { selected = marked },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.level_choice, stringResource(level.labelRes()), xp),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (description.isNotBlank()) Text(description)
                    if (marked) Text(stringResource(R.string.logged), style = MaterialTheme.typography.labelLarge)
                }
                if (marked) Icon(painterResource(R.drawable.ic_check), contentDescription = null)
            }
        }
    }
    if (log != null && enabled) {
        TextButton(onClick = { onChoose(log.level) }) { Text(stringResource(R.string.clear)) }
    }
}

@Composable
private fun SleepControls(state: TodayState, onChange: (Int?, Int?) -> Unit) {
    val bed = state.record?.bedMin
    val wake = state.record?.wakeMin
    val enabled = !state.isFuture
    Text(
        state.sleepHabit?.name ?: stringResource(R.string.sleep),
        style = MaterialTheme.typography.titleLarge,
    )
    if (!enabled) Text(stringResource(R.string.future_no_log))
    TimeButton(stringResource(R.string.bedtime), bed, 1380, enabled) { onChange(it, wake) }
    TimeButton(stringResource(R.string.wake_time), wake, state.settings.usualWakeMin, enabled) {
        onChange(bed, it)
    }
    if (bed != null && wake != null) {
        val duration = SleepXp.durationMin(bed, wake)
        Text(stringResource(R.string.slept, duration / 60, duration % 60))
        val log = state.sleepLog
        if (log != null) {
            Text(stringResource(R.string.sleep_earned, log.xp))
        } else if (state.sleepHabit != null) {
            Text(stringResource(R.string.sleep_kind))
        }
    }
    if (enabled && (bed != null || wake != null)) {
        TextButton(onClick = { onChange(null, null) }) { Text(stringResource(R.string.clear)) }
    }
}
