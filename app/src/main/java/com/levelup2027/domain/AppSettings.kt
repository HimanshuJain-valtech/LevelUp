package com.levelup2027.domain

import kotlinx.serialization.Serializable

@Serializable
data class AppSettings(
    val dailyCap: Int = 120,
    val rolloverMin: Int = 180,
    val sleepTargetMin: Int = 420,
    val usualWakeMin: Int = 390,
    val commuteMin: Int = 45,
    val lateSuggestions: Boolean = true,
    val dismissedSuggestions: Set<String> = emptySet(),
    val lastBackupAt: Long? = null,
    val seeded: Boolean = false,
)

object BackupReminder {
    const val DAYS = 30L
    private const val DAY_MS = 86_400_000L

    /** Due when there is data and nothing has been saved for [DAYS] days. */
    fun isDue(oldestLogDate: Long?, lastBackupAt: Long?, nowMillis: Long, today: Long): Boolean {
        if (oldestLogDate == null) return false
        return if (lastBackupAt == null) {
            today - oldestLogDate >= DAYS
        } else {
            nowMillis - lastBackupAt >= DAYS * DAY_MS
        }
    }
}
