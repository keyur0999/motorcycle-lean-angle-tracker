package com.apexride.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexride.app.domain.models.GpsStatus
import com.apexride.app.ui.theme.*

@Composable
fun SpeedDisplay(
    speed: String,
    unit: String,
    gpsStatus: GpsStatus,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(ApexSurfacePrimary, shape = MaterialTheme.shapes.large)
            .border(1.dp, ApexBorder, shape = MaterialTheme.shapes.large)
            .padding(vertical = 24.dp, horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = speed,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 80.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (gpsStatus == GpsStatus.GPS_CONNECTED || gpsStatus == GpsStatus.GPS_WEAK_SIGNAL) {
                            ApexTextPrimary
                        } else {
                            ApexTextSecondary
                        }
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = ApexCyanAccent,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))

            // 4 Clear GPS States required by specification
            val (statusText, statusColor) = when (gpsStatus) {
                GpsStatus.GPS_CONNECTED -> Pair("GPS CONNECTED", ApexTealPositive)
                GpsStatus.GPS_WEAK_SIGNAL -> Pair("GPS WEAK SIGNAL", ApexAmberWarning)
                GpsStatus.GPS_SEARCHING -> Pair("GPS SEARCHING", ApexBlueAccent)
                GpsStatus.GPS_UNAVAILABLE -> Pair("GPS UNAVAILABLE", ApexRedError)
            }
            StatusChip(text = statusText, color = statusColor)
        }
    }
}
