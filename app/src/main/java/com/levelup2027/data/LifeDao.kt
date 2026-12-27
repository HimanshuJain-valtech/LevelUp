package com.levelup2027.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

// Plan tables are read together through PlanRepository.plan; log tables have their own flows.
@Dao
interface LifeDao {
    @Query("SELECT * FROM roadmap_item ORDER BY month, sort")
    suspend fun allRoadmap(): List<RoadmapItem>

    @Upsert
    suspend fun putRoadmap(items: List<RoadmapItem>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addRoadmap(items: List<RoadmapItem>)

    @Delete
    suspend fun deleteRoadmap(items: List<RoadmapItem>)

    @Query("DELETE FROM roadmap_item")
    suspend fun clearRoadmap()

    @Query("SELECT * FROM challenge ORDER BY start, title")
    suspend fun allChallenges(): List<Challenge>

    @Upsert
    suspend fun putChallenges(items: List<Challenge>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addChallenges(items: List<Challenge>)

    @Delete
    suspend fun deleteChallenges(items: List<Challenge>)

    @Query("DELETE FROM challenge")
    suspend fun clearChallenges()

    @Query("SELECT * FROM reward ORDER BY sort, title")
    suspend fun allRewards(): List<Reward>

    @Upsert
    suspend fun putRewards(items: List<Reward>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addRewards(items: List<Reward>)

    @Delete
    suspend fun deleteRewards(items: List<Reward>)

    @Query("DELETE FROM reward")
    suspend fun clearRewards()

    @Query("SELECT * FROM vision_item ORDER BY sort")
    suspend fun allVisionItems(): List<VisionItem>

    @Upsert
    suspend fun putVisionItems(items: List<VisionItem>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addVisionItems(items: List<VisionItem>)

    @Delete
    suspend fun deleteVisionItems(items: List<VisionItem>)

    @Query("DELETE FROM vision_item")
    suspend fun clearVisionItems()

    @Query("SELECT * FROM chore ORDER BY sort, title")
    suspend fun allChores(): List<Chore>

    @Upsert
    suspend fun putChores(items: List<Chore>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addChores(items: List<Chore>)

    @Delete
    suspend fun deleteChores(items: List<Chore>)

    @Query("DELETE FROM chore")
    suspend fun clearChores()

    @Query("SELECT * FROM meal ORDER BY sort, name")
    suspend fun allMeals(): List<Meal>

    @Upsert
    suspend fun putMeals(items: List<Meal>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addMeals(items: List<Meal>)

    @Delete
    suspend fun deleteMeals(items: List<Meal>)

    @Query("DELETE FROM meal")
    suspend fun clearMeals()

    @Query("SELECT * FROM meal_plan ORDER BY weekday, slot")
    suspend fun allMealPlan(): List<MealPlan>

    @Upsert
    suspend fun putMealPlan(items: List<MealPlan>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addMealPlan(items: List<MealPlan>)

    @Delete
    suspend fun deleteMealPlan(items: List<MealPlan>)

    @Query("DELETE FROM meal_plan")
    suspend fun clearMealPlan()

    @Query("SELECT * FROM project ORDER BY sort, title")
    suspend fun allProjects(): List<Project>

    @Upsert
    suspend fun putProjects(items: List<Project>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addProjects(items: List<Project>)

    @Delete
    suspend fun deleteProjects(items: List<Project>)

    @Query("DELETE FROM project")
    suspend fun clearProjects()

    @Query("SELECT * FROM reminder ORDER BY timeMin, title")
    suspend fun allReminders(): List<Reminder>

    @Upsert
    suspend fun putReminders(items: List<Reminder>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addReminders(items: List<Reminder>)

    @Delete
    suspend fun deleteReminders(items: List<Reminder>)

    @Query("DELETE FROM reminder")
    suspend fun clearReminders()

    @Query("SELECT * FROM body_metric")
    fun bodyMetrics(): Flow<List<BodyMetric>>

    @Query("SELECT * FROM body_metric ORDER BY date, id")
    suspend fun allBodyMetrics(): List<BodyMetric>

    @Upsert
    suspend fun putBodyMetrics(items: List<BodyMetric>)

    @Delete
    suspend fun deleteBodyMetrics(items: List<BodyMetric>)

    @Query("DELETE FROM body_metric")
    suspend fun clearBodyMetrics()

    @Query("SELECT * FROM chore_log")
    fun choreLogs(): Flow<List<ChoreLog>>

    @Query("SELECT * FROM chore_log ORDER BY date, choreId")
    suspend fun allChoreLogs(): List<ChoreLog>

    @Upsert
    suspend fun putChoreLogs(items: List<ChoreLog>)

    @Delete
    suspend fun deleteChoreLogs(items: List<ChoreLog>)

    @Query("DELETE FROM chore_log")
    suspend fun clearChoreLogs()

    @Query("SELECT * FROM book")
    fun books(): Flow<List<Book>>

    @Query("SELECT * FROM book ORDER BY title")
    suspend fun allBooks(): List<Book>

    @Upsert
    suspend fun putBooks(items: List<Book>)

    @Delete
    suspend fun deleteBooks(items: List<Book>)

    @Query("DELETE FROM book")
    suspend fun clearBooks()

    @Query("SELECT * FROM trip")
    fun trips(): Flow<List<Trip>>

    @Query("SELECT * FROM trip ORDER BY title")
    suspend fun allTrips(): List<Trip>

    @Upsert
    suspend fun putTrips(items: List<Trip>)

    @Delete
    suspend fun deleteTrips(items: List<Trip>)

    @Query("DELETE FROM trip")
    suspend fun clearTrips()

    @Query("SELECT * FROM career_log")
    fun careerLogs(): Flow<List<CareerLog>>

    @Query("SELECT * FROM career_log ORDER BY date")
    suspend fun allCareerLogs(): List<CareerLog>

    @Upsert
    suspend fun putCareerLogs(items: List<CareerLog>)

    @Delete
    suspend fun deleteCareerLogs(items: List<CareerLog>)

    @Query("DELETE FROM career_log")
    suspend fun clearCareerLogs()

    @Query("SELECT * FROM review")
    fun reviews(): Flow<List<Review>>

    @Query("SELECT * FROM review ORDER BY start")
    suspend fun allReviews(): List<Review>

    @Upsert
    suspend fun putReviews(items: List<Review>)

    @Delete
    suspend fun deleteReviews(items: List<Review>)

    @Query("DELETE FROM review")
    suspend fun clearReviews()

    @Query("SELECT * FROM badge_earned")
    fun badges(): Flow<List<BadgeEarned>>

    @Query("SELECT * FROM badge_earned ORDER BY date")
    suspend fun allBadges(): List<BadgeEarned>

    @Upsert
    suspend fun putBadges(items: List<BadgeEarned>)

    @Delete
    suspend fun deleteBadges(items: List<BadgeEarned>)

    @Query("DELETE FROM badge_earned")
    suspend fun clearBadges()
}
