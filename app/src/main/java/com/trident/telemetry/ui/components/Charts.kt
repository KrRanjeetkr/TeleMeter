package com.trident.telemetry.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.trident.telemetry.ui.theme.AccentBlue
import com.trident.telemetry.ui.theme.AccentCyan
import com.trident.telemetry.ui.theme.AccentEmerald
import com.trident.telemetry.ui.theme.CardElevated2

/**
 * Minimal smooth sparkline with a soft gradient fill underneath.
 */
@Composable
fun Sparkline(
    values: List<Float>,
    modifier: Modifier = Modifier,
    color: Color = AccentEmerald,
    strokeWidth: Dp = 2.dp
) {
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val max = (values.maxOrNull() ?: 0f)
        val min = (values.minOrNull() ?: 0f)
        val range = (max - min).takeIf { it > 0f } ?: 1f
        val stepX = size.width / (values.size - 1)

        fun pointAt(i: Int): Offset {
            val x = stepX * i
            val norm = (values[i] - min) / range
            val y = size.height - (norm * size.height)
            return Offset(x, y)
        }

        val line = Path()
        val fill = Path()
        line.moveTo(pointAt(0).x, pointAt(0).y)
        fill.moveTo(0f, size.height)
        fill.lineTo(pointAt(0).x, pointAt(0).y)

        for (i in 1 until values.size) {
            val prev = pointAt(i - 1)
            val curr = pointAt(i)
            val midX = (prev.x + curr.x) / 2f
            line.cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
            fill.cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
        }
        fill.lineTo(size.width, size.height)
        fill.close()

        drawPath(
            path = fill,
            brush = Brush.verticalGradient(
                listOf(color.copy(alpha = 0.28f), Color.Transparent)
            )
        )
        drawPath(
            path = line,
            color = color,
            style = Stroke(width = strokeWidth.toPx())
        )
    }
}

/**
 * Canvas donut chart. [slices] are (color, fraction) where fractions should sum to <= 1.
 */
@Composable
fun DonutChart(
    slices: List<Pair<Color, Float>>,
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    strokeWidth: Dp = 18.dp,
    center: @Composable (() -> Unit)? = null
) {
    Box(modifier = modifier.size(size), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            val topLeft = Offset(inset, inset)

            // Track ring.
            drawArc(
                color = CardElevated2,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke)
            )

            var startAngle = -90f
            slices.forEach { (color, fraction) ->
                val sweep = (fraction.coerceIn(0f, 1f)) * 360f
                if (sweep <= 0f) return@forEach
                drawArc(
                    color = color,
                    startAngle = startAngle,
                    sweepAngle = sweep - 1.5f, // tiny gap between slices
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                )
                startAngle += sweep
            }
        }
        center?.invoke()
    }
}

/**
 * Dual-series hourly chart: vertical blue bars for screen time + a glowing cyan Bézier
 * curve for temperature. Each series is normalized to its own max.
 *
 * @param screenTimeMs 24 hourly buckets.
 * @param tempCelsius  24 hourly temperatures (0 == no reading; skipped from the curve).
 * @param fromHour/toHour inclusive window to render (e.g. 8..22 or 0..23).
 */
@Composable
fun HourlyScreenTempChart(
    screenTimeMs: List<Long>,
    tempCelsius: List<Float>,
    modifier: Modifier = Modifier,
    fromHour: Int = 0,
    toHour: Int = 23,
    barColor: Color = AccentBlue,
    tempColor: Color = AccentCyan
) {
    Canvas(modifier = modifier) {
        val start = fromHour.coerceIn(0, 23)
        val end = toHour.coerceIn(start, 23)
        val count = end - start + 1
        if (count <= 0) return@Canvas

        val window = (start..end)
        val maxScreen = window.maxOf { screenTimeMs.getOrElse(it) { 0L } }
            .coerceAtLeast(1L).toFloat()
        val tempsInWindow = window.map { tempCelsius.getOrElse(it) { 0f } }.filter { it > 0f }
        val maxTemp = (tempsInWindow.maxOrNull() ?: 1f)
        val minTemp = (tempsInWindow.minOrNull() ?: 0f)
        val tempRange = (maxTemp - minTemp).takeIf { it > 0.5f } ?: 1f

        val slotWidth = size.width / count
        val barWidth = slotWidth * 0.5f
        val bottom = size.height
        val topPad = size.height * 0.12f

        // Bars (screen time).
        window.forEachIndexed { idx, hour ->
            val value = screenTimeMs.getOrElse(hour) { 0L }.toFloat()
            val norm = value / maxScreen
            val barHeight = norm * (bottom - topPad)
            val left = slotWidth * idx + (slotWidth - barWidth) / 2f
            drawBar(left, bottom - barHeight, barWidth, barHeight, barColor)
        }

        // Temperature Bézier curve + glow.
        val tempPoints = window.mapIndexedNotNull { idx, hour ->
            val t = tempCelsius.getOrElse(hour) { 0f }
            if (t <= 0f) return@mapIndexedNotNull null
            val x = slotWidth * idx + slotWidth / 2f
            val norm = (t - minTemp) / tempRange
            val y = (bottom - topPad) - norm * (bottom - topPad) * 0.85f + topPad * 0.3f
            Offset(x, y)
        }

        if (tempPoints.size >= 2) {
            val path = Path()
            path.moveTo(tempPoints.first().x, tempPoints.first().y)
            for (i in 1 until tempPoints.size) {
                val prev = tempPoints[i - 1]
                val curr = tempPoints[i]
                val midX = (prev.x + curr.x) / 2f
                path.cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
            }
            // Glow underlay.
            drawPath(
                path = path,
                color = tempColor.copy(alpha = 0.25f),
                style = Stroke(width = 9.dp.toPx())
            )
            drawPath(
                path = path,
                color = tempColor,
                style = Stroke(width = 2.5.dp.toPx())
            )
            tempPoints.forEach { p ->
                drawCircle(tempColor, radius = 3.dp.toPx(), center = p)
            }
        }
    }
}

private fun DrawScope.drawBar(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    color: Color
) {
    val radius = (width / 2f).coerceAtMost(height / 2f).coerceAtLeast(0f)
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(color, color.copy(alpha = 0.45f))),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius)
    )
}

/**
 * Simple vertical bar series for the Analytics daily charts.
 */
@Composable
fun BarSeriesChart(
    values: List<Float>,
    modifier: Modifier = Modifier,
    color: Color = AccentCyan
) {
    Canvas(modifier = modifier) {
        if (values.isEmpty()) return@Canvas
        val max = (values.maxOrNull() ?: 0f).coerceAtLeast(1f)
        val slot = size.width / values.size
        val barWidth = slot * 0.55f
        val bottom = size.height
        val topPad = size.height * 0.1f
        values.forEachIndexed { i, v ->
            val norm = v / max
            val h = norm * (bottom - topPad)
            val left = slot * i + (slot - barWidth) / 2f
            drawBar(left, bottom - h, barWidth, h, color)
        }
    }
}

/**
 * Two-series grouped bar chart (e.g. Wi-Fi vs mobile per day).
 */
@Composable
fun GroupedBarChart(
    seriesA: List<Float>,
    seriesB: List<Float>,
    modifier: Modifier = Modifier,
    colorA: Color = AccentCyan,
    colorB: Color = AccentEmerald
) {
    Canvas(modifier = modifier) {
        val n = minOf(seriesA.size, seriesB.size)
        if (n == 0) return@Canvas
        val max = ((seriesA + seriesB).maxOrNull() ?: 0f).coerceAtLeast(1f)
        val slot = size.width / n
        val barWidth = slot * 0.3f
        val bottom = size.height
        val topPad = size.height * 0.1f
        for (i in 0 until n) {
            val ha = (seriesA[i] / max) * (bottom - topPad)
            val hb = (seriesB[i] / max) * (bottom - topPad)
            val base = slot * i + slot / 2f
            drawBar(base - barWidth - 2f, bottom - ha, barWidth, ha, colorA)
            drawBar(base + 2f, bottom - hb, barWidth, hb, colorB)
        }
    }
}

/**
 * Smooth line series (e.g. peak temperature history).
 */
@Composable
fun LineSeriesChart(
    values: List<Float>,
    modifier: Modifier = Modifier,
    color: Color = AccentCyan
) {
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val max = (values.maxOrNull() ?: 0f)
        val min = (values.minOrNull() ?: 0f)
        val range = (max - min).takeIf { it > 0f } ?: 1f
        val stepX = size.width / (values.size - 1)
        val topPad = size.height * 0.12f
        fun point(i: Int): Offset {
            val norm = (values[i] - min) / range
            val y = (size.height - topPad) - norm * (size.height - topPad * 2)
            return Offset(stepX * i, y)
        }
        val path = Path()
        path.moveTo(point(0).x, point(0).y)
        for (i in 1 until values.size) {
            val prev = point(i - 1)
            val curr = point(i)
            val midX = (prev.x + curr.x) / 2f
            path.cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
        }
        drawPath(path, color.copy(alpha = 0.25f), style = Stroke(width = 8.dp.toPx()))
        drawPath(path, color, style = Stroke(width = 2.5.dp.toPx()))
        for (i in values.indices) {
            drawCircle(color, radius = 3.dp.toPx(), center = point(i))
        }
    }
}
