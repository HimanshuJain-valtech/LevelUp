package com.levelup2027.domain

import com.levelup2027.data.BadgeEarned
import com.levelup2027.data.BodyMetric
import com.levelup2027.data.Book
import com.levelup2027.data.CareerLog
import com.levelup2027.data.Chore
import com.levelup2027.data.ChoreLog
import com.levelup2027.data.DayRecord
import com.levelup2027.data.HabitLog
import com.levelup2027.data.PlanData
import com.levelup2027.data.Review
import com.levelup2027.data.RunLog
import com.levelup2027.data.StrengthSet
import com.levelup2027.data.Trip
import java.time.LocalDate

/** The plan and all logs at one moment. Hidden imported rows are already left out. */
data class Snapshot(
    val plan: PlanData = PlanData(),
    val logs: List<HabitLog> = emptyList(),
    val days: List<DayRecord> = emptyList(),
    val runs: List<RunLog> = emptyList(),
    val sets: List<StrengthSet> = emptyList(),
    val metrics: List<BodyMetric> = emptyList(),
    val choreLogs: List<ChoreLog> = emptyList(),
    val books: List<Book> = emptyList(),
    val trips: List<Trip> = emptyList(),
    val careerLogs: List<CareerLog> = emptyList(),
    val reviews: List<Review> = emptyList(),
    val badges: List<BadgeEarned> = emptyList(),
)

/** [Chore.daysMask] bit 0 is Monday. */
fun Chore.isDueOn(date: Long): Boolean =
    active && daysMask and (1 shl (LocalDate.ofEpochDay(date).dayOfWeek.value - 1)) != 0
