package com.dersspor.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Basit dikey çubuk grafik. highlightIndex'teki çubuk koyu, diğerleri açık renkte. */
@Composable
fun BarChart(
    values: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    valueLabels: List<String>? = null,
    highlightIndex: Int = -1,
    height: Dp = 120.dp,
) {
    val barColor = MaterialTheme.colorScheme.primary
    val dimColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    val track = MaterialTheme.colorScheme.surfaceVariant
    val max = (values.maxOrNull() ?: 0f).coerceAtLeast(1f)
    Column(modifier.fillMaxWidth()) {
        if (valueLabels != null) {
            Row(Modifier.fillMaxWidth()) {
                valueLabels.forEach {
                    Text(
                        it,
                        Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val n = values.size
            if (n == 0) return@Canvas
            val slot = size.width / n
            val bw = slot * 0.55f
            val radius = CornerRadius(10f, 10f)
            values.forEachIndexed { i, v ->
                val x = slot * i + (slot - bw) / 2f
                drawRoundRect(track, topLeft = Offset(x, 0f), size = Size(bw, size.height), cornerRadius = radius)
                val h = size.height * (v / max)
                if (h > 0f) {
                    drawRoundRect(
                        color = if (i == highlightIndex || highlightIndex < 0) barColor else dimColor,
                        topLeft = Offset(x, size.height - h),
                        size = Size(bw, h),
                        cornerRadius = radius,
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            labels.forEach {
                Text(
                    it,
                    Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Basit çizgi grafik (örn. bir hareketteki en yüksek kilo). */
@Composable
fun LineChart(points: List<Float>, modifier: Modifier = Modifier, height: Dp = 160.dp) {
    val color = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier.fillMaxWidth().height(height)) {
        if (points.isEmpty()) return@Canvas
        val min = points.min()
        val max = points.max()
        val range = if (max - min > 0f) max - min else 1f
        val pad = 14f
        val w = size.width - 2 * pad
        val h = size.height - 2 * pad

        fun pt(i: Int): Offset {
            val x = if (points.size == 1) size.width / 2f else pad + w * i / (points.size - 1)
            val y = pad + h * (1f - (points[i] - min) / range)
            return Offset(x, y)
        }

        for (g in 0..3) {
            val y = pad + h * g / 3f
            drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 2f)
        }
        val path = Path()
        points.indices.forEach { i ->
            val p = pt(i)
            if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        drawPath(path, color, style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        points.indices.forEach { i ->
            drawCircle(color, radius = 9f, center = pt(i))
            drawCircle(Color.White, radius = 4.5f, center = pt(i))
        }
    }
}
