package com.apexride.app.ui.calibration

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apexride.app.domain.models.MountingOrientation
import com.apexride.app.ui.components.RideControlButton
import com.apexride.app.ui.components.SectionHeader
import com.apexride.app.ui.components.StatusChip
import com.apexride.app.ui.theme.*
import com.apexride.app.util.Formatters

@Composable
fun CalibrationScreen(
    onBackClick: () -> Unit,
    viewModel: CalibrationViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ApexDarkBackground)
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Top bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = ApexTextPrimary
                )
            }
            Text(
                text = "PHONE MOUNT CALIBRATION",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = ApexTextPrimary,
                    letterSpacing = 1.sp
                )
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Parked Warning Notice
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(ApexAmberWarning.copy(alpha = 0.12f), shape = MaterialTheme.shapes.medium)
                .border(1.dp, ApexAmberWarning.copy(alpha = 0.4f), shape = MaterialTheme.shapes.medium)
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = ApexAmberWarning,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "PARKED SETUP ONLY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = ApexAmberWarning
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Park the motorcycle on level ground and hold it upright. Secure the phone mount tightly. Never attempt calibration while moving.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = ApexTextPrimary)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Live Orientation Preview Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(ApexSurfacePrimary, shape = MaterialTheme.shapes.medium)
                .border(1.dp, ApexBorder, shape = MaterialTheme.shapes.medium)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "LIVE SENSOR PREVIEW",
                        style = MaterialTheme.typography.labelSmall.copy(color = ApexTextSecondary)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = Formatters.formatLeanWithSide(uiState.liveLean.angleDeg, uiState.liveLean.side),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                            color = ApexCyanAccent
                        )
                    )
                }
                StatusChip(
                    text = if (uiState.savedCalibration.isCalibrated) "CALIBRATED" else "UNCALIBRATED",
                    color = if (uiState.savedCalibration.isCalibrated) ApexTealPositive else ApexAmberWarning
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Vector Mount Diagram
        MountIllustrationBox()

        Spacer(modifier = Modifier.height(16.dp))

        // Mounting Orientation Selector
        SectionHeader(title = "Phone Mounting Orientation")

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(ApexSurfacePrimary, shape = MaterialTheme.shapes.medium)
                .border(1.dp, ApexBorder, shape = MaterialTheme.shapes.medium)
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val orientations = MountingOrientation.entries
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    orientations.take(2).forEach { orientation ->
                        FilterChip(
                            selected = uiState.selectedOrientation == orientation,
                            onClick = { viewModel.selectMountingOrientation(orientation) },
                            label = { Text(orientation.label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ApexCyanAccent,
                                selectedLabelColor = ApexDarkBackground
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    orientations.drop(2).forEach { orientation ->
                        FilterChip(
                            selected = uiState.selectedOrientation == orientation,
                            onClick = { viewModel.selectMountingOrientation(orientation) },
                            label = { Text(orientation.label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ApexCyanAccent,
                                selectedLabelColor = ApexDarkBackground
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Invert Left ↔ Right Direction",
                        style = MaterialTheme.typography.bodyMedium.copy(color = ApexTextPrimary)
                    )
                    Switch(
                        checked = uiState.invertLeanSign,
                        onCheckedChange = { viewModel.toggleInvertLeanSign() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ApexDarkBackground,
                            checkedTrackColor = ApexCyanAccent
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Sensor Diagnostic Status
        SectionHeader(title = "Hardware Sensor Availability")

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(ApexSurfacePrimary, shape = MaterialTheme.shapes.medium)
                .border(1.dp, ApexBorder, shape = MaterialTheme.shapes.medium)
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SensorRow(name = "Game Rotation Vector (Gyro+Accel)", available = uiState.sensorAvailability.hasGameRotationVector)
                SensorRow(name = "Rotation Vector", available = uiState.sensorAvailability.hasRotationVector)
                SensorRow(name = "Accelerometer", available = uiState.sensorAvailability.hasAccelerometer)
                SensorRow(name = "Gyroscope", available = uiState.sensorAvailability.hasGyroscope)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Calibration Guided Workflow
        when (uiState.currentStep) {
            CalibrationStep.PARKED_CHECK -> {
                SectionHeader(title = "Step 1: Check Mount Alignment")
                Text(
                    text = "Mount the phone securely on your handlebars or triple clamp in the selected orientation with the screen facing you.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = ApexTextSecondary)
                )
                Spacer(modifier = Modifier.height(16.dp))
                RideControlButton(
                    text = "Phone Is Secure & Upright",
                    color = ApexCyanAccent,
                    onClick = { viewModel.proceedToMountCheck() }
                )
            }
            CalibrationStep.MOUNT_ORIENTATION -> {
                SectionHeader(title = "Step 2: Sample Stationary Reference")
                Text(
                    text = "Hold the bike upright and motionless for 2 seconds. Multiple sensor samples will be averaged to compute the 3D reference frame.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = ApexTextSecondary)
                )
                Spacer(modifier = Modifier.height(16.dp))
                RideControlButton(
                    text = "Begin Calibration",
                    color = ApexCyanAccent,
                    onClick = { viewModel.startCalibrationSampling() }
                )
            }
            CalibrationStep.SAMPLING -> {
                SectionHeader(title = "Sampling Reference Orientation...")
                Text(
                    text = "Keep motorcycle completely still...",
                    style = MaterialTheme.typography.bodyMedium.copy(color = ApexTextSecondary)
                )
                Spacer(modifier = Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { uiState.sampleProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = ApexCyanAccent,
                    trackColor = ApexBorder
                )
            }
            CalibrationStep.SUCCESS -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ApexTealPositive.copy(alpha = 0.12f), shape = MaterialTheme.shapes.medium)
                        .border(1.dp, ApexTealPositive.copy(alpha = 0.4f), shape = MaterialTheme.shapes.medium)
                        .padding(16.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = ApexTealPositive,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Calibration Saved Successfully",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = ApexTealPositive
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Orientation: ${uiState.savedCalibration.mountingOrientation.label}. Tilt the phone left/right to verify the preview above.",
                            style = MaterialTheme.typography.bodyMedium.copy(color = ApexTextPrimary)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                RideControlButton(
                    text = "Done",
                    color = ApexCyanAccent,
                    onClick = onBackClick
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.recalibrate() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("RECALIBRATE", color = ApexCyanAccent)
                    }
                    OutlinedButton(
                        onClick = { viewModel.resetCalibration() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("RESET", color = ApexTextSecondary)
                    }
                }
            }
            CalibrationStep.FAILED_UNSTABLE -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ApexRedError.copy(alpha = 0.12f), shape = MaterialTheme.shapes.medium)
                        .border(1.dp, ApexRedError.copy(alpha = 0.4f), shape = MaterialTheme.shapes.medium)
                        .padding(16.dp)
                ) {
                    Column {
                        Text(
                            text = "Calibration Failed",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = ApexRedError
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = uiState.errorMessage ?: "Movement was detected during sampling.",
                            style = MaterialTheme.typography.bodyMedium.copy(color = ApexTextPrimary)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                RideControlButton(
                    text = "Retry Calibration",
                    color = ApexAmberWarning,
                    onClick = { viewModel.retry() }
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun SensorRow(name: String, available: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium.copy(color = ApexTextPrimary)
        )
        if (available) {
            StatusChip(text = "Available", color = ApexTealPositive)
        } else {
            StatusChip(text = "Missing", color = ApexRedError)
        }
    }
}

@Composable
fun MountIllustrationBox() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .background(ApexSurfacePrimary, shape = MaterialTheme.shapes.medium)
            .border(1.dp, ApexBorder, shape = MaterialTheme.shapes.medium)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(160.dp, 100.dp)) {
            val w = size.width
            val h = size.height

            // Handlebar horizontal line
            drawLine(
                color = ApexTextSecondary,
                start = Offset(0f, h * 0.75f),
                end = Offset(w, h * 0.75f),
                strokeWidth = 6.dp.toPx()
            )

            // Mount clamp
            drawRoundRect(
                color = ApexBorder,
                topLeft = Offset(w * 0.4f, h * 0.55f),
                size = Size(w * 0.2f, h * 0.3f),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )

            // Phone outline
            drawRoundRect(
                color = ApexCyanAccent,
                topLeft = Offset(w * 0.35f, h * 0.1f),
                size = Size(w * 0.3f, h * 0.55f),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                style = Stroke(width = 3.dp.toPx())
            )

            // Orientation marker
            drawLine(
                color = ApexCyanAccent,
                start = Offset(w * 0.5f, h * 0.2f),
                end = Offset(w * 0.5f, h * 0.45f),
                strokeWidth = 2.dp.toPx()
            )
        }
    }
}
