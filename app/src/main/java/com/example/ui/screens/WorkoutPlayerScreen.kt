package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DifficultyLevel
import com.example.ui.components.DifficultySelectorBar
import com.example.ui.components.Exercise3DVisualizer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PeacockEmerald
import com.example.ui.theme.SaffronPrimary
import com.example.ui.viewmodel.PlayerUiState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutPlayerScreen(
    playerState: PlayerUiState,
    onBack: () -> Unit,
    onChangeDuration: (Int) -> Unit,
    onChangeLevel: (DifficultyLevel) -> Unit,
    onTogglePlayPause: () -> Unit,
    onReset: () -> Unit,
    onFinishEarly: () -> Unit,
    onSaveWorkout: (String?) -> Unit
) {
    var isUpPhase by remember { mutableStateOf(true) }
    var noteText by remember { mutableStateOf("") }

    val durationOptions = listOf(20, 30, 45, 60)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = playerState.exercise.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${playerState.level.displayName} • ${playerState.totalDurationSeconds}s 3D Session",
                            style = MaterialTheme.typography.labelMedium,
                            color = SaffronPrimary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("player_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Live Interactive 3D Body Animator
            Exercise3DVisualizer(
                animationType = playerState.exercise.animationType,
                difficulty = playerState.level,
                isPlaying = playerState.isRunning,
                showCameraControls = true,
                onPhaseUpChanged = { up -> isUpPhase = up },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(275.dp)
            )

            // 2. Live Rep Phase Cue
            Surface(
                color = if (playerState.isRunning) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (playerState.isRunning) {
                        if (isUpPhase) playerState.exercise.phaseUpCue else playerState.exercise.phaseDownCue
                    } else {
                        "Tap Play to start ${playerState.totalDurationSeconds}s 3D workout"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (playerState.isRunning) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }

            // 3. Duration Pills (20s, 30s, 45s, 60s)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                durationOptions.forEach { sec ->
                    val selected = playerState.totalDurationSeconds == sec
                    FilterChip(
                        selected = selected,
                        onClick = { onChangeDuration(sec) },
                        label = {
                            Text(
                                text = "${sec}s",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SaffronPrimary,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("duration_pill_${sec}s")
                    )
                }
            }

            // 4. Difficulty Level Switcher (Easy / Intermediate / Advance)
            DifficultySelectorBar(
                selectedLevel = playerState.level,
                onSelectLevel = onChangeLevel
            )

            // 5. Circular Timer + Live Reps & Calories Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(96.dp)) {
                        CircularProgressIndicator(
                            progress = { 1f },
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            strokeWidth = 8.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                        CircularProgressIndicator(
                            progress = {
                                if (playerState.totalDurationSeconds > 0) {
                                    playerState.remainingSeconds.toFloat() / playerState.totalDurationSeconds.toFloat()
                                } else 0f
                            },
                            color = SaffronPrimary,
                            strokeWidth = 8.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                        Text(
                            text = String.format(Locale.getDefault(), "%02ds", playerState.remainingSeconds),
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("player_timer_text")
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${playerState.liveReps}",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = PeacockEmerald
                        )
                        Text(
                            text = "Live Reps",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Goal: ${playerState.exercise.estimatedReps(playerState.totalDurationSeconds, playerState.level)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${playerState.liveCalories}",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = SaffronPrimary
                        )
                        Text(
                            text = "kcal Burn",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = playerState.level.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 6. Player Controls
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onReset,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("player_reset_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Reset Timer")
                }

                Button(
                    onClick = onTogglePlayPause,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (playerState.isRunning) PeacockEmerald else SaffronPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("player_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (playerState.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            playerState.isCompleted -> "Restart Set"
                            playerState.isRunning -> "Pause"
                            else -> "Start ${playerState.totalDurationSeconds}s"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onFinishEarly,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.2.dp, PeacockEmerald),
                    modifier = Modifier
                        .height(56.dp)
                        .testTag("player_complete_button")
                ) {
                    Icon(Icons.Filled.Check, contentDescription = "Complete & Log", tint = PeacockEmerald)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (playerState.isCompleted && !playerState.savedSuccess) {
        val loggedSec = if (playerState.elapsedSeconds >= 10) playerState.elapsedSeconds else playerState.totalDurationSeconds
        val loggedReps = if (playerState.elapsedSeconds >= 10) {
            playerState.liveReps.coerceAtLeast(1)
        } else {
            playerState.exercise.estimatedReps(playerState.totalDurationSeconds, playerState.level)
        }
        val loggedCals = if (playerState.elapsedSeconds >= 10) {
            playerState.liveCalories.coerceAtLeast(2)
        } else {
            playerState.exercise.estimatedCalories(playerState.totalDurationSeconds, playerState.level)
        }

        AlertDialog(
            onDismissRequest = { if (!playerState.isSaving) onReset() },
            title = {
                Text(
                    text = "Shabash! Set Complete",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${playerState.exercise.name} (${playerState.level.displayName})",
                        style = MaterialTheme.typography.titleMedium,
                        color = SaffronPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Duration: ${loggedSec}s  •  Reps: $loggedReps  •  Burn: $loggedCals kcal",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { if (it.length <= 200) noteText = it },
                        label = { Text("Session note (optional)") },
                        placeholder = { Text("Felt strong on 60s dumbbell set!") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (playerState.saveError != null) {
                        Text(
                            text = playerState.saveError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { onSaveWorkout(noteText) },
                    enabled = !playerState.isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary),
                    modifier = Modifier.testTag("save_workout_log_button")
                ) {
                    if (playerState.isSaving) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text("Save Workout & Stats")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onReset,
                    enabled = !playerState.isSaving
                ) {
                    Text("Repeat")
                }
            }
        )
    }
}
