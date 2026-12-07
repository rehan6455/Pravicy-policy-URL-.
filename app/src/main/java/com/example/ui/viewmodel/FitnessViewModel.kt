package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.DailySuggestion
import com.example.data.model.DifficultyLevel
import com.example.data.model.Exercise
import com.example.data.model.ExerciseCatalog
import com.example.data.model.ExerciseCategory
import com.example.data.model.UserProfile
import com.example.data.model.WeeklyDayStat
import com.example.data.model.WorkoutLog
import com.example.data.repository.FitnessRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class PlayerUiState(
    val exercise: Exercise = ExerciseCatalog.all.first(),
    val level: DifficultyLevel = DifficultyLevel.INTERMEDIATE,
    val totalDurationSeconds: Int = 20,
    val remainingSeconds: Int = 20,
    val isRunning: Boolean = false,
    val isCompleted: Boolean = false,
    val isSaving: Boolean = false,
    val savedSuccess: Boolean = false,
    val saveError: String? = null
) {
    val elapsedSeconds: Int get() = (totalDurationSeconds - remainingSeconds).coerceAtLeast(0)
    val progress: Float
        get() = if (totalDurationSeconds > 0) {
            elapsedSeconds.toFloat() / totalDurationSeconds.toFloat()
        } else 0f

    val liveReps: Int
        get() = if (exercise.animationType.name == "PLANK") {
            if (elapsedSeconds > 0) 1 else 0
        } else {
            (elapsedSeconds / level.cycleSeconds).toInt()
        }

    val liveCalories: Int
        get() = ((exercise.caloriesPerMinute * (elapsedSeconds / 60f)) * level.calorieMultiplier)
            .toInt()
            .coerceAtLeast(if (elapsedSeconds >= 5) 1 else 0)
}

class FitnessViewModel(
    private val repository: FitnessRepository
) : ViewModel() {

    val profileState: StateFlow<UiState<UserProfile>> = repository.observeUserProfile()
        .map<UserProfile, UiState<UserProfile>> { UiState.Success(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Success(UserProfile())
        )

    val workoutLogsState: StateFlow<UiState<List<WorkoutLog>>> = repository.observeWorkoutLogs()
        .map<List<WorkoutLog>, UiState<List<WorkoutLog>>> { UiState.Success(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Success(emptyList())
        )

    private val _selectedLevel = MutableStateFlow(DifficultyLevel.INTERMEDIATE)
    val selectedLevel: StateFlow<DifficultyLevel> = _selectedLevel.asStateFlow()

    private val _selectedCategory = MutableStateFlow<ExerciseCategory?>(null)
    val selectedCategory: StateFlow<ExerciseCategory?> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _playerState = MutableStateFlow(PlayerUiState())
    val playerState: StateFlow<PlayerUiState> = _playerState.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val filteredExercises: StateFlow<List<Exercise>> = combine(
        _selectedCategory,
        _searchQuery
    ) { category, query ->
        ExerciseCatalog.all.filter { exercise ->
            val matchesCategory = category == null || exercise.category == category
            val trimmed = query.trim()
            val matchesQuery = trimmed.isEmpty() ||
                exercise.name.contains(trimmed, ignoreCase = true) ||
                exercise.culturalSubtitle.contains(trimmed, ignoreCase = true) ||
                exercise.primaryMuscles.any { it.contains(trimmed, ignoreCase = true) }
            matchesCategory && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ExerciseCatalog.all
    )

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureUserProfile()
        }
        viewModelScope.launch {
            profileState.collect { state ->
                if (state is UiState.Success) {
                    _selectedLevel.value = state.data.levelEnum()
                }
            }
        }
    }

    fun setDifficultyLevel(level: DifficultyLevel, persistToProfile: Boolean = true) {
        _selectedLevel.value = level
        if (persistToProfile) {
            val currentProfile = (profileState.value as? UiState.Success)?.data
            val name = currentProfile?.displayName ?: "Namaste Athlete"
            val goal = (currentProfile?.dailyGoalMinutes ?: 20L).toInt()
            viewModelScope.launch {
                repository.updatePreferences(name, level, goal)
            }
        }
    }

    fun setCategoryFilter(category: ExerciseCategory?) {
        _selectedCategory.value = category
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateProfileSettings(displayName: String, level: DifficultyLevel, dailyGoalMinutes: Int) {
        _selectedLevel.value = level
        viewModelScope.launch {
            repository.updatePreferences(
                displayName = displayName,
                preferredLevel = level,
                dailyGoalMinutes = dailyGoalMinutes
            )
            _statusMessage.value = "Namaste! Preferences saved."
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun prepareWorkout(exerciseId: String, durationSeconds: Int, level: DifficultyLevel) {
        timerJob?.cancel()
        val exercise = ExerciseCatalog.byId(exerciseId)
        val safeDuration = durationSeconds.coerceIn(10, 3600)
        _playerState.value = PlayerUiState(
            exercise = exercise,
            level = level,
            totalDurationSeconds = safeDuration,
            remainingSeconds = safeDuration,
            isRunning = false,
            isCompleted = false,
            isSaving = false,
            savedSuccess = false,
            saveError = null
        )
    }

    fun changePlayerDuration(durationSeconds: Int) {
        timerJob?.cancel()
        val safeDuration = durationSeconds.coerceIn(10, 3600)
        _playerState.update {
            it.copy(
                totalDurationSeconds = safeDuration,
                remainingSeconds = safeDuration,
                isRunning = false,
                isCompleted = false,
                savedSuccess = false,
                saveError = null
            )
        }
    }

    fun changePlayerLevel(level: DifficultyLevel) {
        _playerState.update { it.copy(level = level) }
    }

    fun togglePlayPause() {
        val current = _playerState.value
        if (current.isCompleted) {
            resetWorkout()
            startTimer()
            return
        }
        if (current.isRunning) {
            pauseTimer()
        } else {
            startTimer()
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        _playerState.update { it.copy(isRunning = true, isCompleted = false) }
        timerJob = viewModelScope.launch {
            while (_playerState.value.remainingSeconds > 0 && _playerState.value.isRunning) {
                delay(1000L)
                _playerState.update { state ->
                    val next = (state.remainingSeconds - 1).coerceAtLeast(0)
                    state.copy(
                        remainingSeconds = next,
                        isRunning = next > 0,
                        isCompleted = next == 0
                    )
                }
            }
        }
    }

    fun pauseTimer() {
        timerJob?.cancel()
        _playerState.update { it.copy(isRunning = false) }
    }

    fun resetWorkout() {
        timerJob?.cancel()
        _playerState.update {
            it.copy(
                remainingSeconds = it.totalDurationSeconds,
                isRunning = false,
                isCompleted = false,
                savedSuccess = false,
                saveError = null
            )
        }
    }

    fun completeEarlyAndShowSummary() {
        timerJob?.cancel()
        _playerState.update {
            it.copy(
                isRunning = false,
                isCompleted = true
            )
        }
    }

    fun saveCompletedWorkout(notes: String?) {
        val state = _playerState.value
        val activeDuration = if (state.elapsedSeconds >= 10) {
            state.elapsedSeconds
        } else {
            state.totalDurationSeconds
        }
        val reps = if (state.elapsedSeconds >= 10) {
            state.liveReps.coerceAtLeast(1)
        } else {
            state.exercise.estimatedReps(state.totalDurationSeconds, state.level)
        }
        val calories = if (state.elapsedSeconds >= 10) {
            state.liveCalories.coerceAtLeast(2)
        } else {
            state.exercise.estimatedCalories(state.totalDurationSeconds, state.level)
        }

        _playerState.update { it.copy(isSaving = true, saveError = null) }
        viewModelScope.launch {
            repository.logWorkoutSession(
                exercise = state.exercise,
                level = state.level,
                durationSeconds = activeDuration,
                repsCompleted = reps,
                caloriesBurned = calories,
                notes = notes
            )
            _playerState.update {
                it.copy(isSaving = false, savedSuccess = true, saveError = null)
            }
            _statusMessage.value = "Saved ${state.exercise.name} (${activeDuration}s)!"
        }
    }

    fun deleteLog(logId: Long) {
        viewModelScope.launch {
            repository.deleteWorkoutLog(logId)
        }
    }

    fun buildDailySuggestion(
        level: DifficultyLevel,
        logs: List<WorkoutLog>
    ): DailySuggestion {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val recentIds = logs.take(3).map { it.exerciseId }.toSet()

        return when {
            hour < 11 -> {
                val ex = if ("surya_flow" !in recentIds) {
                    ExerciseCatalog.byId("surya_flow")
                } else {
                    ExerciseCatalog.byId("dumbbell_curl")
                }
                DailySuggestion(
                    title = "Morning Prana & Strength Boost",
                    reason = "Start your day with mindful 3D posture alignment and energizing tempo.",
                    exercise = ex,
                    suggestedDurationSec = if (level == DifficultyLevel.EASY) 20 else 60,
                    suggestedLevel = level
                )
            }
            hour < 17 -> {
                val ex = if ("dumbbell_curl" !in recentIds) {
                    ExerciseCatalog.byId("dumbbell_curl")
                } else {
                    ExerciseCatalog.byId("pushup_classic")
                }
                DailySuggestion(
                    title = "Midday 20s / 60s Power Break",
                    reason = "Shake off desk fatigue with crisp dumbbell curls and upper-body drive.",
                    exercise = ex,
                    suggestedDurationSec = 20,
                    suggestedLevel = level
                )
            }
            else -> {
                val ex = when (level) {
                    DifficultyLevel.EASY -> ExerciseCatalog.byId("dumbbell_curl")
                    DifficultyLevel.INTERMEDIATE -> ExerciseCatalog.byId("pushup_classic")
                    DifficultyLevel.ADVANCE -> ExerciseCatalog.byId("pushup_diamond")
                }
                DailySuggestion(
                    title = "Evening Shakti Finisher",
                    reason = "Target peak strength and calorie burn matched to your ${level.displayName} tier.",
                    exercise = ex,
                    suggestedDurationSec = 60,
                    suggestedLevel = level
                )
            }
        }
    }

    fun computeWeeklyStats(logs: List<WorkoutLog>): List<WeeklyDayStat> {
        val cal = Calendar.getInstance()
        val daySlots = mutableListOf<Triple<Int, Int, String>>()
        for (offset in 6 downTo 0) {
            val slotCal = (cal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, -offset)
            }
            val label = slotCal.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.SHORT, Locale.getDefault()) ?: "D"
            daySlots.add(
                Triple(
                    slotCal.get(Calendar.YEAR),
                    slotCal.get(Calendar.DAY_OF_YEAR),
                    label.take(3)
                )
            )
        }

        val tempCal = Calendar.getInstance()
        val grouped = mutableMapOf<Pair<Int, Int>, Triple<Float, Int, Int>>()
        logs.forEach { log ->
            tempCal.time = Date(log.completedAtMillis)
            val key = tempCal.get(Calendar.YEAR) to tempCal.get(Calendar.DAY_OF_YEAR)
            val prev = grouped[key] ?: Triple(0f, 0, 0)
            grouped[key] = Triple(
                prev.first + (log.durationSeconds / 60f),
                prev.second + log.caloriesBurned.toInt(),
                prev.third + 1
            )
        }

        return daySlots.map { (year, day, label) ->
            val data = grouped[year to day] ?: Triple(0f, 0, 0)
            WeeklyDayStat(
                dayLabel = label,
                minutes = data.first,
                calories = data.second,
                sessions = data.third
            )
        }
    }

    fun todayActiveMinutes(logs: List<WorkoutLog>): Float {
        val todayCal = Calendar.getInstance()
        val todayYear = todayCal.get(Calendar.YEAR)
        val todayDay = todayCal.get(Calendar.DAY_OF_YEAR)
        val tempCal = Calendar.getInstance()
        val totalSec = logs.sumOf { log ->
            tempCal.time = Date(log.completedAtMillis)
            if (tempCal.get(Calendar.YEAR) == todayYear && tempCal.get(Calendar.DAY_OF_YEAR) == todayDay) {
                log.durationSeconds
            } else 0L
        }
        return totalSec / 60f
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}
