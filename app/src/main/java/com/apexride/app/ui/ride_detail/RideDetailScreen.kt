package com.apexride.app.ui.ride_detail

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apexride.app.ui.components.*
import com.apexride.app.ui.theme.*
import com.apexride.app.util.Formatters

@Composable
fun RideDetailScreen(
    rideId: Long,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: RideDetailViewModel = viewModel(
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return RideDetailViewModel(context.applicationContext as Application, rideId) as T
            }
        }
    )

    val uiState by viewModel.uiState.collectAsState()

    // Handle deletion back-navigation
    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) {
            onBackClick()
        }
    }

    // Rename Dialog
    var renameInput by remember(uiState.ride?.name) { mutableStateOf(uiState.ride?.name ?: "") }
    if (uiState.showRenameDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.onDismissRename() },
            title = { Text("Rename Ride", color = ApexTextPrimary) },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = ApexTextPrimary,
                        unfocusedTextColor = ApexTextPrimary,
                        focusedBorderColor = ApexCyanAccent,
                        unfocusedBorderColor = ApexBorder
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.onConfirmRename(renameInput) }) {
                    Text("SAVE", color = ApexCyanAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onDismissRename() }) {
                    Text("CANCEL", color = ApexTextSecondary)
                }
            },
            containerColor = ApexSurfacePrimary
        )
    }

    // Delete confirmation dialog
    if (uiState.showDeleteConfirm) {
        ConfirmDialog(
            title = "Delete Ride?",
            message = "This will permanently remove this ride and all associated telemetry samples from your device. This cannot be undone.",
            confirmText = "Delete Permanently",
            confirmColor = ApexRedError,
            onConfirm = { viewModel.onConfirmDelete() },
            onDismiss = { viewModel.onDismissDelete() }
        )
    }

    val ride = uiState.ride

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ApexDarkBackground)
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Top Navigation Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = ApexTextPrimary
                )
            }

            Row {
                IconButton(onClick = { viewModel.onRequestRename() }) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Rename",
                        tint = ApexTextSecondary
                    )
                }
                IconButton(onClick = { viewModel.onShareClicked() }) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share",
                        tint = ApexCyanAccent
                    )
                }
                IconButton(onClick = { viewModel.onRequestDelete() }) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = ApexRedError
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (ride == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = ApexCyanAccent)
            }
        } else {
            // Ride Title & Timestamp
            Text(
                text = ride.name,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = ApexTextPrimary
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = Formatters.formatDateTime(ride.startTime),
                style = MaterialTheme.typography.bodyMedium.copy(color = ApexTextSecondary)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Summary Grid
            SectionHeader(title = "Ride Summary")

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    label = "Distance",
                    value = Formatters.formatDistance(ride.distanceMeters, uiState.distanceUnit),
                    unit = uiState.distanceUnit.label,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = "Duration",
                    value = Formatters.formatDuration(ride.durationMs),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    label = "Top Speed",
                    value = Formatters.formatSpeed(ride.topSpeedMps, uiState.speedUnit),
                    unit = uiState.speedUnit.label,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = "Avg Speed",
                    value = Formatters.formatSpeed(ride.averageSpeedMps, uiState.speedUnit),
                    unit = uiState.speedUnit.label,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Lean Metrics Section
            SectionHeader(title = "Estimated Lean Angles")

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ApexSurfacePrimary, shape = MaterialTheme.shapes.medium)
                    .border(1.dp, ApexBorder, shape = MaterialTheme.shapes.medium)
                    .padding(16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "MAX LEFT",
                                style = MaterialTheme.typography.labelSmall.copy(color = ApexTextSecondary)
                            )
                            Text(
                                text = Formatters.formatDegrees(ride.maxLeanLeftDeg),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = ApexCyanAccent
                                )
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "MAX RIGHT",
                                style = MaterialTheme.typography.labelSmall.copy(color = ApexTextSecondary)
                            )
                            Text(
                                text = Formatters.formatDegrees(ride.maxLeanRightDeg),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = ApexCyanAccent
                                )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Caveat: Lean values are experimental steady-state estimates, not certified motorcycle safety measurements.",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            color = ApexTextSecondary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Charts Section
            SectionHeader(title = "Telemetry Over Time")

            // Speed Chart
            val speedData = uiState.samples.map { sample ->
                sample.speedMps?.let { uiState.speedUnit.fromMps(it) }
            }
            TelemetryChart(
                title = "Speed Profile",
                dataPoints = speedData,
                unit = uiState.speedUnit.label,
                lineColor = ApexCyanAccent
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Lean Chart
            val leanData = uiState.samples.map { it.leanEstimateDegrees }
            TelemetryChart(
                title = "Lean Angle Profile (Experimental)",
                dataPoints = leanData,
                unit = "degrees",
                lineColor = ApexBlueAccent
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Share Summary Button
            RideControlButton(
                text = "Share Ride Summary",
                color = ApexCyanAccent,
                onClick = { viewModel.onShareClicked() }
            )

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
