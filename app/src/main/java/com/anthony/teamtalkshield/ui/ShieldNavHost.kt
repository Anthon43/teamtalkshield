package com.anthony.teamtalkshield.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

@Composable
fun ShieldNavHost(initialServerId: Long = 0L) {
    val navController = rememberNavController()
    val viewModel: ShieldViewModel = viewModel(factory = ShieldViewModel.Factory)

    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                viewModel = viewModel,
                onOpenServer = { id -> navController.navigate("server/$id") },
                onAddServer = { navController.navigate("edit/0") },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) }
            )
        }

        composable(
            route = Routes.SERVER,
            arguments = listOf(navArgument("serverId") { type = NavType.LongType })
        ) { entry ->
            val serverId = entry.arguments?.getLong("serverId") ?: 0L
            ServerDetailScreen(
                viewModel = viewModel,
                serverId = serverId,
                onBack = { navController.popBackStack() },
                onEdit = { navController.navigate("edit/$it") }
            )
        }

        composable(
            route = Routes.EDIT,
            arguments = listOf(navArgument("serverId") { type = NavType.LongType })
        ) { entry ->
            val serverId = entry.arguments?.getLong("serverId") ?: 0L
            ServerEditScreen(
                viewModel = viewModel,
                serverId = serverId,
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onEditBadWords = { navController.navigate(Routes.BAD_WORDS) },
                onOpenDeveloper = { navController.navigate(Routes.DEVELOPER) },
                onEnterDeveloperKey = { navController.navigate(Routes.DEVELOPER_KEY) },
                onOpenAbout = { navController.navigate(Routes.ABOUT) }
            )
        }

        composable(Routes.BAD_WORDS) {
            BadWordsScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.DEVELOPER_KEY) {
            DeveloperKeyScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onUnlocked = { navController.popBackStack() }
            )
        }

        composable(Routes.DEVELOPER) {
            DeveloperScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onEnterKey = { navController.navigate(Routes.DEVELOPER_KEY) },
                onOpenRecording = { navController.navigate(Routes.RECORDING) }
            )
        }

        composable(Routes.RECORDING) {
            RecordingScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.ABOUT) {
            AboutScreen(onBack = { navController.popBackStack() })
        }
    }

    if (initialServerId > 0L) {
        LaunchedEffect(initialServerId) {
            navController.navigate("server/$initialServerId")
        }
    }
}

object Routes {
    const val HOME = "home"
    const val SERVER = "server/{serverId}"
    const val EDIT = "edit/{serverId}"
    const val SETTINGS = "settings"
    const val BAD_WORDS = "badwords"
    const val DEVELOPER = "developer"
    const val DEVELOPER_KEY = "developer-key"
    const val RECORDING = "recording"
    const val ABOUT = "about"
}
