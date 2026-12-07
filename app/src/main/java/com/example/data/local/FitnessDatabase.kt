package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import com.example.data.model.DifficultyLevel
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String = "Namaste Athlete",
    val preferredLevel: String = DifficultyLevel.INTERMEDIATE.name,
    val dailyGoalMinutes: Long = 20L,
    val totalWorkouts: Long = 0L,
    val totalSeconds: Long = 0L,
    val totalCalories: Long = 0L,
    val currentStreakDays: Long = 0L
)

@Entity(tableName = "workout_logs")
data class WorkoutLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val exerciseId: String,
    val exerciseName: String,
    val category: String,
    val difficulty: String,
    val durationSeconds: Long,
    val repsCompleted: Long,
    val caloriesBurned: Long,
    val notes: String? = null,
    val completedAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface FitnessDao {
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Query("SELECT * FROM workout_logs ORDER BY completedAtMillis DESC LIMIT 200")
    fun observeWorkoutLogs(): Flow<List<WorkoutLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutLog(log: WorkoutLogEntity)

    @Query("DELETE FROM workout_logs WHERE id = :logId")
    suspend fun deleteWorkoutLogById(logId: Long)

    @Transaction
    suspend fun logSessionAndIncrementStats(log: WorkoutLogEntity) {
        insertWorkoutLog(log)
        val current = getProfileOnce() ?: UserProfileEntity()
        val nextStreak = if (current.currentStreakDays <= 0L) 1L else current.currentStreakDays
        upsertProfile(
            current.copy(
                totalWorkouts = current.totalWorkouts + 1L,
                totalSeconds = current.totalSeconds + log.durationSeconds,
                totalCalories = current.totalCalories + log.caloriesBurned,
                currentStreakDays = nextStreak
            )
        )
    }
}

@Database(
    entities = [UserProfileEntity::class, WorkoutLogEntity::class],
    version = 1,
    exportSchema = false
)
abstract class FitnessDatabase : RoomDatabase() {
    abstract fun fitnessDao(): FitnessDao

    companion object {
        @Volatile
        private var INSTANCE: FitnessDatabase? = null

        fun getInstance(context: Context): FitnessDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FitnessDatabase::class.java,
                    "fitness_xstreng.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
