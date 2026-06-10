package com.example.syncandsink.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.syncandsink.data.session.SessionManager
import com.example.syncandsink.ui.screens.*
import com.example.syncandsink.ui.viewmodel.BattleViewModel
import com.example.syncandsink.ui.viewmodel.GameViewModel
import com.example.syncandsink.ui.viewmodel.UserViewModel

sealed class Screen(val route: String) {
    object Start : Screen("start")
    object MainMenu : Screen("main_menu")
    object Lobby : Screen("lobby")
    object History : Screen("history")
    object Stats : Screen("stats")
    object SetupBoard : Screen("setup_board/{gameMode}") {
        fun createRoute(gameMode: String) = "setup_board/$gameMode"
    }
    object Battle : Screen("battle/{gameMode}/{setupComplete}") {
        fun createRoute(gameMode: String, setupComplete: Boolean) = "battle/$gameMode/$setupComplete"
    }
}

@Composable
fun AppNavigation() {
    val context = LocalContext.current
    val sessionManager = remember { SessionManager.getInstance(context) }
    val activeUserId by sessionManager.activeUserIdFlow.collectAsState(initial = -1)

    if (activeUserId == -1) return

    val navController = rememberNavController()
    val gameViewModel: GameViewModel = viewModel()
    
    val startDest = if (activeUserId != null) Screen.MainMenu.route else Screen.Start.route

    NavHost(navController = navController, startDestination = startDest) {
        composable(Screen.Start.route) {
            val userViewModel: UserViewModel = viewModel()
            StartScreen(
                viewModel = userViewModel,
                onNavigateToMenu = {
                    navController.navigate(Screen.MainMenu.route) {
                        popUpTo(Screen.Start.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.MainMenu.route) {
            MainMenuScreen(
                onNavigateToLobby = { navController.navigate(Screen.Lobby.route) },
                onNavigateToCPU = { navController.navigate(Screen.SetupBoard.createRoute("CPU")) },
                onNavigateToHistory = { navController.navigate(Screen.History.route) },
                onNavigateToStats = { navController.navigate(Screen.Stats.route) }
            )
        }
        composable(Screen.Lobby.route) {
            LobbyScreen(
                onNavigateToSetup = { mode ->
                    navController.navigate(Screen.SetupBoard.createRoute(mode))
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.History.route) {
            HistoryScreen(viewModel = gameViewModel)
        }
        composable(Screen.Stats.route) {
            StatsScreen(viewModel = gameViewModel)
        }
        composable(
            route = Screen.SetupBoard.route,
            arguments = listOf(navArgument("gameMode") { type = NavType.StringType })
        ) { backStackEntry ->
            val gameMode = backStackEntry.arguments?.getString("gameMode") ?: "CPU"
            SetupBoardScreen(
                gameMode = gameMode,
                onReady = {
                    navController.navigate(Screen.Battle.createRoute(gameMode, true))
                }
            )
        }
        composable(
            route = Screen.Battle.route,
            arguments = listOf(
                navArgument("gameMode") { type = NavType.StringType },
                navArgument("setupComplete") { type = NavType.BoolType }
            )
        ) { backStackEntry ->
            val gameMode = backStackEntry.arguments?.getString("gameMode") ?: "CPU"
            val setupComplete = backStackEntry.arguments?.getBoolean("setupComplete") ?: false
            val battleViewModel: BattleViewModel = viewModel()
            
            val setupBackStackEntry = remember(backStackEntry) {
                navController.getBackStackEntry(Screen.SetupBoard.route)
            }
            val setupViewModel: com.example.syncandsink.ui.viewmodel.SetupBoardViewModel = 
                viewModel(setupBackStackEntry)
            val setupUiState by setupViewModel.uiState.collectAsState()

            LaunchedEffect(Unit) {
                battleViewModel.navigateToMenu.collect {
                    navController.popBackStack(Screen.MainMenu.route, inclusive = false)
                }
            }

            BattleScreen(
                gameMode = gameMode,
                setupComplete = setupComplete,
                onEndGame = { isWin -> battleViewModel.endGame(isWin) },
                playerBoardData = com.example.syncandsink.model.Board(setupUiState.grid, setupUiState.ships)
            )
        }
    }
}
