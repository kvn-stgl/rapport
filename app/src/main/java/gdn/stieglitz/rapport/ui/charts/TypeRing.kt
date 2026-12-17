package gdn.stieglitz.rapport.ui.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gdn.stieglitz.rapport.report.TypePalette
import gdn.stieglitz.rapport.report.TypeShare

/**
 * Ring chart of the time per activity type, with a figure in the middle.
 *
 * @param description read by screen readers instead of the drawing.
 */
@Composable
fun TypeRing(
    shares: List<TypeShare>,
    value: String,
    label: String,
    description: String,
    modifier: Modifier = Modifier,
    diameter: Dp = 168.dp,
    /** How much of the ring is drawn, 0 to 1, for the entrance. */
    progress: () -> Float = { 1f },
) {
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    Box(
        modifier.size(diameter).semantics(mergeDescendants = true) {
            contentDescription = description
        },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = size.minDimension * 0.13f
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)
            drawArc(track, 0f, 360f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
            // Flat ends with a small gap read as one ring split into parts, also for tiny shares
            val gap = if (shares.size > 1) 2.5f else 0f
            // The segments sweep in one after another, clockwise from the top
            val p = progress()
            var start = -90f
            shares.forEach { s ->
                val sweep = 360f * s.share
                val full = (sweep - gap).coerceAtLeast(0.5f)
                // While sweeping in, cut each arc at the front; once done, draw them whole
                val visible = if (p >= 1f) full else full.coerceAtMost(360f * p - (start + 90f + gap / 2))
                if (visible > 0f) {
                    drawArc(
                        Color(TypePalette.argb(s.type)),
                        start + gap / 2,
                        visible,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(stroke),
                    )
                }
                start += sweep
            }
        }
        Column(Modifier.padding(diameter * 0.2f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = MaterialTheme.typography.titleLarge.fontSize),
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = MaterialTheme.typography.labelSmall.fontSize),
            )
        }
    }
}
