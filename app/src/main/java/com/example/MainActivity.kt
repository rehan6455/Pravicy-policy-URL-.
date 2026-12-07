package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ads.StartIoAdManager
import com.example.ads.WortiseAdManager
import com.example.ads.WortiseBannerAd
import com.example.network.NetworkAccessMonitor
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.FitnessDatabase
import com.example.data.model.DifficultyLevel
import com.example.data.model.ExerciseCatalog
import com.example.data.repository.FitnessRepository
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NetworkGateScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.screens.WorkoutDetailScreen
import com.example.ui.screens.WorkoutLibraryScreen
import com.example.ui.screens.WorkoutPlayerScreen
import com.example.ui.theme.FitnessAppTheme
import com.example.ui.theme.SaffronPrimary
import com.example.ui.viewmodel.FitnessViewModel
import com.example.ui.viewmodel.UiState

const val ROUTE_HOME = "home"
const val ROUTE_WORKOUTS = "workouts"
const val ROUTE_STATS = "stats"
const val ROUTE_PROFILE = "profile"
const val ROUTE_DETAIL = "detail/{exerciseId}"
const val ROUTE_PLAYER = "player/{exerciseId}/{durationSec}/{level}"

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FitnessAppTheme {
                NetworkEntryGate()
            }
        }
    }
}

@Composable
private fun NetworkEntryGate() {
    val context = LocalContext.current
    val liveStatus by NetworkAccessMonitor.observeNetworkStatus(context)
        .collectAsStateWithLifecycle(initialValue = NetworkAccessMonitor.currentStatus(context))
    var manualCheckStatus by remember { mutableStateOf<com.example.network.NetworkStatus?>(null) }

    val effectiveStatus = manualCheckStatus ?: liveStatus

    LaunchedEffect(liveStatus) {
        manualCheckStatus = null
    }

    LaunchedEffect(effectiveStatus.isConnected) {
        if (effectiveStatus.isConnected) {
            StartIoAdManager.ensureInitialized(context)
            StartIoAdManager.preloadInterstitial(context)
            WortiseAdManager.ensureInitialized(context)
        }
    }

    if (effectiveStatus.isConnected) {
        FitnessAppShell()
    } else {
        NetworkGateScreen(
            networkStatus = effectiveStatus,
            onAllowNetworkSettings = { NetworkAccessMonitor.openNetworkSettings(context) },
            onRetryConnection = {
                manualCheckStatus = NetworkAccessMonitor.currentStatus(context)
            }
        )
    }
}

@Composable
private fun FitnessAppShell() {
    val viewModel: FitnessViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = FitnessDatabase.getInstance(app)
                FitnessViewModel(repository = FitnessRepository(db.fitnessDao()))
            }
        }
    )

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        StartIoAdManager.preloadInterstitial(context)
    }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val logsState by viewModel.workoutLogsState.collectAsStateWithLifecycle()
    val selectedLevel by viewModel.selectedLevel.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val filteredExercises by viewModel.filteredExercises.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route
    val showTopLevelNav = currentRoute in setOf(ROUTE_HOME, ROUTE_WORKOUTS, ROUTE_STATS, ROUTE_PROFILE)

    val tabs = listOf(
        NavTab(ROUTE_HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
        NavTab(ROUTE_WORKOUTS, "3D Studio", Icons.Filled.FitnessCenter, Icons.Outlined.FitnessCenter),
        NavTab(ROUTE_STATS, "Stats", Icons.Filled.BarChart, Icons.Outlined.BarChart),
        NavTab(ROUTE_PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
    )

    val logs = (logsState as? UiState.Success)?.data ?: emptyList()
    val todayMinutes = remember(logs) { viewModel.todayActiveMinutes(logs) }
    val weeklyStats = remember(logs) { viewModel.computeWeeklyStats(logs) }
    val suggestion = remember(selectedLevel, logs) {
        viewModel.buildDailySuggestion(selectedLevel, logs)
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun startWorkout(exerciseId: String, durationSec: Int, level: DifficultyLevel) {
        StartIoAdManager.preloadInterstitial(context)
        viewModel.prepareWorkout(exerciseId, durationSec, level)
        navController.navigate("player/$exerciseId/$durationSec/${level.name}")
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showTopLevelNav) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        WortiseBannerAd(modifier = Modifier.fillMaxWidth())
                        if (!useRail) {
                            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                                tabs.forEach { tab ->
                                    val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = SaffronPrimary,
                                            selectedTextColor = SaffronPrimary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                        ),
                                        modifier = Modifier.testTag("nav_tab_${tab.route}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelNav && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier.weight(1f)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME,
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxSize()
                    ) {
                        composable(ROUTE_HOME) {
                            HomeScreen(
                                profileState = profileState,
                                logsState = logsState,
                                selectedLevel = selectedLevel,
                                todayMinutes = todayMinutes,
                                suggestion = suggestion,
                                onSelectLevel = { viewModel.setDifficultyLevel(it) },
                                onStartWorkout = { ex, sec, lvl -> startWorkout(ex.id, sec, lvl) },
                                onOpenDetail = { ex -> navController.navigate("detail/${ex.id}") },
                                onOpenStats = { navigateToTab(ROUTE_STATS) }
                            )
                        }

                        composable(ROUTE_WORKOUTS) {
                            WorkoutLibraryScreen(
                                exercises = filteredExercises,
                                selectedLevel = selectedLevel,
                                selectedCategory = selectedCategory,
                                searchQuery = searchQuery,
                                onSelectLevel = { viewModel.setDifficultyLevel(it) },
                                onSelectCategory = { viewModel.setCategoryFilter(it) },
                                onSearchQueryChange = { viewModel.setSearchQuery(it) },
                                onStartWorkout = { ex, sec, lvl -> startWorkout(ex.id, sec, lvl) },
                                onOpenDetail = { ex -> navController.navigate("detail/${ex.id}") }
                            )
                        }

                        composable(ROUTE_STATS) {
                            StatisticsScreen(
                                profileState = profileState,
                                logsState = logsState,
                                weeklyStats = weeklyStats,
                                onDeleteLog = { viewModel.deleteLog(it) }
                            )
                        }

                        composable(ROUTE_PROFILE) {
                            ProfileScreen(
                                profileState = profileState,
                                onSavePreferences = { name, level, goal ->
                                    viewModel.updateProfileSettings(name, level, goal)
                                }
                            )
                        }

                        composable(
                            route = ROUTE_DETAIL,
                            arguments = listOf(navArgument("exerciseId") { type = NavType.StringType })
                        ) { entry ->
                            val exerciseId = entry.arguments?.getString("exerciseId") ?: "dumbbell_curl"
                            val exercise = ExerciseCatalog.byId(exerciseId)
                            LaunchedEffect(exerciseId) {
                                StartIoAdManager.preloadInterstitial(context)
                            }
                            WorkoutDetailScreen(
                                exercise = exercise,
                                selectedLevel = selectedLevel,
                                onSelectLevel = { viewModel.setDifficultyLevel(it) },
                                onBack = { navController.popBackStack() },
                                onStartWorkout = { sec, lvl -> startWorkout(exercise.id, sec, lvl) }
                            )
                        }

                        composable(
                            route = ROUTE_PLAYER,
                            arguments = listOf(
                                navArgument("exerciseId") { type = NavType.StringType },
                                navArgument("durationSec") { type = NavType.IntType },
                                navArgument("level") { type = NavType.StringType }
                            )
                        ) {
                            WorkoutPlayerScreen(
                                playerState = playerState,
                                onBack = {
                                    viewModel.pauseTimer()
                                    navController.popBackStack()
                                },
                                onChangeDuration = { viewModel.changePlayerDuration(it) },
                                onChangeLevel = { viewModel.changePlayerLevel(it) },
                                onTogglePlayPause = { viewModel.togglePlayPause() },
                                onReset = { viewModel.resetWorkout() },
                                onFinishEarly = { viewModel.completeEarlyAndShowSummary() },
                                onSaveWorkout = { note ->
                                    viewModel.saveCompletedWorkout(note)
                                    navController.popBackStack()
                                    StartIoAdManager.showInterstitialAfterWorkout(context)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
