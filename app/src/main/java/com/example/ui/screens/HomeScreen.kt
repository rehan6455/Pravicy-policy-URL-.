package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ads.StartIoBannerAd
import com.example.data.model.DailySuggestion
import com.example.data.model.DifficultyLevel
import com.example.data.model.Exercise
import com.example.data.model.ExerciseCatalog
import com.example.data.model.UserProfile
import com.example.data.model.WorkoutLog
import com.example.ui.components.DifficultyBadge
import com.example.ui.components.DifficultySelectorBar
import com.example.ui.components.Exercise3DVisualizer
import com.example.ui.components.ExerciseWorkoutCard
import com.example.ui.components.LotusAccentPattern
import com.example.ui.theme.PeacockEmerald
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.SaffronBright
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.TempleGoldBright
import com.example.ui.viewmodel.UiState
import java.util.Locale

@Composable
fun HomeScreen(
    profileState: UiState<UserProfile>,
    logsState: UiState<List<WorkoutLog>>,
    selectedLevel: DifficultyLevel,
    todayMinutes: Float,
    suggestion: DailySuggestion,
    onSelectLevel: (DifficultyLevel) -> Unit,
    onStartWorkout: (Exercise, Int, DifficultyLevel) -> Unit,
    onOpenDetail: (Exercise) -> Unit,
    onOpenStats: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = (profileState as? UiState.Success)?.data
    val logs = (logsState as? UiState.Success)?.data ?: emptyList()
    val displayName = profile?.displayName ?: "Athlete"
    val goalMinutes = (profile?.dailyGoalMinutes ?: 20L).toInt().coerceAtLeast(5)
    val progressFraction = (todayMinutes / goalMinutes.toFloat()).coerceIn(0f, 1f)

    val featuredExercises = listOf(
        ExerciseCatalog.byId("dumbbell_curl"),
        ExerciseCatalog.byId("pushup_classic"),
        ExerciseCatalog.byId("dumbbell_press"),
        ExerciseCatalog.byId("surya_flow")
    )

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // 1. Namaste India Cultural Welcome Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_namaste_hero_1794936557655),
                    contentDescription = "Namaste India Fitness Pavilion",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    RoyalIndigo.copy(alpha = 0.88f),
                                    RoyalIndigo.copy(alpha = 0.45f)
                                )
                            )
                        )
                )
                LotusAccentPattern(modifier = Modifier.fillMaxSize())
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = SaffronBright.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "NAMASTE INDIA • FITNESSXSTRENG",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalIndigo,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Whatshot,
                                    contentDescription = "Streak",
                                    tint = TempleGoldBright,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${profile?.currentStreakDays ?: 0}d streak",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    Column {
                        Text(
                            text = "Namaste, $displayName!",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White
                        )
                        Text(
                            text = "Train with 3D posture guidance • 20s & 60s sets",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }

        // 2. Today's Progress & Quick UI Statistics Strip
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                onClick = onOpenStats,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_stats_summary_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                        CircularProgressIndicator(
                            progress = { 1f },
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            strokeWidth = 6.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                        CircularProgressIndicator(
                            progress = { progressFraction },
                            color = PeacockEmerald,
                            strokeWidth = 6.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                        Text(
                            text = "${(progressFraction * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Today's Goal Progress",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = String.format(
                                Locale.getDefault(),
                                "%.1f / %d min active today",
                                todayMinutes,
                                goalMinutes
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "${profile?.totalWorkouts ?: logs.size} workouts",
                                style = MaterialTheme.typography.labelSmall,
                                color = SaffronPrimary
                            )
                            Text(
                                text = "${profile?.totalCalories ?: logs.sumOf { it.caloriesBurned }} kcal total",
                                style = MaterialTheme.typography.labelSmall,
                                color = PeacockEmerald
                            )
                        }
                    }
                }
            }
        }

        // 3. Smart Daily Suggestion Card ("any suggestion your ad now")
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ),
                border = BorderStroke(1.dp, SaffronPrimary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = SaffronPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "TODAY'S SUGGESTION",
                                style = MaterialTheme.typography.labelSmall,
                                color = SaffronPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(onClick = { onOpenDetail(suggestion.exercise) }) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "Suggestion details",
                                tint = SaffronPrimary
                            )
                        }
                    }

                    Text(
                        text = suggestion.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = suggestion.reason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Mini live 3D preview inside suggestion
                    Exercise3DVisualizer(
                        animationType = suggestion.exercise.animationType,
                        difficulty = suggestion.suggestedLevel,
                        isPlaying = true,
                        showCameraControls = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(155.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = suggestion.exercise.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DifficultyBadge(level = suggestion.suggestedLevel)
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = SaffronPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${suggestion.exercise.estimatedCalories(suggestion.suggestedDurationSec, suggestion.suggestedLevel)} kcal",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onStartWorkout(
                                    suggestion.exercise,
                                    suggestion.suggestedDurationSec,
                                    suggestion.suggestedLevel
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary),
                            modifier = Modifier.testTag("start_suggested_workout")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("${suggestion.suggestedDurationSec}s Go")
                        }
                    }
                }
            }
        }

        // 3b. Start.io Inline Banner Ad (kept active alongside Wortise)
        item {
            StartIoBannerAd(modifier = Modifier.fillMaxWidth())
        }

        // 4. Difficulty Level Selector (Easy, Intermediate, Advance)
        item {
            Column {
                Text(
                    text = "Training Level",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Adjusts 3D animation tempo, target reps & calorie burn",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                DifficultySelectorBar(
                    selectedLevel = selectedLevel,
                    onSelectLevel = onSelectLevel
                )
            }
        }

        // 5. Featured 3D Dumbbell & Bodyweight Workouts
        item {
            Text(
                text = "Featured 3D Workouts (20s & 60s)",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        items(featuredExercises, key = { it.id }) { exercise ->
            ExerciseWorkoutCard(
                exercise = exercise,
                activeLevel = selectedLevel,
                onStartDuration = { sec -> onStartWorkout(exercise, sec, selectedLevel) },
                onOpenDetail = { onOpenDetail(exercise) }
            )
        }
    }
}
