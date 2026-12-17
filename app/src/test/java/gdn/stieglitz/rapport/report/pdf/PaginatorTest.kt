package gdn.stieglitz.rapport.report.pdf

import android.graphics.Canvas
import org.junit.Assert.assertEquals
import org.junit.Test

class PaginatorTest {
    private class B(val h: Float, override val keepWithNext: Boolean = false, override val repeatOnBreak: Block? = null) : Block {
        override fun measure(width: Float) = h

        override fun draw(canvas: Canvas, x: Float, y: Float, width: Float) = Unit
    }

    private val paginator = Paginator(contentTop = 0f, contentBottom = 100f, width = 100f)

    @Test
    fun `breaks when the next block does not fit`() {
        val pages = paginator.paginate(listOf(B(60f), B(30f), B(20f)))
        assertEquals(listOf(listOf(0f, 60f), listOf(0f)), pages.map { p -> p.map { it.y } })
    }

    @Test
    fun `a chain of keepWithNext blocks moves together`() {
        val a = B(50f)
        val heading = B(10f, keepWithNext = true)
        val figures = B(10f, keepWithNext = true)
        val chart = B(40f)
        val pages = paginator.paginate(listOf(a, heading, figures, chart))
        assertEquals(listOf(a), pages[0].map { it.block })
        assertEquals(listOf(heading, figures, chart), pages[1].map { it.block })
    }

    @Test
    fun `a chain taller than a page is not moved`() {
        val pages = paginator.paginate(listOf(B(10f), B(50f, keepWithNext = true), B(60f)))
        assertEquals(2, pages[0].size)
    }

    @Test
    fun `table header repeats after a break`() {
        val header = B(10f, keepWithNext = true)
        val rows = List(12) { B(10f, repeatOnBreak = header) }
        val pages = paginator.paginate(listOf(header) + rows)
        assertEquals(header, pages[1].first().block)
        assertEquals(2, pages.size)
    }
}
