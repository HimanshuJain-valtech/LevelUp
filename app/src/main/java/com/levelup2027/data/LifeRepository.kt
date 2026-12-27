package com.levelup2027.data

import androidx.room.withTransaction
import com.levelup2027.domain.AppDay
import com.levelup2027.domain.AppSettings
import com.levelup2027.domain.BadgeRules
import com.levelup2027.domain.DataSource
import com.levelup2027.domain.MealSlot
import com.levelup2027.domain.MetricType
import com.levelup2027.domain.Snapshot
import java.time.LocalDateTime
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

/** Life, quest and body data. Plan-table edits are undoable; log-table writes are not. */
class LifeRepository(private val db: LevelUpDatabase, private val plans: PlanRepository) {
    private val dao = db.lifeDao()

    private val core = combine(plans.plan, db.logDao().logs(), db.logDao().days()) { plan, logs, days ->
        Snapshot(plan = plan, logs = logs, days = days)
    }

    private val training = combine(
        db.trainDao().runLogs(),
        db.trainDao().strengthSets(),
        dao.bodyMetrics(),
        dao.choreLogs(),
    ) { runs, sets, metrics, chores ->
        Snapshot(
            runs = runs.filter { !it.hidden },
            sets = sets,
            metrics = metrics.filter { !it.hidden },
            choreLogs = chores,
        )
    }

    private val records = combine(
        dao.books(),
        dao.trips(),
        dao.careerLogs(),
        dao.reviews(),
        dao.badges(),
    ) { books, trips, career, reviews, badges ->
        Snapshot(books = books, trips = trips, careerLogs = career, reviews = reviews, badges = badges)
    }

    val snapshot: Flow<Snapshot> = combine(core, training, records) { base, train, other ->
        base.copy(
            runs = train.runs,
            sets = train.sets,
            metrics = train.metrics,
            choreLogs = train.choreLogs,
            books = other.books,
            trips = other.trips,
            careerLogs = other.careerLogs,
            reviews = other.reviews,
            badges = other.badges,
        )
    }

    fun newId(): String = UUID.randomUUID().toString()

    // Plan tables.

    suspend fun saveRoadmap(item: RoadmapItem) = plans.edit("roadmap") { dao.putRoadmap(listOf(item)) }

    suspend fun deleteRoadmap(item: RoadmapItem) = plans.edit("delete roadmap") { dao.deleteRoadmap(listOf(item)) }

    suspend fun saveChallenge(item: Challenge) = plans.edit("challenge") { dao.putChallenges(listOf(item)) }

    suspend fun deleteChallenge(item: Challenge) =
        plans.edit("delete challenge") { dao.deleteChallenges(listOf(item)) }

    suspend fun saveReward(item: Reward) = plans.edit("reward") { dao.putRewards(listOf(item)) }

    suspend fun deleteReward(item: Reward) = plans.edit("delete reward") { dao.deleteRewards(listOf(item)) }

    suspend fun saveVision(item: VisionItem) = plans.edit("vision board") { dao.putVisionItems(listOf(item)) }

    suspend fun deleteVision(item: VisionItem) =
        plans.edit("delete vision item") { dao.deleteVisionItems(listOf(item)) }

    suspend fun saveChore(item: Chore) = plans.edit("chore") { dao.putChores(listOf(item)) }

    suspend fun deleteChore(item: Chore) = plans.edit("delete chore") { dao.deleteChores(listOf(item)) }

    /** An archived meal also leaves the week plan. */
    suspend fun saveMeal(item: Meal) = plans.edit("meal") { plan ->
        dao.putMeals(listOf(item))
        if (item.archived) dao.deleteMealPlan(plan.mealPlan.filter { it.mealId == item.id })
    }

    suspend fun setMealPlan(weekday: Int, slot: MealSlot, mealId: String?) = plans.edit("meal plan") { plan ->
        if (mealId == null) {
            dao.deleteMealPlan(plan.mealPlan.filter { it.weekday == weekday && it.slot == slot })
        } else {
            dao.putMealPlan(listOf(MealPlan(weekday, slot, mealId)))
        }
    }

    suspend fun saveProject(item: Project) = plans.edit("project") { dao.putProjects(listOf(item)) }

    suspend fun deleteProject(item: Project) = plans.edit("delete project") { dao.deleteProjects(listOf(item)) }

    // Log tables.

    suspend fun setChoreDone(date: Long, chore: Chore, done: Boolean) {
        val row = listOf(ChoreLog(date, chore.id, chore.title))
        if (done) dao.putChoreLogs(row) else dao.deleteChoreLogs(row)
    }

    suspend fun saveBook(item: Book) = dao.putBooks(listOf(item))

    suspend fun deleteBook(item: Book) = dao.deleteBooks(listOf(item))

    suspend fun saveTrip(item: Trip) = dao.putTrips(listOf(item))

    suspend fun deleteTrip(item: Trip) = dao.deleteTrips(listOf(item))

    suspend fun saveCareerLog(item: CareerLog) = dao.putCareerLogs(listOf(item))

    suspend fun deleteCareerLog(item: CareerLog) = dao.deleteCareerLogs(listOf(item))

    suspend fun saveReview(item: Review) = dao.putReviews(listOf(item))

    suspend fun addMetric(date: Long, type: MetricType, value: Double) =
        dao.putBodyMetrics(listOf(BodyMetric(newId(), date, type, value)))

    /** An imported value is only hidden, so it is not imported again. */
    suspend fun deleteMetric(metric: BodyMetric) {
        if (metric.source == DataSource.HEALTH) {
            dao.putBodyMetrics(listOf(metric.copy(hidden = true)))
        } else {
            dao.deleteBodyMetrics(listOf(metric))
        }
    }

    /** Adds the badges that are newly reached. Nothing is ever removed. */
    suspend fun awardBadges(settings: AppSettings) {
        val data = snapshot.first()
        val today = AppDay.today(LocalDateTime.now(), settings.rolloverMin).toEpochDay()
        val reached = BadgeRules.earned(data, today, settings.dailyCap)
        db.withTransaction {
            val have = dao.allBadges().map { it.badgeId }.toSet()
            val missing = reached.filter { it.id !in have }
            if (missing.isNotEmpty()) dao.putBadges(missing.map { BadgeEarned(it.id, today) })
        }
    }
}
