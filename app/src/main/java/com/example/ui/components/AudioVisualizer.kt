package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import kotlin.math.PI
import kotlin.math.sin

fun formatDurationMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    return "%d:%02d".format(mins, secs)
}

fun formatDurationSec(seconds: Int): String {
    val mins = seconds.coerceAtLeast(0) / 60
    val secs = seconds.coerceAtLeast(0) % 60
    return "%d:%02d".format(mins, secs)
}

@Composable
fun LiveSpectrumVisualizer(
    isPlaying: Boolean,
    barCount: Int = 24,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "spectrum_anim")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spectrum_phase"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    Canvas(modifier = modifier) {
        val totalWidth = size.width
        val totalHeight = size.height
        if (totalWidth <= 0f || totalHeight <= 0f || barCount <= 0) return@Canvas

        val gap = totalWidth * 0.018f
        val barWidth = ((totalWidth - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)

        val brush = Brush.horizontalGradient(
            colors = listOf(primaryColor, tertiaryColor, secondaryColor)
        )

        for (i in 0 until barCount) {
            val normalizedPos = i.toFloat() / barCount
            val amp = if (isPlaying) {
                val w1 = 0.5f + 0.5f * sin(phase + i * 0.55f)
                val w2 = 0.5f + 0.5f * sin(phase * 1.7f - i * 0.35f)
                (0.22f + 0.78f * (w1 * 0.6f + w2 * 0.4f))
            } else {
                0.16f + 0.12f * (0.5f + 0.5f * sin(i * 0.7f))
            }
            val barHeight = (totalHeight * amp).coerceAtLeast(barWidth)
            val x = i * (barWidth + gap)
            val y = (totalHeight - barHeight) / 2f

            drawRoundRect(
                brush = brush,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                alpha = if (isPlaying) 0.92f else 0.4f + normalizedPos * 0.15f
            )
        }
    }
}
