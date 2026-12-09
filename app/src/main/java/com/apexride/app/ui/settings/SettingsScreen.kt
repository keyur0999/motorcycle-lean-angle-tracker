package com.apexride.app.ui.settings

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apexride.app.domain.models.Esp32ConnectionStatus
import com.apexride.app.ui.components.ConfirmDialog
import com.apexride.app.ui.components.SectionHeader
import com.apexride.app.ui.components.StatusChip
import com.apexride.app.ui.theme.*
import com.apexride.app.util.SpeedUnit

@SuppressLint("MissingPermission")
@Composable
fun SettingsScreen(
    onNavigateToCalibration: () -> Unit,
    viewModel: SettingsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    if (uiState.showDeleteAllConfirm) {
        ConfirmDialog(
            title = "Delete All Ride Data?",
            message = "This will permanently purge all ${uiState.totalRidesRecorded} saved rides and every recorded sample from this device. This action cannot be reversed.",
            confirmText = "Delete Everything",
            confirmColor = ApexRedError,
            onConfirm = { viewModel.onConfirmDeleteAll() },
            onDismiss = { viewModel.onDismissDeleteAll() }
        )
    }

    if (uiState.showResetCalibConfirm) {
        ConfirmDialog(
            title = "Reset Calibration?",
            message = "This will clear your saved neutral mount alignment angles. You will need to recalibrate while parked.",
            confirmText = "Reset",
            confirmColor = ApexAmberWarning,
            onConfirm = { viewModel.onConfirmResetCalib() },
            onDismiss = { viewModel.onDismissResetCalib() }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ApexDarkBackground)
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "SETTINGS",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = ApexTextPrimary
            )
        )
        Text(
            text = "Telemetry preferences, ESP32 sensor, and calibration",
            style = MaterialTheme.typography.labelSmall.copy(color = ApexTextSecondary)
        )

        Spacer(modifier = Modifier.height(20.dp))

        // ESP32 MPU6050 Lean Angle Sensor Section
        SectionHeader(title = "ESP32 MPU6050 Lean Sensor")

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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (uiState.esp32Status == Esp32ConnectionStatus.CONNECTED) Icons.Default.BluetoothConnected else Icons.Default.Bluetooth,
                            contentDescription = null,
                            tint = if (uiState.esp32Status == Esp32ConnectionStatus.CONNECTED) ApexTealPositive else ApexCyanAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Bluetooth Connection",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = ApexTextPrimary)
                        )
                    }

                    val (chipText, chipColor) = when (uiState.esp32Status) {
                        Esp32ConnectionStatus.CONNECTED -> Pair("Connected", ApexTealPositive)
                        Esp32ConnectionStatus.CONNECTING -> Pair("Connecting...", ApexBlueAccent)
                        Esp32ConnectionStatus.BLUETOOTH_OFF -> Pair("Bluetooth Off", ApexRedError)
                        else -> Pair("Disconnected", ApexTextSecondary)
                    }
                    StatusChip(text = chipText, color = chipColor)
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (uiState.esp32DeviceName != null) {
                    Text(
                        text = "Device: ${uiState.esp32DeviceName}",
                        style = MaterialTheme.typography.bodyMedium.copy(color = ApexCyanAccent)
                    )
                } else {
                    Text(
                        text = "Pair your ESP32 in phone Bluetooth settings, then connect below to stream MPU6050 telemetry.",
                        style = MaterialTheme.typography.labelSmall.copy(color = ApexTextSecondary)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (uiState.esp32Status == Esp32ConnectionStatus.CONNECTED) {
                        OutlinedButton(
                            onClick = { viewModel.onDisconnectEsp32() },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ApexRedError),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("DISCONNECT")
                        }
                        Button(
                            onClick = { viewModel.onTareEsp32() },
                            colors = ButtonDefaults.buttonColors(containerColor = ApexCyanAccent, contentColor = ApexDarkBackground),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("TARE 0° (UPRIGHT)")
                        }
                    } else {
                        Button(
                            onClick = { viewModel.onConnectEsp32() },
                            colors = ButtonDefaults.buttonColors(containerColor = ApexCyanAccent, contentColor = ApexDarkBackground),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("CONNECT ESP32")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Invert axis toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Invert Lean Direction (L ↔ R)",
                            style = MaterialTheme.typography.bodyMedium.copy(color = ApexTextPrimary)
                        )
                        Text(
                            text = if (uiState.esp32InvertAxis) "Axis Inverted (Left is Negative)" else "Standard Axis",
                            style = MaterialTheme.typography.labelSmall.copy(color = ApexTextSecondary)
                        )
                    }
                    Switch(
                        checked = uiState.esp32InvertAxis,
                        onCheckedChange = { viewModel.onToggleInvertAxis() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ApexDarkBackground,
                            checkedTrackColor = ApexCyanAccent
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Measurement Units Section
        SectionHeader(title = "Measurement Units")

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(ApexSurfacePrimary, shape = MaterialTheme.shapes.medium)
                .border(1.dp, ApexBorder, shape = MaterialTheme.shapes.medium)
                .padding(16.dp)
        ) {
            Column {
                Text(
                    text = "Speed & Distance",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = ApexTextPrimary)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val isKmh = uiState.speedUnit == SpeedUnit.KMH
                    FilterChip(
                        selected = isKmh,
                        onClick = { viewModel.setSpeedUnit(SpeedUnit.KMH) },
                        label = { Text("Metric (km/h, km)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ApexCyanAccent,
                            selectedLabelColor = ApexDarkBackground
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !isKmh,
                        onClick = { viewModel.setSpeedUnit(SpeedUnit.MPH) },
                        label = { Text("Imperial (mph, mi)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ApexCyanAccent,
                            selectedLabelColor = ApexDarkBackground
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Calibration Section
        SectionHeader(title = "Phone Mount Calibration")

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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Phone Mount Alignment",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = ApexTextPrimary)
                    )
                    if (uiState.calibration.isCalibrated) {
                        StatusChip(text = "Calibrated", color = ApexTealPositive)
                    } else {
                        StatusChip(text = "Not Calibrated", color = ApexAmberWarning)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (uiState.calibration.isCalibrated) {
                        "Calibrated (${uiState.calibration.mountingOrientation.label})"
                    } else {
                        "Calibrate your phone's mounting angle while parked."
                    },
                    style = MaterialTheme.typography.labelSmall.copy(color = ApexTextSecondary)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onNavigateToCalibration,
                        colors = ButtonDefaults.buttonColors(containerColor = ApexCyanAccent, contentColor = ApexDarkBackground)
                    ) {
                        Text("OPEN CALIBRATION")
                    }
                    if (uiState.calibration.isCalibrated) {
                        OutlinedButton(
                            onClick = { viewModel.onRequestResetCalib() },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ApexAmberWarning)
                        ) {
                            Text("RESET")
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Permissions Section
        SectionHeader(title = "Android Permissions")

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(ApexSurfacePrimary, shape = MaterialTheme.shapes.medium)
                .border(1.dp, ApexBorder, shape = MaterialTheme.shapes.medium)
                .clickable {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    context.startActivity(intent)
                }
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "App Permissions (Location & Bluetooth)",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = ApexTextPrimary)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Precise Location, Bluetooth Connect/Scan, and Background Notifications.",
                        style = MaterialTheme.typography.labelSmall.copy(color = ApexTextSecondary)
                    )
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = ApexTextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Privacy & Data Management
        SectionHeader(title = "Privacy & Local Data")

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(ApexSurfacePrimary, shape = MaterialTheme.shapes.medium)
                .border(1.dp, ApexBorder, shape = MaterialTheme.shapes.medium)
                .padding(16.dp)
        ) {
            Column {
                Text(
                    text = "100% Offline-First Storage",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = ApexTextPrimary)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "All rides and sensor data remain on this device. No cloud sync, no tracking, and no external uploads.",
                    style = MaterialTheme.typography.labelSmall.copy(color = ApexTextSecondary)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { viewModel.onRequestDeleteAll() },
                    colors = ButtonDefaults.buttonColors(containerColor = ApexRedError, contentColor = ApexTextPrimary)
                ) {
                    Text("DELETE ALL RIDE DATA")
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // About & Safety Disclaimer
        SectionHeader(title = "About & Safety Disclaimer")

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(ApexSurfacePrimary, shape = MaterialTheme.shapes.medium)
                .border(1.dp, ApexBorder, shape = MaterialTheme.shapes.medium)
                .padding(16.dp)
        ) {
            Column {
                Text(
                    text = "APEX RIDE v1.0.0",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = ApexCyanAccent)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "APEX RIDE is a ride-recording companion, not a safety device or vehicle-control system. GPS and sensor measurements may be inaccurate or unavailable. Set up the phone while parked, mount it securely, and never look at or interact with your phone while riding. Always ride within your skill and road conditions.",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        color = ApexTextSecondary,
                        lineHeight = 16.sp
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}
