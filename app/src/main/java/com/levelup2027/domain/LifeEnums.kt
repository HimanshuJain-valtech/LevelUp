package com.levelup2027.domain

import kotlinx.serialization.Serializable

@Serializable
enum class EventType { RACE_10K, OBSTACLE, OTHER }

@Serializable
enum class RunType { EASY, LONG, RECOVERY, RACE, OTHER }

@Serializable
enum class ExerciseUnit { REPS, SECONDS, METERS }

@Serializable
enum class RoutineSource { SEED, USER, AI }

@Serializable
enum class RoadmapArea { FITNESS, CAREER, PERSONAL, SOCIAL, CHALLENGE, REWARD }

@Serializable
enum class Period { WEEK, MONTH }

@Serializable
enum class ChallengeMetric { KEPT_DAYS, RUN_KM, STRENGTH_SESSIONS, HABIT_COUNT, CAREER_MIN, BOOKS, TRIPS, MANUAL }

@Serializable
enum class RewardRule { STREAK_WEEKS, LEVEL, MANUAL }

@Serializable
enum class ChoreArea { HOME, GROOMING }

@Serializable
enum class MealSlot { BREAKFAST, LUNCH, SNACK, DINNER, PRE, POST }

@Serializable
enum class ProjectStage { LEARN, EXPERIMENT, BUILD, PUBLISH, IMPROVE }

@Serializable
enum class ReminderKind { HABIT, BACKUP, REVIEW, CUSTOM }

@Serializable
enum class DataSource { MANUAL, HEALTH }

@Serializable
enum class MetricType { WEIGHT_KG, WAIST_CM }

@Serializable
enum class BookStatus { WANT, READING, DONE }

@Serializable
enum class TripStatus { IDEA, PLANNED, DONE }
