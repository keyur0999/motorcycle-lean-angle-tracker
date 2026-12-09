package com.apexride.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexride.app.ui.theme.*

@Composable
fun TelemetryChart(
    title: String,
    dataPoints: List<Double?>,
    unit: String,
    lineColor: Color = ApexCyanAccent,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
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
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = ApexTextSecondary,
                        letterSpacing = 1.sp
                    )
                )
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = lineColor
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (dataPoints.isEmpty() || dataPoints.all { it == null }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    Text(
                        text = "No samples recorded",
                        style = MaterialTheme.typography.bodyMedium.copy(color = ApexTextSecondary)
                    )
                }
            } else {
                val nonNull = dataPoints.filterNotNull()
                val maxValue = (nonNull.maxOrNull() ?: 1.0).coerceAtLeast(1.0)

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                ) {
                    val w = size.width
                    val h = size.height

                    // Grid lines (horizontal baseline and midpoint)
                    drawLine(
                        color = ApexBorder,
                        start = Offset(0f, h),
                        end = Offset(w, h),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = ApexBorder.copy(alpha = 0.5f),
                        start = Offset(0f, h / 2),
                        end = Offset(w, h / 2),
                        strokeWidth = 1.dp.toPx()
                    )

                    val dx = if (dataPoints.size > 1) w / (dataPoints.size - 1) else w
                    var currentPath = Path()
                    var inSegment = false

                    for (i in dataPoints.indices) {
                        val pt = dataPoints[i]
                        val x = i * dx
                        if (pt != null) {
                            val y = h - ((pt / maxValue).toFloat() * h).coerceIn(0f, h)
                            if (!inSegment) {
                                currentPath.moveTo(x, y)
                                inSegment = true
                            } else {
                                currentPath.lineTo(x, y)
                            }
                        } else {
                            if (inSegment) {
                                drawPath(
                                    path = currentPath,
                                    color = lineColor,
                                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                                )
                                currentPath = Path()
                                inSegment = false
                            }
                        }
                    }

                    if (inSegment) {
                        drawPath(
                            path = currentPath,
                            color = lineColor,
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
            }
        }
    }
}
