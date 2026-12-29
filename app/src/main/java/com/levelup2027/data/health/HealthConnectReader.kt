package com.levelup2027.data.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.levelup2027.domain.DayActivity
import com.levelup2027.domain.ImportedRun
import com.levelup2027.domain.ImportedSleep
import com.levelup2027.domain.ImportedWeight
import com.levelup2027.domain.Workout
import com.levelup2027.domain.WorkoutType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import kotlin.math.roundToInt
import kotlin.reflect.KClass

data class HealthData(
    val runs: List<ImportedRun>,
    val sleep: List<ImportedSleep>,
    val weights: List<ImportedWeight>,
)

/** Read-only access to Health Connect. Nothing is ever written to it. */
class HealthConnectReader(private val context: Context) {
    val stepsPermission: String = HealthPermission.getReadPermission(StepsRecord::class)
    val workoutPermission: String = HealthPermission.getReadPermission(ExerciseSessionRecord::class)

    val permissions: Set<String> = setOf(
        stepsPermission,
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(DistanceRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
    )

    fun isAvailable(): Boolean = HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE

    private fun client(): HealthConnectClient = HealthConnectClient.getOrCreate(context)

    suspend fun granted(): Set<String> = client().permissionController.getGrantedPermissions()

    /** Reads only the types that are allowed. */
    suspend fun read(from: Instant, to: Instant, granted: Set<String>): HealthData {
        val client = client()
        val range = TimeRangeFilter.between(from, to)
        fun allowed(type: KClass<out Record>) = HealthPermission.getReadPermission(type) in granted

        val runs = if (allowed(ExerciseSessionRecord::class) && allowed(DistanceRecord::class)) {
            readAll(client, ExerciseSessionRecord::class, range)
                .filter {
                    it.exerciseType == ExerciseSessionRecord.EXERCISE_TYPE_RUNNING ||
                        it.exerciseType == ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL
                }
                .map { session ->
                    val distance = client.aggregate(
                        AggregateRequest(
                            metrics = setOf(DistanceRecord.DISTANCE_TOTAL),
                            timeRangeFilter = TimeRangeFilter.between(session.startTime, session.endTime),
                            dataOriginFilter = setOf(session.metadata.dataOrigin),
                        ),
                    )[DistanceRecord.DISTANCE_TOTAL]
                    ImportedRun(
                        externalId = session.metadata.id,
                        date = local(session.startTime, session.startZoneOffset).toLocalDate().toEpochDay(),
                        distanceM = (distance?.inMeters ?: 0.0).roundToInt().coerceIn(0, 500_000),
                        durationSec = (session.endTime.epochSecond - session.startTime.epochSecond)
                            .coerceIn(0L, 172_800L).toInt(),
                        startMs = session.startTime.toEpochMilli(),
                        endMs = session.endTime.toEpochMilli(),
                    )
                }
        } else {
            emptyList()
        }

        val sleep = if (allowed(SleepSessionRecord::class)) {
            readAll(client, SleepSessionRecord::class, range).map {
                val bed = local(it.startTime, it.startZoneOffset)
                val wake = local(it.endTime, it.endZoneOffset)
                ImportedSleep(
                    externalId = it.metadata.id,
                    wakeDate = wake.toLocalDate().toEpochDay(),
                    bedMin = bed.hour * 60 + bed.minute,
                    wakeMin = wake.hour * 60 + wake.minute,
                    durationMin = ((it.endTime.epochSecond - it.startTime.epochSecond) / 60).toInt(),
                )
            }
        } else {
            emptyList()
        }

        val weights = if (allowed(WeightRecord::class)) {
            readAll(client, WeightRecord::class, range).map {
                ImportedWeight(
                    externalId = it.metadata.id,
                    date = local(it.time, it.zoneOffset).toLocalDate().toEpochDay(),
                    kg = it.weight.inKilograms,
                )
            }
        } else {
            emptyList()
        }
        return HealthData(runs, sleep, weights)
    }

    /** One local day, for display only; nothing from here is stored. */
    suspend fun readDay(date: Long, granted: Set<String>): DayActivity {
        val client = client()
        val zone = ZoneId.systemDefault()
        val day = LocalDate.ofEpochDay(date)
        val range = TimeRangeFilter.between(
            day.atStartOfDay(zone).toInstant(),
            day.plusDays(1).atStartOfDay(zone).toInstant(),
        )

        val steps = if (stepsPermission in granted) {
            client.aggregate(
                AggregateRequest(metrics = setOf(StepsRecord.COUNT_TOTAL), timeRangeFilter = range),
            )[StepsRecord.COUNT_TOTAL]
        } else {
            null
        }

        val distanceAllowed = HealthPermission.getReadPermission(DistanceRecord::class) in granted
        val workouts = if (workoutPermission in granted) {
            readAll(client, ExerciseSessionRecord::class, range).map { session ->
                val distance = if (distanceAllowed) {
                    client.aggregate(
                        AggregateRequest(
                            metrics = setOf(DistanceRecord.DISTANCE_TOTAL),
                            timeRangeFilter = TimeRangeFilter.between(session.startTime, session.endTime),
                            dataOriginFilter = setOf(session.metadata.dataOrigin),
                        ),
                    )[DistanceRecord.DISTANCE_TOTAL]
                } else {
                    null
                }
                Workout(
                    externalId = session.metadata.id,
                    type = workoutType(session.exerciseType),
                    title = session.title?.takeIf { it.isNotBlank() },
                    startMs = session.startTime.toEpochMilli(),
                    endMs = session.endTime.toEpochMilli(),
                    durationSec = (session.endTime.epochSecond - session.startTime.epochSecond)
                        .coerceIn(0L, 172_800L).toInt(),
                    distanceM = distance?.inMeters?.roundToInt()?.takeIf { it > 0 },
                    source = session.metadata.dataOrigin.packageName,
                )
            }
        } else {
            emptyList()
        }
        return DayActivity(steps, workouts)
    }

    private fun workoutType(exerciseType: Int): WorkoutType = when (exerciseType) {
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL,
        -> WorkoutType.RUN
        ExerciseSessionRecord.EXERCISE_TYPE_WALKING,
        ExerciseSessionRecord.EXERCISE_TYPE_HIKING,
        -> WorkoutType.WALK
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING,
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY,
        -> WorkoutType.RIDE
        ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING,
        ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING,
        ExerciseSessionRecord.EXERCISE_TYPE_CALISTHENICS,
        -> WorkoutType.STRENGTH
        ExerciseSessionRecord.EXERCISE_TYPE_YOGA -> WorkoutType.YOGA
        else -> WorkoutType.OTHER
    }

    private suspend fun <T : Record> readAll(
        client: HealthConnectClient,
        type: KClass<T>,
        range: TimeRangeFilter,
    ): List<T> {
        val records = mutableListOf<T>()
        var token: String? = null
        do {
            val response = client.readRecords(
                ReadRecordsRequest(recordType = type, timeRangeFilter = range, pageToken = token),
            )
            records += response.records
            token = response.pageToken
        } while (!token.isNullOrEmpty())
        return records
    }

    /** The record's own time zone where it has one, so travel does not move a night's sleep. */
    private fun local(time: Instant, offset: ZoneOffset?): ZonedDateTime =
        time.atZone(offset ?: ZoneId.systemDefault())
}
