package gdn.stieglitz.rapport.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.core.graphics.createBitmap
import gdn.stieglitz.rapport.domain.WeekSnapshot
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.datetime.toJavaDayOfWeek

private const val WIDTH = 420
private const val HEIGHT = 260
private const val LABEL = 44f
private const val BAR = 34f

/**
 * One bar per day with the weekday's initial. Drawn in white: the layout tints it with the
 * widget's accent color, which follows dark mode without drawing again.
 */
internal fun weekBars(snapshot: WeekSnapshot, locale: Locale): Bitmap {
    val bitmap = createBitmap(WIDTH, HEIGHT)
    val canvas = Canvas(bitmap)
    val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    val track = Paint(bar).apply { alpha = 45 }
    val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 30f
        textAlign = Paint.Align.CENTER
    }
    val days = snapshot.week.days
    val max = (snapshot.minutesPerDay.maxOrNull() ?: 0L).coerceAtLeast(1L)
    val slot = WIDTH.toFloat() / days.size
    val bottom = HEIGHT - LABEL
    days.forEachIndexed { i, day ->
        val center = slot * (i + 0.5f)
        fun draw(height: Float, paint: Paint) =
            canvas.drawRoundRect(center - BAR / 2, bottom - height, center + BAR / 2, bottom, BAR / 2, BAR / 2, paint)
        draw(bottom, track)
        val minutes = snapshot.minutesPerDay.getOrElse(i) { 0L }
        // At least a full dot, so a short activity is visible
        if (minutes > 0) draw((bottom * minutes / max).coerceAtLeast(BAR), bar)
        canvas.drawText(day.dayOfWeek.toJavaDayOfWeek().getDisplayName(TextStyle.NARROW_STANDALONE, locale), center, HEIGHT - 8f, text)
    }
    return bitmap
}
