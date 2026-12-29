package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.model.SpectrumFrame
import com.example.model.VisualizerStyle
import com.example.ui.theme.ArewaGold
import com.example.ui.theme.BroadcastEmerald
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.OnAirCrimson
import com.example.ui.theme.RadiantAmber
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Multi-mode real-time FFT spectrum analyzer canvas driven directly by live PCM audio frames
 * from SpectrumAudioProcessor, with a graceful ambient standby wave when idle or buffering.
 */
@Composable
fun SpectrumVisualizer(
    frame: SpectrumFrame,
    isPlaying: Boolean,
    isConnecting: Boolean,
    style: VisualizerStyle,
    dimFactor: Float = 1f,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "spectrum_phase")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isConnecting) 1600 else 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "idle_wave_phase",
    )

    val gold = ArewaGold.copy(alpha = dimFactor)
    val amber = RadiantAmber.copy(alpha = dimFactor)
    val emerald = BroadcastEmerald.copy(alpha = dimFactor)
    val emeraldLight = EmeraldGlow.copy(alpha = dimFactor)
    val crimson = OnAirCrimson.copy(alpha = dimFactor)
    val gridColor = HairlineBorder.copy(alpha = 0.45f * dimFactor)

    Canvas(modifier = modifier.fillMaxSize()) {
        val count = frame.bands.size.coerceAtLeast(1)
        val useLive = isPlaying && frame.isLiveAudio

        when (style) {
            VisualizerStyle.BARS -> drawClassicBars(
                frame = frame,
                bandCount = count,
                useLive = useLive,
                isConnecting = isConnecting,
                phase = phase,
                emerald = emerald,
                gold = gold,
                amber = amber,
                crimson = crimson,
                gridColor = gridColor,
            )

            VisualizerStyle.MIRROR_WAVE -> drawMirrorWave(
                frame = frame,
                bandCount = count,
                useLive = useLive,
                isConnecting = isConnecting,
                phase = phase,
                emerald = emeraldLight,
                gold = gold,
                amber = amber,
                gridColor = gridColor,
            )

            VisualizerStyle.LED_MATRIX -> drawLedMatrix(
                frame = frame,
                bandCount = count,
                useLive = useLive,
                isConnecting = isConnecting,
                phase = phase,
                emerald = emerald,
                gold = gold,
                crimson = crimson,
            )

            VisualizerStyle.RADIAL_HALO -> drawRadialHalo(
                frame = frame,
                bandCount = count,
                useLive = useLive,
                isConnecting = isConnecting,
                phase = phase,
                emerald = emerald,
                gold = gold,
                amber = amber,
                crimson = crimson,
                dimFactor = dimFactor,
            )
        }
    }
}

private fun sampleDisplayLevel(
    frame: SpectrumFrame,
    index: Int,
    count: Int,
    useLive: Boolean,
    isConnecting: Boolean,
    phase: Float,
): Float {
    if (useLive) {
        return frame.bands[index].coerceIn(0.03f, 1f)
    }
    val norm = index.toFloat() / count.coerceAtLeast(1)
    return if (isConnecting) {
        (0.14f + 0.16f * (0.5f + 0.5f * sin(phase * 2.2f - norm * 5.2f))).coerceIn(0.04f, 0.45f)
    } else {
        (0.06f + 0.055f * (0.5f + 0.5f * sin(phase + norm * 6.5f)) +
            0.03f * (0.5f + 0.5f * cos(phase * 0.7f - norm * 10.5f))).coerceIn(0.03f, 0.22f)
    }
}

private fun DrawScope.drawClassicBars(
    frame: SpectrumFrame,
    bandCount: Int,
    useLive: Boolean,
    isConnecting: Boolean,
    phase: Float,
    emerald: Color,
    gold: Color,
    amber: Color,
    crimson: Color,
    gridColor: Color,
) {
    // Subtle studio dB reference lines
    for (row in 1..3) {
        val y = size.height * (row / 4f)
        drawLine(
            color = gridColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1f,
        )
    }

    val gap = size.width * 0.01f
    val totalGap = gap * (bandCount - 1)
    val barWidth = ((size.width - totalGap) / bandCount).coerceAtLeast(2f)
    val corner = CornerRadius(barWidth / 2f, barWidth / 2f)

    val barBrush = Brush.verticalGradient(
        colors = listOf(crimson, amber, gold, emerald),
        startY = 0f,
        endY = size.height,
    )

    for (i in 0 until bandCount) {
        val level = sampleDisplayLevel(frame, i, bandCount, useLive, isConnecting, phase)
        val barHeight = (level * size.height * 0.92f).coerceAtLeast(4f)
        val x = i * (barWidth + gap)
        val top = size.height - barHeight

        drawRoundRect(
            brush = barBrush,
            topLeft = Offset(x, top),
            size = Size(barWidth, barHeight),
            cornerRadius = corner,
        )

        if (useLive) {
            val peak = frame.peaks[i].coerceIn(level, 1f)
            val peakY = (size.height - peak * size.height * 0.92f - 5f).coerceAtLeast(2f)
            drawRoundRect(
                color = amber.copy(alpha = amber.alpha * 0.92f),
                topLeft = Offset(x, peakY),
                size = Size(barWidth, 3.5f),
                cornerRadius = CornerRadius(2f, 2f),
            )
        }
    }
}

private fun DrawScope.drawMirrorWave(
    frame: SpectrumFrame,
    bandCount: Int,
    useLive: Boolean,
    isConnecting: Boolean,
    phase: Float,
    emerald: Color,
    gold: Color,
    amber: Color,
    gridColor: Color,
) {
    val midY = size.height / 2f
    drawLine(
        color = gridColor,
        start = Offset(0f, midY),
        end = Offset(size.width, midY),
        strokeWidth = 1.2f,
    )

    val gap = size.width * 0.011f
    val totalGap = gap * (bandCount - 1)
    val barWidth = ((size.width - totalGap) / bandCount).coerceAtLeast(2f)
    val corner = CornerRadius(barWidth / 2f, barWidth / 2f)

    for (i in 0 until bandCount) {
        val level = sampleDisplayLevel(frame, i, bandCount, useLive, isConnecting, phase)
        val halfHeight = (level * size.height * 0.44f).coerceAtLeast(2.5f)
        val x = i * (barWidth + gap)
        val t = i.toFloat() / bandCount.coerceAtLeast(1)
        val barColor = when {
            t < 0.35f -> emerald
            t < 0.7f -> gold
            else -> amber
        }

        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(barColor, barColor.copy(alpha = barColor.alpha * 0.4f), barColor),
                startY = midY - halfHeight,
                endY = midY + halfHeight,
            ),
            topLeft = Offset(x, midY - halfHeight),
            size = Size(barWidth, halfHeight * 2f),
            cornerRadius = corner,
        )
    }
}

private fun DrawScope.drawLedMatrix(
    frame: SpectrumFrame,
    bandCount: Int,
    useLive: Boolean,
    isConnecting: Boolean,
    phase: Float,
    emerald: Color,
    gold: Color,
    crimson: Color,
) {
    val rows = 14
    val colGap = size.width * 0.008f
    val rowGap = size.height * 0.025f
    val cellW = ((size.width - colGap * (bandCount - 1)) / bandCount).coerceAtLeast(2f)
    val cellH = ((size.height - rowGap * (rows - 1)) / rows).coerceAtLeast(2f)
    val corner = CornerRadius(cellH * 0.28f, cellH * 0.28f)

    for (c in 0 until bandCount) {
        val level = sampleDisplayLevel(frame, c, bandCount, useLive, isConnecting, phase)
        val litRows = (level * rows).toInt().coerceIn(if (useLive) 1 else 1, rows)
        val peakRow = if (useLive) ((frame.peaks[c] * rows).toInt()).coerceIn(0, rows - 1) else -1
        val x = c * (cellW + colGap)

        for (r in 0 until rows) {
            val y = size.height - (r + 1) * cellH - r * rowGap
            val rowFraction = r.toFloat() / rows
            val baseColor = when {
                rowFraction >= 0.8f -> crimson
                rowFraction >= 0.5f -> gold
                else -> emerald
            }
            val isLit = r < litRows || r == peakRow
            drawRoundRect(
                color = if (isLit) baseColor else baseColor.copy(alpha = 0.09f),
                topLeft = Offset(x, y),
                size = Size(cellW, cellH),
                cornerRadius = corner,
            )
        }
    }
}

private fun DrawScope.drawRadialHalo(
    frame: SpectrumFrame,
    bandCount: Int,
    useLive: Boolean,
    isConnecting: Boolean,
    phase: Float,
    emerald: Color,
    gold: Color,
    amber: Color,
    crimson: Color,
    dimFactor: Float,
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val maxRadius = min(size.width, size.height) * 0.44f
    val innerRadius = maxRadius * 0.54f
    val spokeCount = bandCount * 2

    // Ambient energy halo glow
    val glowStrength = (if (useLive) 0.14f + frame.rmsLevel * 0.26f else 0.08f) * dimFactor
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(gold.copy(alpha = glowStrength), Color.Transparent),
            center = center,
            radius = maxRadius * 1.15f,
        ),
        radius = maxRadius * 1.15f,
        center = center,
    )

    // Subtle concentric ring guides
    drawCircle(
        color = emerald.copy(alpha = 0.22f),
        radius = innerRadius * 0.94f,
        center = center,
        style = Stroke(width = 1.5f),
    )

    val strokeWidth = (2.0 * PI * innerRadius / spokeCount * 0.48).toFloat().coerceIn(3f, 9f)
    for (i in 0 until spokeCount) {
        val bandIndex = if (i < bandCount) i else (spokeCount - 1 - i)
        val level = sampleDisplayLevel(frame, bandIndex, bandCount, useLive, isConnecting, phase)
        val spokeLen = level * (maxRadius - innerRadius) * 1.05f + 4f

        val angle = (i.toFloat() / spokeCount) * (2f * PI.toFloat()) - (PI.toFloat() / 2f) + (phase * 0.08f)
        val cosA = cos(angle)
        val sinA = sin(angle)

        val start = Offset(center.x + innerRadius * cosA, center.y + innerRadius * sinA)
        val end = Offset(center.x + (innerRadius + spokeLen) * cosA, center.y + (innerRadius + spokeLen) * sinA)

        val color = when {
            level > 0.78f -> crimson
            bandIndex < bandCount / 3 -> emerald
            bandIndex < (bandCount * 2) / 3 -> gold
            else -> amber
        }

        drawLine(
            color = color,
            start = start,
            end = end,
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
    }
}
