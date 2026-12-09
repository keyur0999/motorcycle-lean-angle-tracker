package com.apexride.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String, val icon: ImageVector? = null) {
    object Dashboard : Screen("dashboard", "Ride", Icons.Default.PlayArrow)
    object History : Screen("history", "History", Icons.Default.History)
    object Settings : Screen("settings", "Settings", Icons.Default.Settings)
    object Calibration : Screen("calibration", "Calibration", Icons.Default.Build)
    object RideDetail : Screen("ride_detail/{rideId}", "Ride Detail") {
        fun createRoute(rideId: Long) = "ride_detail/$rideId"
    }
}
