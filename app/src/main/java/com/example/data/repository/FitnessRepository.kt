package com.example.data.repository

import com.example.data.local.FitnessDao
import com.example.data.local.UserProfileEntity
import com.example.data.local.WorkoutLogEntity
import com.example.data.model.DifficultyLevel
import com.example.data.model.Exercise
import com.example.data.model.UserProfile
import com.example.data.model.WorkoutLog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FitnessRepository(
    private val dao: FitnessDao
) {
    fun observeUserProfile(): Flow<UserProfile> =
        dao.observeProfile().map { entity ->
            val p = entity ?: UserProfileEntity()
            UserProfile(
                displayName = p.displayName,
                preferredLevel = p.preferredLevel,
                dailyGoalMinutes = p.dailyGoalMinutes,
                totalWorkouts = p.totalWorkouts,
                totalSeconds = p.totalSeconds,
                totalCalories = p.totalCalories,
                currentStreakDays = p.currentStreakDays
            )
        }

    fun observeWorkoutLogs(): Flow<List<WorkoutLog>> =
        dao.observeWorkoutLogs().map { entities ->
            entities.map { entity ->
                WorkoutLog(
                    id = entity.id,
                    exerciseId = entity.exerciseId,
                    exerciseName = entity.exerciseName,
                    category = entity.category,
                    difficulty = entity.difficulty,
                    durationSeconds = entity.durationSeconds,
                    repsCompleted = entity.repsCompleted,
                    caloriesBurned = entity.caloriesBurned,
                    notes = entity.notes,
                    completedAtMillis = entity.completedAtMillis
                )
            }
        }

    suspend fun ensureUserProfile() {
        if (dao.getProfileOnce() == null) {
            dao.upsertProfile(UserProfileEntity())
        }
    }

    suspend fun updatePreferences(
        displayName: String,
        preferredLevel: DifficultyLevel,
        dailyGoalMinutes: Int
    ) {
        val current = dao.getProfileOnce() ?: UserProfileEntity()
        val safeName = displayName.trim().ifBlank { "Namaste Athlete" }.take(80)
        val safeGoal = dailyGoalMinutes.coerceIn(5, 180).toLong()
        dao.upsertProfile(
            current.copy(
                displayName = safeName,
                preferredLevel = preferredLevel.name,
                dailyGoalMinutes = safeGoal
            )
        )
    }

    suspend fun logWorkoutSession(
        exercise: Exercise,
        level: DifficultyLevel,
        durationSeconds: Int,
        repsCompleted: Int,
        caloriesBurned: Int,
        notes: String?
    ) {
        val safeDuration = durationSeconds.coerceIn(10, 3600).toLong()
        val safeReps = repsCompleted.coerceIn(0, 1000).toLong()
        val safeCalories = caloriesBurned.coerceIn(0, 2000).toLong()
        val safeNote = notes?.trim()?.take(200)?.takeIf { it.isNotEmpty() }

        dao.logSessionAndIncrementStats(
            WorkoutLogEntity(
                exerciseId = exercise.id,
                exerciseName = exercise.name.take(80),
                category = exercise.category.name,
                difficulty = level.name,
                durationSeconds = safeDuration,
                repsCompleted = safeReps,
                caloriesBurned = safeCalories,
                notes = safeNote,
                completedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteWorkoutLog(logId: Long) {
        dao.deleteWorkoutLogById(logId)
    }
}
