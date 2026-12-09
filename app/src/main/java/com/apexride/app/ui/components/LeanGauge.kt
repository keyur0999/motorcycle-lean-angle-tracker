package com.apexride.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexride.app.domain.models.Esp32ConnectionStatus
import com.apexride.app.domain.models.LeanQuality
import com.apexride.app.domain.models.LeanSide
import com.apexride.app.domain.telemetry.LeanSource
import com.apexride.app.domain.telemetry.LiveLeanState
import com.apexride.app.ui.theme.*
import com.apexride.app.util.Formatters

@Composable
fun LeanGauge(
    leanState: LiveLeanState,
    esp32Status: Esp32ConnectionStatus = Esp32ConnectionStatus.DISCONNECTED,
    esp32DeviceName: String? = null,
    modifier: Modifier = Modifier
) {
    val angleDeg = leanState.angleDeg
    val side = leanState.side
    val quality = leanState.quality
    val isLive = leanState.isInitialized && quality != LeanQuality.UNAVAILABLE

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(ApexSurfacePrimary, shape = MaterialTheme.shapes.large)
            .border(1.dp, ApexBorder, shape = MaterialTheme.shapes.large)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LEFT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (isLive && side == LeanSide.LEFT) ApexCyanAccent else ApexTextSecondary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                )

                val (chipText, chipColor) = when {
                    esp32Status == Esp32ConnectionStatus.CONNECTED && leanState.source == LeanSource.ESP32_MPU6050 -> {
                        val name = esp32DeviceName?.take(12) ?: "MPU6050"
                        Pair("ESP32 · $name", ApexTealPositive)
                    }
                    esp32Status == Esp32ConnectionStatus.CONNECTING -> {
                        Pair("CONNECTING ESP32...", ApexBlueAccent)
                    }
                    !leanState.isSensorSupported -> {
                        Pair("SENSOR UNAVAILABLE", ApexRedError)
                    }
                    !leanState.isInitialized -> {
                        Pair("INITIALIZING SENSOR", ApexBlueAccent)
                    }
                    leanState.isCalibrated && quality == LeanQuality.VALID -> {
                        Pair("CALIBRATED · LIVE", ApexTealPositive)
                    }
                    quality == LeanQuality.VALID -> {
                        Pair("LIVE · UNCALIBRATED", ApexCyanAccent)
                    }
                    else -> {
                        Pair("TILT ESTIMATE", ApexAmberWarning)
                    }
                }

                StatusChip(
                    text = chipText,
                    color = chipColor
                )

                Text(
                    text = "RIGHT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (isLive && side == LeanSide.RIGHT) ApexCyanAccent else ApexTextSecondary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Canvas arc gauge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Canvas(
                    modifier = Modifier
                        .size(204.dp, 102.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val radius = w / 2 - 14.dp.toPx()
                    val center = Offset(w / 2, h)

                    // Background Arc: from 180 to 360 (top half circle)
                    drawArc(
                        color = ApexBorder,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = Size(radius * 2, radius * 2),
                        style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Center Neutral Indicator Tick (at 270 deg / top dead center)
                    drawLine(
                        color = ApexTextSecondary,
                        start = Offset(center.x, center.y - radius - 8.dp.toPx()),
                        end = Offset(center.x, center.y - radius + 8.dp.toPx()),
                        strokeWidth = 2.dp.toPx()
                    )

                    // Active needle / arc
                    if (isLive && angleDeg >= 0.6) {
                        val angleOffset = angleDeg.coerceIn(0.0, 60.0).toFloat()
                        val sweep = when (side) {
                            LeanSide.RIGHT -> angleOffset
                            LeanSide.LEFT -> -angleOffset
                            LeanSide.NEUTRAL -> 0f
                        }
                        if (sweep != 0f) {
                            drawArc(
                                color = ApexCyanAccent,
                                startAngle = 270f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(center.x - radius, center.y - radius),
                                size = Size(radius * 2, radius * 2),
                                style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }
                }

                // Always display a numeric lean value (defaults to 0.0° before first reading)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 2.dp)
                ) {
                    val displayText = Formatters.formatLeanWithSide(angleDeg, side)
                    Text(
                        text = displayText,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                            color = if (isLive) ApexTextPrimary else ApexTextSecondary
                        )
                    )
                    Text(
                        text = if (leanState.isCalibrated) "LEAN ANGLE" else "LEAN ANGLE (LIVE)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ApexTextSecondary
                        )
                    )
                }
            }
        }
    }
}
