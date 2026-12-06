package com.cs407.studytrace.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cs407.studytrace.ui.theme.LocalAccentGradient
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A thin cyan -> mint -> yellow line, shown under the top bar of the main screens (T-40). */
@Composable
fun AccentGradientLine(modifier: Modifier = Modifier, thickness: Dp = 3.dp) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness)
            .background(Brush.horizontalGradient(LocalAccentGradient.current)),
    )
}

/** A rounded progress bar that fills from cyan toward yellow (T-40). progress runs from 0 to 1. */
@Composable
fun GradientProgressBar(progress: Float, modifier: Modifier = Modifier, height: Dp = 8.dp) {
    val colors = LocalAccentGradient.current
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val filled = progress.coerceIn(0f, 1f)
    Canvas(modifier = modifier.fillMaxWidth().height(height)) {
        val corner = CornerRadius(size.height / 2, size.height / 2)
        drawRoundRect(trackColor, cornerRadius = corner)
        if (filled <= 0f) return@Canvas
        // The gradient spans the whole bar, so the color at the end shows how close the goal is
        drawRoundRect(
            brush = Brush.horizontalGradient(colors, startX = 0f, endX = size.width),
            size = Size(maxOf(size.width * filled, size.height), size.height),
            cornerRadius = corner,
        )
    }
}

/**
 * A progress ring whose filled part fades from cyan through mint to yellow (T-40).
 * progress runs from 0 (empty) to 1 (full); the ring starts at the top and fills clockwise,
 * so a nearly full ring ends in yellow and a short one is still mostly cyan.
 */
@Composable
fun GradientProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 10.dp,
    // outlineVariant rather than surfaceVariant, which is almost the same color as the cards in light mode
    trackColor: Color = MaterialTheme.colorScheme.outlineVariant,
) {
    val colors = LocalAccentGradient.current
    val filled = progress.coerceIn(0f, 1f)
    Canvas(modifier = modifier) {
        val stroke = strokeWidth.toPx()
        val radius = (size.minDimension - stroke) / 2
        val topLeft = Offset(center.x - radius, center.y - radius)
        val arcSize = Size(radius * 2, radius * 2)

        // Empty track
        drawArc(trackColor, 0f, 360f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
        if (filled <= 0f) return@Canvas

        // Sweep gradients and arcs start at 3 o'clock, so turn the canvas to start at 12 o'clock
        rotate(-90f) {
            drawArc(
                brush = Brush.sweepGradient(colors, center = center),
                startAngle = 0f,
                sweepAngle = 360f * filled,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Butt),
            )
        }

        // Round ends drawn as dots in the arc's own color at each end, so the start stays cyan
        // instead of picking up yellow from the end of the gradient
        drawCircle(colors.first(), radius = stroke / 2, center = pointOnRing(center, radius, 0f))
        drawCircle(gradientColorAt(colors, filled), radius = stroke / 2, center = pointOnRing(center, radius, filled))
    }
}

// The point on the ring a given fraction of the way round, clockwise from 12 o'clock
private fun pointOnRing(center: Offset, radius: Float, fraction: Float): Offset {
    val angle = 2 * PI * fraction
    return Offset(center.x + radius * sin(angle).toFloat(), center.y - radius * cos(angle).toFloat())
}

// The gradient's color a given fraction of the way along it, with its colors evenly spaced
private fun gradientColorAt(colors: List<Color>, fraction: Float): Color {
    if (colors.size == 1) return colors.first()
    val position = fraction.coerceIn(0f, 1f) * (colors.size - 1)
    val index = position.toInt().coerceAtMost(colors.size - 2)
    return lerp(colors[index], colors[index + 1], position - index)
}
