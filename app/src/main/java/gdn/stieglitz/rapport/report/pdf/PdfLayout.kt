package gdn.stieglitz.rapport.report.pdf

import android.graphics.Canvas
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.graphics.withTranslation

/** A piece of a PDF page with a measured height. Blocks never split; tables are one block per row. */
internal interface Block {
    fun measure(width: Float): Float

    fun draw(canvas: Canvas, x: Float, y: Float, width: Float)

    /** Keep on the same page as the next block (headings, parts of one activity). */
    val keepWithNext: Boolean get() = false

    /** Drawn again at the top of a page that starts with this block (table header rows). */
    val repeatOnBreak: Block? get() = null
}

internal data class Placed(val block: Block, val y: Float)

/**
 * Splits blocks into pages. Works on measured heights only, so the page count is known before
 * anything is drawn ("page 2 of 5").
 */
internal class Paginator(private val contentTop: Float, private val contentBottom: Float, private val width: Float) {

    fun paginate(blocks: List<Block>): List<List<Placed>> {
        val pages = mutableListOf<MutableList<Placed>>(mutableListOf())
        var y = contentTop
        fun newPage(startingWith: Block) {
            pages += mutableListOf<Placed>()
            y = contentTop
            startingWith.repeatOnBreak?.let { header ->
                pages.last() += Placed(header, y)
                y += header.measure(width)
            }
        }
        blocks.forEachIndexed { i, block ->
            val h = block.measure(width)
            // A chain of blocks marked keepWithNext moves to the next page together with the
            // block that ends it, as long as the whole chain fits on an empty page
            var needed = h
            var j = i
            while (blocks[j].keepWithNext && j + 1 < blocks.size) {
                j++
                needed += blocks[j].measure(width)
            }
            if (needed > contentBottom - contentTop) needed = h
            val pageIsEmpty = pages.last().isEmpty()
            if (!pageIsEmpty && y + needed > contentBottom) newPage(block)
            pages.last() += Placed(block, y)
            y += h
        }
        return pages.filter { it.isNotEmpty() }
    }
}

/** Draws wrapped text and returns its height. */
internal fun Canvas.drawText(
    text: CharSequence,
    paint: TextPaint,
    x: Float,
    y: Float,
    width: Float,
    align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
): Float {
    val layout = textLayout(text, paint, width, align)
    withTranslation(x, y) { layout.draw(this) }
    return layout.height.toFloat()
}

internal fun textHeight(text: CharSequence, paint: TextPaint, width: Float): Float = textLayout(text, paint, width).height.toFloat()

internal fun textLayout(
    text: CharSequence,
    paint: TextPaint,
    width: Float,
    align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
): StaticLayout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt().coerceAtLeast(1))
    .setAlignment(align)
    .setIncludePad(false)
    .build()
