package gdn.stieglitz.rapport.ui.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import gdn.stieglitz.rapport.domain.DaySummary
import gdn.stieglitz.rapport.report.ChartScale
import gdn.stieglitz.rapport.report.TypePalette
import gdn.stieglitz.rapport.ui.Fmt

/**
 * Stacked bars of the active minutes per day, one color per activity type.
 * The PDF draws the same chart from [ChartScale], so both agree.
 */
@Composable
fun DayBarChart(
    days: List<DaySummary>,
    fmt: Fmt,
    description: String,
    modifier: Modifier = Modifier,
    /** Growth of the bars, 0 to 1, for the entrance. */
    progress: () -> Float = { 1f },
) {
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val emptyColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val scale = remember(days) { ChartScale.forMinutes(days.maxOfOrNull { it.totalDuration.inWholeMinutes } ?: 0) }
    val labels =
        remember(days, fmt) {
            days.mapIndexed { i, d -> if (ChartScale.showDayLabel(i, days.size)) fmt.chartDayLabel(d.date, days.size) else null }
        }

    Canvas(
        modifier
            .fillMaxWidth()
            .height(180.dp)
            .semantics { contentDescription = description },
    ) {
        // Sized from the measured labels, so large font sizes do not run into the bars
        val tickLabels = scale.ticks.filter { it > 0 }.associateWith { textMeasurer.measure(fmt.chartMinutes(it), labelStyle) }
        val axisWidth = maxOf(36.dp.toPx(), (tickLabels.values.maxOfOrNull { it.size.width } ?: 0) + 6.dp.toPx())
        val labelHeight = maxOf(20.dp.toPx(), textMeasurer.measure("0", labelStyle).size.height + 4.dp.toPx())
        val chartHeight = size.height - labelHeight
        val chartWidth = size.width - axisWidth
        val slot = chartWidth / days.size.coerceAtLeast(1)
        val barWidth = (slot * 0.62f).coerceAtMost(28.dp.toPx())
        val radius = CornerRadius(barWidth / 4, barWidth / 4)

        // Grid lines with minute labels
        scale.ticks.forEach { tick ->
            val y = chartHeight * (1 - tick.toFloat() / scale.max)
            drawLine(
                gridColor,
                Offset(axisWidth, y),
                Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = if (tick == 0L) null else PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
            )
            tickLabels[tick]?.let { layout -> drawText(layout, topLeft = Offset(0f, y - layout.size.height / 2f)) }
        }

        // Bars grow from the axis one shortly after another
        val p = progress()
        val step = minOf(0.06f, 0.4f / days.size.coerceAtLeast(1))
        days.forEachIndexed { i, day ->
            val grow = ((p - i * step) / (1 - (days.size - 1) * step)).coerceIn(0f, 1f)
            val x = axisWidth + slot * i + (slot - barWidth) / 2
            var top = chartHeight
            if (day.durationByType.isEmpty()) {
                drawRoundRect(emptyColor, Offset(x, chartHeight - 3.dp.toPx()), Size(barWidth, 3.dp.toPx()), radius)
            }
            // Stack in a fixed type order so colors line up across days
            day.durationByType.entries.sortedBy { it.key.ordinal }.forEach { (type, duration) ->
                val h = chartHeight * duration.inWholeMinutes.toFloat() / scale.max * grow
                top -= h
                drawRoundRect(Color(TypePalette.argb(type)), Offset(x, top), Size(barWidth, h), radius)
            }
            labels[i]?.let { text ->
                val layout = textMeasurer.measure(text, labelStyle)
                drawText(layout, topLeft = Offset(x + barWidth / 2 - layout.size.width / 2f, chartHeight + 4.dp.toPx()))
            }
        }
    }
}
