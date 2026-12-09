package com.apexride.app.ui.dashboard

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apexride.app.domain.models.Esp32ConnectionStatus
import com.apexride.app.domain.models.GpsStatus
import com.apexride.app.domain.models.RideRecordingState
import com.apexride.app.ui.components.*
import com.apexride.app.ui.theme.*
import com.apexride.app.util.Formatters

@Composable
fun DashboardScreen(
    onNavigateToCalibration: () -> Unit,
    viewModel: DashboardViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Register lean sensor strictly with screen visibility lifecycle (independent of ride recording!)
    DisposableEffect(lifecycleOwner) {
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            viewModel.onScreenVisible()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> viewModel.onScreenVisible()
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> viewModel.onScreenHidden()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onScreenHidden()
        }
    }

    // Permission launcher for Location, Bluetooth, & Notifications
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
        viewModel.setLocationPermissionGranted(fineGranted || coarseGranted)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val btConnect = permissions[Manifest.permission.BLUETOOTH_CONNECT] ?: false
            viewModel.setBluetoothPermissionGranted(btConnect)
        }
    }

    LaunchedEffect(Unit) {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        viewModel.setLocationPermissionGranted(fine || coarse)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val bt = ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
            viewModel.setBluetoothPermissionGranted(bt)
        }
    }

    val isRecording = uiState.telemetry.recordingState == RideRecordingState.RECORDING
    val isPaused = uiState.telemetry.recordingState == RideRecordingState.PAUSED
    val isIdle = uiState.telemetry.recordingState == RideRecordingState.IDLE

    if (uiState.showEndConfirmDialog) {
        ConfirmDialog(
            title = "End Current Ride?",
            message = "This will finish and save your ride telemetry. You cannot resume this ride once ended.",
            confirmText = "End & Save",
            confirmColor = ApexRedError,
            onConfirm = { viewModel.onConfirmEndRide() },
            onDismiss = { viewModel.onDismissEndRideDialog() }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ApexDarkBackground)
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Top bar: Wordmark & Live Status
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "APEX RIDE",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp,
                        color = ApexCyanAccent
                    )
                )
                Text(
                    text = "Ride Telemetry",
                    style = MaterialTheme.typography.labelSmall.copy(color = ApexTextSecondary)
                )
            }

            val (statusText, statusColor) = when {
                !uiState.hasLocationPermission -> Pair("PERMISSION REQUIRED", ApexRedError)
                isRecording -> Pair("RECORDING", ApexRedError)
                isPaused -> Pair("PAUSED", ApexAmberWarning)
                uiState.telemetry.gpsStatus == GpsStatus.GPS_SEARCHING -> Pair("GPS SEARCHING", ApexBlueAccent)
                uiState.telemetry.gpsStatus == GpsStatus.GPS_WEAK_SIGNAL -> Pair("GPS WEAK", ApexAmberWarning)
                uiState.telemetry.gpsStatus == GpsStatus.GPS_UNAVAILABLE -> Pair("GPS UNAVAILABLE", ApexRedError)
                else -> Pair("READY", ApexTealPositive)
            }
            StatusChip(text = statusText, color = statusColor)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Live Lean Angle Arc Gauge — ALWAYS visible before, during, and after rides
        LeanGauge(
            leanState = uiState.liveLean,
            esp32Status = uiState.esp32Status,
            esp32DeviceName = uiState.esp32DeviceName
        )

        // Quick Bluetooth connect helper bar if disconnected
        if (uiState.esp32Status != Esp32ConnectionStatus.CONNECTED) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.onConnectEsp32Clicked() },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (uiState.esp32Status == Esp32ConnectionStatus.CONNECTING) {
                        "Connecting to ESP32 MPU6050..."
                    } else {
                        "Tap to connect ESP32 MPU6050"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = ApexCyanAccent,
                        fontSize = 11.sp
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Large Glanceable Speed Panel
        val speedStr = if (isIdle && uiState.telemetry.currentSpeedMps == null) {
            "--"
        } else {
            Formatters.formatSpeed(uiState.telemetry.currentSpeedMps, uiState.speedUnit)
        }
        SpeedDisplay(
            speed = speedStr,
            unit = uiState.speedUnit.label,
            gpsStatus = uiState.telemetry.gpsStatus
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Compact Metric Row: Distance & Top Speed
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val distValue = if (isIdle && uiState.telemetry.distanceMeters == 0.0) {
                "0.00"
            } else {
                Formatters.formatDistance(uiState.telemetry.distanceMeters, uiState.distanceUnit)
            }
            MetricCard(
                label = "Distance",
                value = distValue,
                unit = uiState.distanceUnit.label,
                modifier = Modifier.weight(1f)
            )

            val topSpeedValue = if (isIdle && uiState.telemetry.topSpeedMps == 0.0) {
                "0"
            } else {
                Formatters.formatSpeed(uiState.telemetry.topSpeedMps, uiState.speedUnit)
            }
            MetricCard(
                label = "Top Speed",
                value = topSpeedValue,
                unit = uiState.speedUnit.label,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Time Card
        val durationValue = if (isIdle && uiState.telemetry.activeDurationMs == 0L) {
            "00:00:00"
        } else {
            Formatters.formatDuration(uiState.telemetry.activeDurationMs)
        }
        MetricCard(
            label = "Active Duration",
            value = durationValue,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Controls Area
        if (!uiState.hasLocationPermission) {
            RideControlButton(
                text = "Grant Location Permission",
                color = ApexAmberWarning,
                onClick = {
                    val perms = mutableListOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        perms.add(Manifest.permission.BLUETOOTH_CONNECT)
                        perms.add(Manifest.permission.BLUETOOTH_SCAN)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        perms.add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    permissionLauncher.launch(perms.toTypedArray())
                }
            )
        } else if (isIdle) {
            RideControlButton(
                text = "Start Ride",
                color = ApexCyanAccent,
                onClick = { viewModel.onStartRideClicked() }
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onNavigateToCalibration,
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ApexCyanAccent),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = "CALIBRATION & SENSOR SETUP",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp)
                )
            }
        } else {
            // Recording or Paused Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isRecording) {
                    RideControlButton(
                        text = "Pause",
                        color = ApexAmberWarning,
                        textColor = ApexDarkBackground,
                        onClick = { viewModel.onPauseRideClicked() },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    RideControlButton(
                        text = "Resume",
                        color = ApexTealPositive,
                        textColor = ApexDarkBackground,
                        onClick = { viewModel.onResumeRideClicked() },
                        modifier = Modifier.weight(1f)
                    )
                }

                RideControlButton(
                    text = "End",
                    color = ApexRedError,
                    textColor = ApexTextPrimary,
                    onClick = { viewModel.onEndRideClicked() },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Small Safety Notice
        Text(
            text = "Set up before riding. Never interact with your phone while moving.",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                color = ApexTextSecondary
            ),
            modifier = Modifier.padding(bottom = 24.dp)
        )
    }
}
