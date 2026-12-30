package com.levelup2027.domain

/** How far back a Health Connect import reads, so that a long gap between opens is filled. */
object ImportWindow {
    private const val MIN_DAYS = 14L
    private const val MAX_DAYS = 60L
    private const val DAY_MS = 86_400_000L

    /** [lastSyncAt] and [now] are epoch milliseconds. Two extra days cover late-arriving records. */
    fun days(lastSyncAt: Long?, now: Long): Long =
        if (lastSyncAt == null) MIN_DAYS else ((now - lastSyncAt) / DAY_MS + 2).coerceIn(MIN_DAYS, MAX_DAYS)

    /**
     * The time of the last reset when it, not the window, limits the import. Records that
     * start before it are then left out. Null in the normal case.
     */
    fun resetCutoff(lastSyncAt: Long?, now: Long, resetAt: Long?): Long? =
        resetAt?.takeIf { it > windowStart(lastSyncAt, now) }

    /** Where reading starts: the window, but never before the last reset. Always before [now]. */
    fun start(lastSyncAt: Long?, now: Long, resetAt: Long?): Long =
        resetCutoff(lastSyncAt, now, resetAt)?.coerceAtMost(now - 1) ?: windowStart(lastSyncAt, now)

    private fun windowStart(lastSyncAt: Long?, now: Long): Long = now - days(lastSyncAt, now) * DAY_MS
}
