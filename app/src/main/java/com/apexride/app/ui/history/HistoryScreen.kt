package com.apexride.app.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apexride.app.domain.models.Ride
import com.apexride.app.ui.components.RideControlButton
import com.apexride.app.ui.components.StatusChip
import com.apexride.app.ui.theme.*
import com.apexride.app.util.DistanceUnit
import com.apexride.app.util.Formatters
import com.apexride.app.util.SpeedUnit

@Composable
fun HistoryScreen(
    onRideClick: (Long) -> Unit,
    onStartRideClick: () -> Unit,
    viewModel: HistoryViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ApexDarkBackground)
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Screen Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "RIDE HISTORY",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = ApexTextPrimary
                    )
                )
                Text(
                    text = "${uiState.totalCount} rides recorded locally",
                    style = MaterialTheme.typography.labelSmall.copy(color = ApexTextSecondary)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (uiState.rides.isEmpty()) {
            // Empty State
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 60.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.DirectionsBike,
                        contentDescription = null,
                        tint = ApexCyanAccent.copy(alpha = 0.6f),
                        modifier = Modifier.size(72.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No rides recorded yet",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = ApexTextPrimary
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Mount your phone while parked and hit Start Ride on the dashboard.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = ApexTextSecondary),
                        modifier = Modifier.padding(horizontal = 16.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    RideControlButton(
                        text = "Start Your First Ride",
                        color = ApexCyanAccent,
                        onClick = onStartRideClick,
                        modifier = Modifier.width(240.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(uiState.rides, key = { it.id }) { ride ->
                    RideListItem(
                        ride = ride,
                        speedUnit = uiState.speedUnit,
                        distanceUnit = uiState.distanceUnit,
                        onClick = { onRideClick(ride.id) }
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
fun RideListItem(
    ride: Ride,
    speedUnit: SpeedUnit,
    distanceUnit: DistanceUnit,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(ApexSurfacePrimary, shape = MaterialTheme.shapes.medium)
            .border(1.dp, ApexBorder, shape = MaterialTheme.shapes.medium)
            .clickable { onClick() }
            .padding(16.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = ride.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = ApexTextPrimary
                    )
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = ApexTextSecondary
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = Formatters.formatDateTime(ride.startTime),
                style = MaterialTheme.typography.labelSmall.copy(color = ApexTextSecondary)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Metric pills in row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "DURATION",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, color = ApexTextSecondary)
                    )
                    Text(
                        text = Formatters.formatDuration(ride.durationMs),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = ApexTextPrimary)
                    )
                }

                Column {
                    Text(
                        text = "DISTANCE",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, color = ApexTextSecondary)
                    )
                    Text(
                        text = Formatters.formatDistance(ride.distanceMeters, distanceUnit) + " " + distanceUnit.label,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = ApexTextPrimary)
                    )
                }

                Column {
                    Text(
                        text = "TOP SPEED",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, color = ApexTextSecondary)
                    )
                    Text(
                        text = Formatters.formatSpeed(ride.topSpeedMps, speedUnit) + " " + speedUnit.label,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = ApexTextPrimary)
                    )
                }
            }

            if (ride.maxLeanLeftDeg != null || ride.maxLeanRightDeg != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val left = Formatters.formatDegrees(ride.maxLeanLeftDeg)
                    val right = Formatters.formatDegrees(ride.maxLeanRightDeg)
                    StatusChip(
                        text = "L $left  |  R $right (EST)",
                        color = ApexBlueAccent
                    )
                }
            }
        }
    }
}
