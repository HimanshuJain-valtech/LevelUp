package com.levelup2027.reminders

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.levelup2027.data.Reminder
import com.levelup2027.domain.ReminderTimes
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/** One pending one-shot job per enabled reminder. Delivery time is inexact by design. */
class ReminderScheduler(private val context: Context) {
    /**
     * [policy] KEEP leaves a waiting job alone, REPLACE applies an edit, and
     * APPEND_OR_REPLACE is for a job booking its own successor.
     */
    fun sync(reminders: List<Reminder>, policy: ExistingWorkPolicy) {
        reminders.forEach { schedule(it, policy) }
    }

    fun schedule(reminder: Reminder, policy: ExistingWorkPolicy) {
        val manager = WorkManager.getInstance(context)
        val name = "reminder-" + reminder.id
        val now = LocalDateTime.now()
        val next = if (reminder.enabled) ReminderTimes.next(now, reminder.timeMin, reminder.daysMask) else null
        if (next == null) {
            manager.cancelUniqueWork(name)
            return
        }
        val zone = ZoneId.systemDefault()
        val delay = Duration.between(now.atZone(zone), next.atZone(zone)).toMillis().coerceAtLeast(0L)
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(ReminderWorker.KEY_ID to reminder.id))
            .build()
        manager.enqueueUniqueWork(name, policy, request)
    }
}
