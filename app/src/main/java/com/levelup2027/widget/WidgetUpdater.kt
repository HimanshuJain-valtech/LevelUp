package com.levelup2027.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import com.levelup2027.MainActivity
import com.levelup2027.R
import com.levelup2027.data.AppContainer
import com.levelup2027.domain.FocusView
import com.levelup2027.domain.WidgetHabit
import com.levelup2027.domain.WidgetSummary
import com.levelup2027.ui.formatTime
import java.time.LocalDateTime
import kotlinx.coroutines.flow.first

/** What one widget size has room for. */
private data class WidgetShape(
    val size: SizeF,
    val wide: Boolean,
    val habitRows: Int,
    val nextRows: Int,
)

object WidgetUpdater {
    private val shapes = listOf(
        WidgetShape(SizeF(110f, 110f), wide = false, habitRows = 0, nextRows = 0),
        WidgetShape(SizeF(250f, 110f), wide = true, habitRows = 0, nextRows = 0),
        WidgetShape(SizeF(250f, 200f), wide = true, habitRows = 4, nextRows = 0),
        WidgetShape(SizeF(250f, 300f), wide = true, habitRows = 6, nextRows = 2),
        WidgetShape(SizeF(250f, 420f), wide = true, habitRows = 10, nextRows = 4),
    )

    suspend fun updateAll(context: Context, container: AppContainer) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, LevelUpWidget::class.java))
        if (ids.isEmpty()) return
        val settings = container.settings.current()
        // Until the first start has filled the database, the placeholder stays.
        if (!settings.seeded) return
        val summary = WidgetSummary.from(container.life.snapshot.first(), settings, LocalDateTime.now())
        manager.updateAppWidget(ids, RemoteViews(shapes.associate { it.size to build(context, summary, it) }))
    }

    private fun build(context: Context, summary: WidgetSummary, shape: WidgetShape): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_level_up)
        val level = summary.level
        views.setTextViewText(R.id.widget_level, context.getString(R.string.level_long, level.level))
        views.setTextViewText(R.id.widget_xp, context.getString(R.string.widget_xp, summary.dayXp, summary.cap))
        views.setProgressBar(R.id.widget_bar, BAR_MAX, (level.fraction * BAR_MAX).toInt(), false)
        views.setContentDescription(
            R.id.widget_bar,
            context.getString(R.string.widget_xp_bar, level.xpIntoLevel, level.xpNeededForNext),
        )
        views.setTextViewText(
            R.id.widget_quests,
            context.getString(R.string.widget_quests, summary.done, summary.habits.size),
        )
        views.setTextViewText(
            R.id.widget_week,
            context.getString(R.string.widget_week, goalText(context, summary.week)),
        )
        views.setTextViewText(
            R.id.widget_month,
            context.getString(R.string.widget_month, goalText(context, summary.month)),
        )
        views.setTextViewText(
            R.id.widget_streak,
            context.resources.getQuantityString(R.plurals.streak_weeks, summary.streakWeeks, summary.streakWeeks),
        )
        val wideOnly = if (shape.wide) View.VISIBLE else View.GONE
        views.setViewVisibility(R.id.widget_xp, wideOnly)
        views.setViewVisibility(R.id.widget_month, wideOnly)
        views.setViewVisibility(R.id.widget_streak, wideOnly)

        views.removeAllViews(R.id.widget_rows)
        if (shape.habitRows > 0) addHabits(context, views, summary.habits, shape.habitRows)
        if (shape.nextRows > 0 && summary.upcoming.isNotEmpty()) {
            views.addView(R.id.widget_rows, line(context, context.getString(R.string.widget_next)))
            summary.upcoming.take(shape.nextRows).forEach {
                val text = context.getString(R.string.widget_next_line, formatTime(it.startMin), it.title)
                views.addView(R.id.widget_rows, line(context, text))
            }
        }

        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        views.setOnClickPendingIntent(android.R.id.background, open)
        return views
    }

    private fun addHabits(context: Context, views: RemoteViews, habits: List<WidgetHabit>, max: Int) {
        habits.take(max).forEach { habit ->
            val row = RemoteViews(context.packageName, R.layout.widget_row)
            // A different shape as well as a description, so colour is never the only sign.
            row.setImageViewResource(
                R.id.widget_row_icon,
                if (habit.done) R.drawable.ic_check else R.drawable.ic_circle,
            )
            row.setContentDescription(
                R.id.widget_row_icon,
                context.getString(if (habit.done) R.string.done else R.string.widget_not_done),
            )
            row.setTextViewText(R.id.widget_row_text, habit.name)
            views.addView(R.id.widget_rows, row)
        }
        if (habits.size > max) {
            val text = context.getString(R.string.widget_more, habits.size - max)
            views.addView(R.id.widget_rows, line(context, text))
        }
    }

    private fun line(context: Context, text: String): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_line)
        views.setTextViewText(R.id.widget_line_text, text)
        return views
    }

    private fun goalText(context: Context, goal: FocusView?): String {
        if (goal == null) return context.getString(R.string.widget_set_goal)
        val value = goal.value
        val target = goal.target
        return when {
            goal.done -> context.getString(R.string.widget_goal_done, goal.title)
            value != null && target != null ->
                context.getString(R.string.widget_goal_progress, goal.title, value, target)
            else -> goal.title
        }
    }

    private const val BAR_MAX = 1000
}
