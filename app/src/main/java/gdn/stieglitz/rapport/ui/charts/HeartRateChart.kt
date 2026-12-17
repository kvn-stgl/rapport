package gdn.stieglitz.rapport.ui.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import gdn.stieglitz.rapport.domain.HeartRateSample
import gdn.stieglitz.rapport.domain.HeartRateZones
import gdn.stieglitz.rapport.report.HeartRateCurve
import gdn.stieglitz.rapport.report.TypePalette
import kotlin.time.Instant

/** Heart rate over the activity, on faint bands for the five zones. */
@Composable
fun HeartRateChart(
    samples: List<HeartRateSample>,
    start: Instant,
    end: Instant,
    maxBpm: Int,
    description: String,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val lineColor = MaterialTheme.colorScheme.primary
    val curve = remember(samples, start, end, maxBpm) { HeartRateCurve.of(samples, start, end, maxBpm) }

    Canvas(
        modifier
            .fillMaxWidth()
            .height(160.dp)
            .semantics { contentDescription = description },
    ) {
        val axisWidth = 32.dp.toPx()
        val w = size.width - axisWidth
        val h = size.height
        fun y(bpm: Int) = h * (1 - (bpm - curve.minBpm).toFloat() / (curve.maxBpm - curve.minBpm))

        // Zone bands from zone 1 upwards
        val bounds = HeartRateZones.lowerBpm(maxBpm) + Int.MAX_VALUE
        for (zone in 1..HeartRateZones.COUNT) {
            val lo = bounds[zone - 1].coerceIn(curve.minBpm, curve.maxBpm)
            val hi = bounds[zone].coerceIn(curve.minBpm, curve.maxBpm)
            if (hi <= lo) continue
            drawRect(Color(TypePalette.zones[zone]).copy(alpha = 0.14f), Offset(axisWidth, y(hi)), Size(w, y(lo) - y(hi)))
        }
        curve.gridBpm.forEach { bpm ->
            val layout = textMeasurer.measure(bpm.toString(), labelStyle)
            drawText(layout, topLeft = Offset(0f, (y(bpm) - layout.size.height / 2f).coerceIn(0f, h - layout.size.height)))
        }
        // One path per run of samples; gaps (sensor off) stay empty
        curve.runs.forEach { run ->
            val path = Path()
            run.forEachIndexed { i, p ->
                val x = axisWidth + w * p.position
                if (i == 0) path.moveTo(x, y(p.bpm)) else path.lineTo(x, y(p.bpm))
            }
            drawPath(path, lineColor, style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round))
        }
    }
}
