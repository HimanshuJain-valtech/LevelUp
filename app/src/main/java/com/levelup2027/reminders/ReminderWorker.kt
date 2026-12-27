package com.levelup2027.reminders

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkerParameters
import com.levelup2027.LevelUpApplication
import com.levelup2027.MainActivity
import com.levelup2027.R
import com.levelup2027.data.AppContainer
import com.levelup2027.data.Reminder
import com.levelup2027.domain.AppDay
import com.levelup2027.domain.BackupReminder
import com.levelup2027.domain.HabitStatus
import com.levelup2027.domain.ReminderKind
import com.levelup2027.domain.ReminderTimes
import java.time.LocalDateTime

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as LevelUpApplication).container
        val id = inputData.getString(KEY_ID) ?: return Result.success()
        // A deleted or switched-off reminder ends its chain here.
        val reminder = container.reminders().firstOrNull { it.id == id && it.enabled } ?: return Result.success()
        if (isWanted(container, reminder)) show(reminder)
        container.scheduler.schedule(reminder, ExistingWorkPolicy.APPEND_OR_REPLACE)
        return Result.success()
    }

    private suspend fun isWanted(container: AppContainer, reminder: Reminder): Boolean {
        val now = LocalDateTime.now()
        // The system may run a job late; never notify inside the quiet hours.
        if (ReminderTimes.isQuiet(now.hour * 60 + now.minute)) return false
        val settings = container.settings.current()
        val today = AppDay.today(now, settings.rolloverMin).toEpochDay()
        val habitId = reminder.habitId
        if (habitId != null) {
            val habit = container.db.planDao().allHabits().firstOrNull { it.id == habitId }
            if (habit == null || habit.status != HabitStatus.ACTIVE) return false
            if (container.db.logDao().log(today, habitId) != null) return false
        }
        if (reminder.kind == ReminderKind.BACKUP) {
            return BackupReminder.isDue(
                container.db.logDao().allLogs().minOfOrNull { it.date },
                settings.lastBackupAt,
                System.currentTimeMillis(),
                today,
            )
        }
        return true
    }

    private fun show(reminder: Reminder) {
        val context = applicationContext
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL,
                context.getString(R.string.reminders),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        // The lock screen shows only the generic version.
        val public = builder(context.getString(R.string.reminder_generic), open).build()
        val notification = builder(reminder.title.ifBlank { context.getString(R.string.reminder_generic) }, open)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setPublicVersion(public)
            .build()
        if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            manager.notify(reminder.id.hashCode(), notification)
        }
    }

    private fun builder(title: String, open: PendingIntent): Notification.Builder =
        Notification.Builder(applicationContext, CHANNEL)
            .setSmallIcon(R.drawable.ic_tab_today)
            .setContentTitle(title)
            .setContentIntent(open)
            .setAutoCancel(true)

    companion object {
        const val KEY_ID = "reminderId"
        private const val CHANNEL = "reminders"
    }
}
