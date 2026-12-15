package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TelemetryNumberMedium
import com.example.ui.theme.TelemetryNumberSmall

@Composable
fun LtrMetricText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = TelemetryNumberMedium,
    color: Color = MaterialTheme.colorScheme.onSurface,
    maxLines: Int = 1
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            text = text,
            modifier = modifier,
            style = style,
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TelemetryCard(
    modifier: Modifier = Modifier,
    containerColor: Color = ObsidianSurface,
    borderColor: Color = ObsidianBorder.copy(alpha = 0.7f),
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun StatusPillBadge(
    label: String,
    color: Color,
    pulsing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val pulseAlpha = if (pulsing) {
        val transition = rememberInfiniteTransition(label = "pulse_badge")
        val alpha by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_alpha"
        )
        alpha
    } else {
        1f
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.38f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = pulseAlpha))
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun RadialArcGauge(
    progress: Float,
    accentColor: Color,
    centerValue: String,
    centerSubtitle: String? = null,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 8.dp
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "radial_gauge_progress"
    )
    val trackColor = ObsidianBorder.copy(alpha = 0.5f)

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f + 2f
            val arcSize = Size(
                width = (size.width - inset * 2f).coerceAtLeast(1f),
                height = (size.height - inset * 2f).coerceAtLeast(1f)
            )
            val topLeft = Offset(inset, inset)
            val startAngle = 135f
            val totalSweep = 270f

            // Background arc track
            drawArc(
                color = trackColor,
                startAngle = startAngle,
                sweepAngle = totalSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Soft glow halo
            if (animatedProgress > 0.01f) {
                drawArc(
                    color = accentColor.copy(alpha = 0.22f),
                    startAngle = startAngle,
                    sweepAngle = totalSweep * animatedProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx * 1.9f, cap = StrokeCap.Round)
                )

                // Crisp foreground arc
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to accentColor.copy(alpha = 0.7f),
                        0.6f to accentColor,
                        1.0f to accentColor.copy(alpha = 0.9f)
                    ),
                    startAngle = startAngle,
                    sweepAngle = totalSweep * animatedProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            LtrMetricText(
                text = centerValue,
                style = TelemetryNumberMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (centerSubtitle != null) {
                Text(
                    text = centerSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun LiveOscilloscopeChart(
    primarySeries: List<Float>,
    primaryColor: Color,
    secondarySeries: List<Float>? = null,
    secondaryColor: Color = Color.Transparent,
    fixedMaxValue: Float? = null,
    modifier: Modifier = Modifier
) {
    val gridColor = ObsidianBorder.copy(alpha = 0.35f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Draw subtle precision oscilloscope gridlines
        val horizontalLines = 4
        for (i in 0..horizontalLines) {
            val y = (h / horizontalLines) * i
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1f
            )
        }
        val verticalLines = 6
        for (i in 1 until verticalLines) {
            val x = (w / verticalLines) * i
            drawLine(
                color = gridColor.copy(alpha = 0.22f),
                start = Offset(x, 0f),
                end = Offset(x, h),
                strokeWidth = 1f
            )
        }

        val combinedMax = fixedMaxValue ?: run {
            val m1 = primarySeries.maxOrNull() ?: 0f
            val m2 = secondarySeries?.maxOrNull() ?: 0f
            maxOf(m1, m2, 10f) * 1.18f
        }

        fun drawTrace(values: List<Float>, color: Color, fillArea: Boolean) {
            if (values.size < 2) return
            val stepX = w / (values.size - 1).coerceAtLeast(1)
            val linePath = Path()
            val fillPath = Path()

            values.forEachIndexed { idx, value ->
                val x = idx * stepX
                val ratio = (value / combinedMax).coerceIn(0f, 1f)
                val y = h - (ratio * (h - 14f)) - 7f
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    val prevX = (idx - 1) * stepX
                    val prevRatio = (values[idx - 1] / combinedMax).coerceIn(0f, 1f)
                    val prevY = h - (prevRatio * (h - 14f)) - 7f
                    val midX = (prevX + x) / 2f
                    linePath.cubicTo(midX, prevY, midX, y, x, y)
                    fillPath.cubicTo(midX, prevY, midX, y, x, y)
                }
                if (idx == values.lastIndex) {
                    fillPath.lineTo(x, h)
                    fillPath.close()
                }
            }

            if (fillArea) {
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(color.copy(alpha = 0.28f), color.copy(alpha = 0.0f)),
                        startY = 0f,
                        endY = h
                    )
                )
            }

            drawPath(
                path = linePath,
                color = color,
                style = Stroke(
                    width = 2.6.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Live terminal pulse node
            val lastRatio = (values.last() / combinedMax).coerceIn(0f, 1f)
            val lastY = h - (lastRatio * (h - 14f)) - 7f
            drawCircle(
                color = color.copy(alpha = 0.28f),
                radius = 7.dp.toPx(),
                center = Offset(w, lastY)
            )
            drawCircle(
                color = color,
                radius = 3.5.dp.toPx(),
                center = Offset(w, lastY)
            )
        }

        if (secondarySeries != null) {
            drawTrace(secondarySeries, secondaryColor, fillArea = false)
        }
        drawTrace(primarySeries, primaryColor, fillArea = true)
    }
}

@Composable
fun SegmentedBreakdownBar(
    segments: List<Pair<Float, Color>>,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp
) {
    val total = segments.sumOf { it.first.toDouble() }.toFloat().coerceAtLeast(0.001f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(999.dp))
            .background(ObsidianBorder.copy(alpha = 0.45f)),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        segments.forEach { (value, color) ->
            val weight = (value / total).coerceIn(0f, 1f)
            if (weight > 0.005f) {
                Box(
                    modifier = Modifier
                        .weight(weight)
                        .fillMaxSize()
                        .background(color)
                )
            }
        }
    }
}

@Composable
fun MetricKeyValueRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    isNumericLtr: Boolean = true,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(8.dp))
        if (isNumericLtr) {
            LtrMetricText(
                text = value,
                style = TelemetryNumberSmall,
                color = valueColor
            )
        } else {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
