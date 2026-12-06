package com.example.scannertranslator.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.scannertranslator.ScannerApp
import com.example.scannertranslator.ui.camera.CameraScreen
import com.example.scannertranslator.ui.history.HistoryDetailScreen
import com.example.scannertranslator.ui.history.HistoryScreen
import com.example.scannertranslator.ui.result.ResultScreen

private const val CAMERA_ROUTE = "camera"
private const val HISTORY_ROUTE = "history"
private const val HISTORY_DETAIL_ROUTE = "history/{historyId}"
private const val RESULT_ROUTE = "result"

@Composable
fun ScannerAppNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val app = LocalContext.current.applicationContext as ScannerApp

    NavHost(
        navController = navController,
        startDestination = CAMERA_ROUTE,
        modifier = modifier
    ) {
        composable(CAMERA_ROUTE) {
            CameraScreen(
                onScanReady = { scan ->
                    app.container.scanSessionHolder.set(scan)
                    navController.navigate(RESULT_ROUTE) {
                        launchSingleTop = true
                    }
                },
                onHistoryClick = {
                    navController.navigate(HISTORY_ROUTE) {
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(HISTORY_ROUTE) {
            HistoryScreen(
                onBack = { navController.popBackStack() },
                onItemClick = { item ->
                    navController.navigate("history/${item.id}") {
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(
            route = HISTORY_DETAIL_ROUTE,
            arguments = listOf(navArgument("historyId") { type = NavType.LongType })
        ) { entry ->
            val historyId = entry.arguments?.getLong("historyId") ?: return@composable
            HistoryDetailScreen(
                historyId = historyId,
                onBack = { navController.popBackStack() }
            )
        }
        composable(RESULT_ROUTE) {
            ResultScreen(onBack = { navController.popBackStack() })
        }
    }
}
