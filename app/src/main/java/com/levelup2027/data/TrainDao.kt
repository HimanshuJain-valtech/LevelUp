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
interface TrainDao {
    @Query("SELECT * FROM event ORDER BY sort, name")
    suspend fun allEvents(): List<Event>

    @Upsert
    suspend fun putEvents(items: List<Event>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addEvents(items: List<Event>)

    @Delete
    suspend fun deleteEvents(items: List<Event>)

    @Query("DELETE FROM event")
    suspend fun clearEvents()

    @Query("SELECT * FROM run_session ORDER BY date, id")
    suspend fun allSessions(): List<RunSession>

    @Upsert
    suspend fun putSessions(items: List<RunSession>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addSessions(items: List<RunSession>)

    @Delete
    suspend fun deleteSessions(items: List<RunSession>)

    @Query("DELETE FROM run_session")
    suspend fun clearSessions()

    @Query("SELECT * FROM training_block ORDER BY sort, id")
    suspend fun allTrainingBlocks(): List<TrainingBlock>

    @Upsert
    suspend fun putTrainingBlocks(items: List<TrainingBlock>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTrainingBlocks(items: List<TrainingBlock>)

    @Delete
    suspend fun deleteTrainingBlocks(items: List<TrainingBlock>)

    @Query("DELETE FROM training_block")
    suspend fun clearTrainingBlocks()

    @Query("SELECT * FROM exercise ORDER BY name")
    suspend fun allExercises(): List<Exercise>

    @Upsert
    suspend fun putExercises(items: List<Exercise>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addExercises(items: List<Exercise>)

    @Delete
    suspend fun deleteExercises(items: List<Exercise>)

    @Query("DELETE FROM exercise")
    suspend fun clearExercises()

    @Query("SELECT * FROM routine ORDER BY sort, name")
    suspend fun allRoutines(): List<Routine>

    @Upsert
    suspend fun putRoutines(items: List<Routine>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addRoutines(items: List<Routine>)

    @Delete
    suspend fun deleteRoutines(items: List<Routine>)

    @Query("DELETE FROM routine")
    suspend fun clearRoutines()

    @Query("SELECT * FROM routine_item ORDER BY routineId, sort")
    suspend fun allRoutineItems(): List<RoutineItem>

    @Upsert
    suspend fun putRoutineItems(items: List<RoutineItem>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addRoutineItems(items: List<RoutineItem>)

    @Delete
    suspend fun deleteRoutineItems(items: List<RoutineItem>)

    @Query("DELETE FROM routine_item")
    suspend fun clearRoutineItems()

    @Query("SELECT * FROM routine_day ORDER BY weekday, validFrom")
    suspend fun allRoutineDays(): List<RoutineDay>

    @Upsert
    suspend fun putRoutineDays(items: List<RoutineDay>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addRoutineDays(items: List<RoutineDay>)

    @Delete
    suspend fun deleteRoutineDays(items: List<RoutineDay>)

    @Query("DELETE FROM routine_day")
    suspend fun clearRoutineDays()

    @Query("SELECT * FROM run_log")
    fun runLogs(): Flow<List<RunLog>>

    @Query("SELECT * FROM run_log ORDER BY date, id")
    suspend fun allRunLogs(): List<RunLog>

    @Upsert
    suspend fun putRunLogs(items: List<RunLog>)

    @Delete
    suspend fun deleteRunLogs(items: List<RunLog>)

    @Query("DELETE FROM run_log")
    suspend fun clearRunLogs()

    @Query("SELECT * FROM strength_set")
    fun strengthSets(): Flow<List<StrengthSet>>

    @Query("SELECT * FROM strength_set ORDER BY date, exerciseId, setIndex")
    suspend fun allStrengthSets(): List<StrengthSet>

    @Upsert
    suspend fun putStrengthSets(items: List<StrengthSet>)

    @Delete
    suspend fun deleteStrengthSets(items: List<StrengthSet>)

    @Query("DELETE FROM strength_set")
    suspend fun clearStrengthSets()
}
