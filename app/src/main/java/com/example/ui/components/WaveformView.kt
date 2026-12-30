package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GoonjTheme

@Composable
fun WaveformView(
    amplitudes: List<Float>,
    progress: Float,
    isLocked: Boolean = false,
    height: Dp = 36.dp,
    startColor: Color = GoonjTheme.colors.orange,
    endColor: Color = GoonjTheme.colors.teal,
    onSeek: ((Float) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val c = GoonjTheme.colors
    val bars = amplitudes.ifEmpty {
        listOf(0.3f, 0.6f, 0.8f, 0.5f, 0.9f, 0.4f, 0.7f, 0.55f, 0.85f, 0.45f, 0.68f, 0.36f)
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .alpha(if (isLocked) 0.42f else 1f)
            .then(
                if (onSeek != null && !isLocked) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            onSeek(frac)
                        }
                    }
                } else {
                    Modifier
                }
            ),
    ) {
        val count = bars.size
        if (count == 0) return@Canvas
        val gap = 3.dp.toPx()
        val totalGap = gap * (count - 1)
        val barWidth = ((size.width - totalGap) / count).coerceAtLeast(2.dp.toPx())
        val activeBrush = Brush.horizontalGradient(
            colors = listOf(startColor, endColor),
            startX = 0f,
            endX = size.width,
        )
        val inactiveColor = if (isLocked) c.waveformInactiveLocked else c.waveformInactive

        bars.forEachIndexed { index, rawAmp ->
            val amp = (if (isLocked) (rawAmp * 0.65f + 0.18f) else rawAmp).coerceIn(0.14f, 1.0f)
            val barHeight = size.height * amp
            val x = index * (barWidth + gap)
            val y = (size.height - barHeight) / 2f
            val barFraction = index.toFloat() / count.toFloat()
            val isActive = !isLocked && barFraction <= progress

            if (isActive) {
                drawRoundRect(
                    brush = activeBrush,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                )
            } else {
                drawRoundRect(
                    color = inactiveColor,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                )
            }
        }
    }
}
