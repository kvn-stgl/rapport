package gdn.stieglitz.rapport.ui.art

import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.VectorPainter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import gdn.stieglitz.rapport.domain.ActivityType
import gdn.stieglitz.rapport.report.TypePalette
import gdn.stieglitz.rapport.ui.icon
import gdn.stieglitz.rapport.ui.motion.rememberEntrance
import gdn.stieglitz.rapport.ui.motion.rememberReducedMotion
import gdn.stieglitz.rapport.ui.motion.swing

// Illustrations drawn in code: no bitmaps, sharp at any size, and they take their colors from
// the theme, so they follow dark mode and dynamic color. All are decorative (no semantics).

/** Hero of the connect screen: a report sheet with bars, a pulse line and activity badges. */
@Composable
fun ConnectIllustration(modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val badges = listOf(ActivityType.RUNNING, ActivityType.CYCLING, ActivityType.STRENGTH).associateWith { rememberVectorPainter(it.icon) }
    // Once, after the splash screen has faded: the sheet settles into its tilt and the
    // pulse line draws itself.
    // Then, until the screen goes: badges float and the heart beats softly.
    val enter = rememberEntrance(Unit, durationMillis = 1400, delayMillis = 350)
    val reduced = rememberReducedMotion()
    val loop = rememberInfiniteTransition(label = "connect")
    val floatA by loop.swing(0f, 1f, 2600, reduced, "floatA")
    val floatB by loop.swing(0f, 1f, 3100, reduced, "floatB")
    val floatC by loop.swing(0f, 1f, 2900, reduced, "floatC")
    val beat by loop.swing(1f, 1.12f, 650, reduced, "beat")
    val pulsePath = remember { Path() }
    val pulseMeasure = remember { PathMeasure() }
    Canvas(modifier.fillMaxWidth().aspectRatio(CONNECT_W / CONNECT_H)) {
        val e = enter.value
        inViewport(CONNECT_W, CONNECT_H) {
            // Backdrop: a soft glow and a few floating dots
            drawCircle(
                Brush.radialGradient(listOf(c.primaryContainer, c.primaryContainer.copy(alpha = 0f)), Offset(150f, 112f), 110f),
                110f,
                Offset(150f, 112f),
            )
            // Lighter in dark mode, where the container colors are deep and would weigh too much
            val dark = c.surface.luminance() < 0.5f
            drawCircle(c.tertiaryContainer.copy(alpha = if (dark) 0.45f else 0.8f), 30f, Offset(236f, 58f))
            drawCircle(c.primary.copy(alpha = 0.35f), 5f, Offset(48f, 50f))
            drawCircle(c.tertiary.copy(alpha = 0.45f), 4f, Offset(270f, 140f))
            drawCircle(c.primary.copy(alpha = 0.25f), 3f, Offset(36f, 160f))

            // Pulse line, partly hidden behind the sheet so it seems to run through it
            val pulse = Path().apply {
                moveTo(30f, 134f)
                lineTo(206f, 134f)
                lineTo(216f, 114f)
                lineTo(226f, 152f)
                lineTo(236f, 98f)
                lineTo(246f, 134f)
                lineTo(274f, 134f)
            }
            pulseMeasure.setPath(pulse, false)
            pulsePath.reset()
            pulseMeasure.getSegment(0f, pulseMeasure.length * e, pulsePath, true)
            drawPath(pulsePath, c.primary, style = Stroke(3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))

            // The report sheet, slightly tilted, with a soft shadow
            rotate(-6f * e, Offset(150f, 110f)) {
                drawRoundRect(c.onSurface.copy(alpha = 0.08f), Offset(102f, 45f), Size(104f, 140f), CornerRadius(12f))
                drawRoundRect(c.surfaceContainerLowest, Offset(98f, 40f), Size(104f, 140f), CornerRadius(12f))
                drawRoundRect(c.primary, Offset(112f, 56f), Size(46f, 6f), CornerRadius(3f))
                drawRoundRect(c.outlineVariant, Offset(112f, 68f), Size(70f, 4f), CornerRadius(2f))
                drawRoundRect(c.outlineVariant, Offset(112f, 77f), Size(54f, 4f), CornerRadius(2f))
                val bars = listOf(
                    ActivityType.STRENGTH to 34f,
                    ActivityType.WALKING to 52f,
                    ActivityType.RUNNING to 26f,
                    ActivityType.CYCLING to 62f,
                )
                bars.forEachIndexed { i, (type, h) ->
                    drawRoundRect(Color(TypePalette.argb(type)), Offset(114f + i * 20f, 162f - h), Size(12f, h), CornerRadius(3f))
                }
                drawLine(c.outlineVariant, Offset(110f, 164f), Offset(190f, 164f), 1.5f, StrokeCap.Round)
            }

            // Heart badge on the sheet's corner
            scale(beat, Offset(200f, 44f)) {
                drawCircle(c.tertiary, 19f, Offset(200f, 44f))
                drawPath(heart(Offset(200f, 45f), 18f), c.onTertiary)
            }

            // Activity badges around the sheet
            badge(badges.getValue(ActivityType.RUNNING), ActivityType.RUNNING, Offset(62f, 98f - 6f * floatA), 18f)
            badge(badges.getValue(ActivityType.CYCLING), ActivityType.CYCLING, Offset(244f, 178f - 6f * floatB), 17f)
            badge(badges.getValue(ActivityType.STRENGTH), ActivityType.STRENGTH, Offset(80f, 176f - 5f * floatC), 14f)
        }
    }
}

/** Shown when a period has no activities: hills, a dashed trail and a flag on the summit. */
@Composable
fun EmptyIllustration(modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    // Clouds drift and the flag flutters; slow enough to stay in the background
    val reduced = rememberReducedMotion()
    val loop = rememberInfiniteTransition(label = "empty")
    val driftA by loop.swing(0f, 1f, 6000, reduced, "driftA")
    val driftB by loop.swing(0f, 1f, 7500, reduced, "driftB")
    val flutter by loop.swing(0f, 1f, 900, reduced, "flutter")
    Canvas(modifier.fillMaxWidth().aspectRatio(EMPTY_W / EMPTY_H)) {
        inViewport(EMPTY_W, EMPTY_H) {
            drawCircle(c.tertiaryContainer, 22f, Offset(204f, 40f))
            cloud(Offset(64f + 10f * driftA, 38f), c.surfaceContainerHighest)
            cloud(Offset(162f - 8f * driftB, 22f), c.surfaceContainerHigh, 0.7f)

            val back = Path().apply {
                moveTo(0f, 122f)
                quadraticTo(120f, 36f, 260f, 112f)
                lineTo(260f, 150f)
                lineTo(0f, 150f)
                close()
            }
            drawPath(back, c.primaryContainer.copy(alpha = 0.55f))
            val front = Path().apply {
                moveTo(0f, 136f)
                quadraticTo(90f, 104f, 170f, 132f)
                quadraticTo(214f, 146f, 260f, 128f)
                lineTo(260f, 150f)
                lineTo(0f, 150f)
                close()
            }
            drawPath(front, c.primaryContainer)

            val trail = Path().apply {
                moveTo(48f, 150f)
                cubicTo(66f, 128f, 112f, 124f, 108f, 104f)
                cubicTo(105f, 92f, 120f, 86f, 124f, 80f)
            }
            drawPath(
                trail,
                c.primary.copy(alpha = 0.7f),
                style = Stroke(2.5f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))),
            )
            drawLine(c.onSurfaceVariant, Offset(125f, 79f), Offset(125f, 50f), 2f, StrokeCap.Round)
            val flag = Path().apply {
                moveTo(126f, 50f)
                quadraticTo(136f, 52f - 3f * flutter, 146f, 56f + 2f * flutter)
                quadraticTo(136f, 60f + 2f * flutter, 126f, 63f)
                close()
            }
            drawPath(flag, c.tertiary)
        }
    }
}

private const val CONNECT_W = 300f
private const val CONNECT_H = 210f
private const val EMPTY_W = 260f
private const val EMPTY_H = 150f

/** Draws in a fixed [w] x [h] coordinate system scaled to the canvas, so shapes keep proportions. */
private inline fun DrawScope.inViewport(w: Float, h: Float, block: DrawScope.() -> Unit) {
    val s = minOf(size.width / w, size.height / h)
    translate((size.width - w * s) / 2, (size.height - h * s) / 2) {
        scale(s, Offset.Zero, block)
    }
}

private fun DrawScope.badge(icon: VectorPainter, type: ActivityType, center: Offset, radius: Float) {
    drawCircle(Color.Black.copy(alpha = 0.06f), radius, center + Offset(1.5f, 2.5f))
    drawCircle(Color(TypePalette.argb(type)), radius, center)
    val side = radius * 1.15f
    translate(center.x - side / 2, center.y - side / 2) {
        with(icon) { draw(Size(side, side), colorFilter = ColorFilter.tint(Color.White)) }
    }
}

private fun DrawScope.cloud(at: Offset, color: Color, scale: Float = 1f) {
    drawRoundRect(color, at + Offset(-22f, 0f) * scale, Size(44f, 12f) * scale, CornerRadius(6f * scale))
    drawCircle(color, 9f * scale, at + Offset(-8f, 1f) * scale)
    drawCircle(color, 12f * scale, at + Offset(6f, -1f) * scale)
}

private fun heart(center: Offset, size: Float): Path = Path().apply {
    val (x, y) = center
    val s = size / 2
    moveTo(x, y + s * 0.7f)
    cubicTo(x - s * 1.5f, y - s * 0.2f, x - s * 0.6f, y - s * 1.3f, x, y - s * 0.45f)
    cubicTo(x + s * 0.6f, y - s * 1.3f, x + s * 1.5f, y - s * 0.2f, x, y + s * 0.7f)
    close()
}
