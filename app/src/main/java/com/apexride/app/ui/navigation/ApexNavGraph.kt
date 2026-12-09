package com.apexride.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.apexride.app.ui.calibration.CalibrationScreen
import com.apexride.app.ui.dashboard.DashboardScreen
import com.apexride.app.ui.history.HistoryScreen
import com.apexride.app.ui.ride_detail.RideDetailScreen
import com.apexride.app.ui.settings.SettingsScreen
import com.apexride.app.ui.theme.*

@Composable
fun ApexNavGraph() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val bottomNavItems = listOf(
        Screen.Dashboard,
        Screen.History,
        Screen.Settings
    )

    val showBottomBar = currentRoute in bottomNavItems.map { it.route }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = ApexSurfacePrimary,
                    tonalElevation = 0.dp
                ) {
                    bottomNavItems.forEach { screen ->
                        val selected = currentRoute == screen.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                screen.icon?.let { icon ->
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = screen.title
                                    )
                                }
                            },
                            label = { Text(screen.title) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ApexDarkBackground,
                                selectedTextColor = ApexCyanAccent,
                                indicatorColor = ApexCyanAccent,
                                unselectedIconColor = ApexTextSecondary,
                                unselectedTextColor = ApexTextSecondary
                            )
                        )
                    }
                }
            }
        },
        containerColor = ApexDarkBackground
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Dashboard.route) {
                DashboardScreen(
                    onNavigateToCalibration = { navController.navigate(Screen.Calibration.route) }
                )
            }
            composable(Screen.History.route) {
                HistoryScreen(
                    onRideClick = { rideId ->
                        navController.navigate(Screen.RideDetail.createRoute(rideId))
                    },
                    onStartRideClick = {
                        navController.navigate(Screen.Dashboard.route) {
                            popUpTo(Screen.Dashboard.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(Screen.Settings.route) {
                SettingsScreen(
                    onNavigateToCalibration = { navController.navigate(Screen.Calibration.route) }
                )
            }
            composable(Screen.Calibration.route) {
                CalibrationScreen(
                    onBackClick = { navController.popBackStack() }
                )
            }
            composable(
                route = Screen.RideDetail.route,
                arguments = listOf(navArgument("rideId") { type = NavType.LongType })
            ) { backStackEntry ->
                val rideId = backStackEntry.arguments?.getLong("rideId") ?: 0L
                RideDetailScreen(
                    rideId = rideId,
                    onBackClick = { navController.popBackStack() }
                )
            }
        }
    }
}
