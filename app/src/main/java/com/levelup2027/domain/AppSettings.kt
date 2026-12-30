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
    // Added with database version 2.
    val seededV2: Boolean = false,
    val progressionSuggestions: Boolean = true,
    val lastHealthSyncAt: Long? = null,
    val proteinMinG: Int = 90,
    val proteinMaxG: Int = 110,
    val surplusMinKcal: Int = 250,
    val surplusMaxKcal: Int = 350,
    /** Monthly reward budget; null until set. */
    val rewardBudget: Int? = null,
    // AI coach. API keys are never settings: they live only in the KeyVault.
    val coachProvider: String = "CLAUDE",
    val coachClaudeModel: String = "claude-opus-5-6",
    val coachOpenAiModel: String = "",
    val coachGoal: String = "",
    val coachEquipment: String = "",
    /** Providers for which the user has seen what is sent. */
    val coachPreviewSeen: Set<String> = emptySet(),
    /** "SYSTEM", "LIGHT" or "DARK". Anything else behaves as SYSTEM. */
    val themeMode: String = "SYSTEM",
    // What has already been celebrated; null means not recorded yet.
    val celebratedLevel: Int? = null,
    val celebratedBadges: Set<String>? = null,
    val celebratedDay: Long? = null,
    /** Records from before the last reset are not imported again. */
    val healthImportFromMs: Long? = null,
    // Highlighted on Today.
    val focusWeek: FocusGoal? = null,
    val focusMonth: FocusGoal? = null,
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
