package gdn.stieglitz.rapport.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** A person on an elliptical trainer; the Material icons have none. */
val EllipticalIcon: ImageVector by lazy {
    ImageVector.Builder("Elliptical", 24.dp, 24.dp, 24f, 24f).apply {
        // Head
        path(fill = SolidColor(Color.Black)) { circle(8.5f, 3.75f, 2f) }
        // Arm, back and front leg
        stroke {
            moveTo(14f, 10.5f)
            lineTo(8.5f, 8f)
            lineTo(8.5f, 13f)
            lineTo(5.5f, 17.5f)
            moveTo(8.5f, 13f)
            lineTo(12f, 14.5f)
            lineTo(11.5f, 17f)
        }
        // Handlebar, pedal rail and flywheel
        stroke {
            moveTo(13.5f, 6f)
            lineTo(16.5f, 16f)
            moveTo(3f, 20.5f)
            lineTo(15f, 18.5f)
            circle(17.5f, 18.5f, 2.5f)
        }
    }.build()
}

private fun ImageVector.Builder.stroke(block: PathBuilder.() -> Unit) = path(
    stroke = SolidColor(Color.Black),
    strokeLineWidth = 1.8f,
    strokeLineCap = StrokeCap.Round,
    strokeLineJoin = StrokeJoin.Round,
    pathBuilder = block,
)

private fun PathBuilder.circle(x: Float, y: Float, r: Float) {
    moveTo(x - r, y)
    arcToRelative(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, 2 * r, 0f)
    arcToRelative(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, -2 * r, 0f)
    close()
}
