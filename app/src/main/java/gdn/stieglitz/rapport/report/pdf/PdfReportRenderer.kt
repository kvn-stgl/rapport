package gdn.stieglitz.rapport.report.pdf

import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.TextPaint
import androidx.annotation.StringRes
import androidx.core.graphics.withTranslation
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.domain.Activity
import gdn.stieglitz.rapport.domain.ActivityType
import gdn.stieglitz.rapport.domain.DetailLevel
import gdn.stieglitz.rapport.domain.HeartRateZones
import gdn.stieglitz.rapport.domain.ReportField
import gdn.stieglitz.rapport.domain.day
import gdn.stieglitz.rapport.report.ActivityDetail
import gdn.stieglitz.rapport.report.ChartScale
import gdn.stieglitz.rapport.report.Report
import gdn.stieglitz.rapport.report.TypePalette
import gdn.stieglitz.rapport.report.typeShares
import gdn.stieglitz.rapport.ui.Fmt
import gdn.stieglitz.rapport.ui.label
import java.io.OutputStream
import kotlin.time.Duration
import kotlinx.datetime.toLocalDateTime

/**
 * Lays out a [Report] on A4 pages. Units are PDF points (1/72 inch). The same page drawing
 * serves the PDF file, the in-app preview and the golden tests.
 *
 * @param resources resources in the language of the report.
 * @param appName resolves a package name to the recording app's name.
 */
class PdfReportRenderer(private val resources: Resources, private val fmt: Fmt, private val appName: (String) -> String) {
    private val title = paint(20f, bold = true)
    private val h2 = paint(13f, bold = true)
    private val h3 = paint(11f, bold = true)
    private val body = paint(9.5f)
    private val bodyBold = paint(9.5f, bold = true)
    private val small = paint(8f, color = MUTED)
    private val kpiValue = paint(15f, bold = true)
    private val kpiChange = paint(8f, bold = true, color = ACCENT)

    /** Pages with their placed blocks; draw each with [drawPage]. */
    internal fun layout(report: Report): List<List<Placed>> =
        Paginator(MARGIN + HEADER, PAGE_HEIGHT - MARGIN - FOOTER, CONTENT_WIDTH).paginate(blocks(report))

    internal fun drawPage(canvas: Canvas, report: Report, page: List<Placed>, index: Int, count: Int) {
        canvas.drawColor(Color.WHITE)
        if (index > 0) {
            canvas.drawText(
                resources.getString(R.string.report_running_header, fmt.range(report.summary.range)),
                small,
                MARGIN,
                MARGIN,
                CONTENT_WIDTH,
            )
        }
        page.forEach { it.block.draw(canvas, MARGIN, it.y, CONTENT_WIDTH) }
        val footerY = PAGE_HEIGHT - MARGIN - small.textSize
        canvas.drawText(
            resources.getString(R.string.report_footer, resources.getString(R.string.app_name)),
            small,
            MARGIN,
            footerY,
            CONTENT_WIDTH,
        )
        canvas.drawText(
            resources.getString(R.string.report_page, index + 1, count),
            small,
            MARGIN,
            footerY,
            CONTENT_WIDTH,
            Layout.Alignment.ALIGN_OPPOSITE,
        )
    }

    /** Writes the whole report as a PDF to [out]. Returns the number of pages. */
    fun write(report: Report, out: OutputStream): Int {
        val pages = layout(report)
        val document = PdfDocument()
        try {
            pages.forEachIndexed { i, placed ->
                val page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH.toInt(), PAGE_HEIGHT.toInt(), i + 1).create())
                drawPage(page.canvas, report, placed, i, pages.size)
                document.finishPage(page)
            }
            document.writeTo(out)
        } finally {
            document.close()
        }
        return pages.size
    }

    // ---- Content -------------------------------------------------------------------------

    private fun blocks(report: Report): List<Block> = buildList {
        add(TitleBlock(report))
        if (report.comment.isNotEmpty()) {
            addAll(paragraph(report.comment, body))
            add(Spacer(8f))
        }
        add(KpiBlock(report))
        if (report.summary.count == 0) {
            add(TextBlock(resources.getString(R.string.empty_period), body))
            return@buildList
        }
        val fields = report.fields
        // Both charts show nothing but the active time
        val charts = ReportField.ACTIVE_TIME in fields
        if (report.level != DetailLevel.COMPACT) {
            if (charts) {
                add(Heading(resources.getString(R.string.overview_per_day)))
                add(DayChartBlock(report))
            }
            add(Heading(resources.getString(R.string.overview_by_type)))
            if (charts && typeShares(report.summary).isNotEmpty()) add(RingBlock(report))
            val typeHeader = typeTable.row(typeHeaderCells(), fields, header = true)
            add(typeHeader)
            report.summary.types.forEach { t ->
                add(
                    typeTable.row(
                        listOf(
                            resources.getString(t.type.label),
                            fmt.integer(t.count.toLong()),
                            fmt.duration(t.totalDuration),
                            t.totalDistanceMeters?.let(fmt::distance) ?: DASH,
                        ),
                        fields,
                        repeat = typeHeader,
                        swatch = TypePalette.argb(t.type),
                    ),
                )
            }
        }
        add(Heading(resources.getString(R.string.report_activities)))
        val header = activityTable.row(activityHeaderCells(), fields, header = true)
        add(header)
        report.summary.activities.forEach { a ->
            add(activityTable.row(activityCells(a, report), fields, repeat = header, swatch = TypePalette.argb(a.type)))
        }
        if (report.level == DetailLevel.DETAILED) {
            if (report.heartRateIncomplete) add(TextBlock(resources.getString(R.string.report_heart_rate_incomplete), small, after = 8f))
            report.details.forEach { addAll(detailBlocks(it, report)) }
        }
    }

    private fun detailBlocks(detail: ActivityDetail, report: Report): List<Block> = buildList {
        val a = detail.activity
        add(
            Heading(
                activityTitle(a),
                sub = resources.getString(
                    R.string.detail_when,
                    fmt.longDay(a.day(report.zone)),
                    fmt.time(a.start, report.zone),
                    fmt.time(a.end, report.zone),
                ),
                style = h3,
            ),
        )
        // Heading, figures, curve and zones of one activity stay on one page
        val hasHeartRate = !detail.heartRate.isEmpty
        add(TextBlock(metricsLine(a, report.fields), body, after = 12f, keepWithNext = hasHeartRate))
        if (hasHeartRate) {
            add(HeartRateBlock(detail, report.maxHeartRate))
            add(ZonesBlock(detail.zones, showTime = ReportField.ACTIVE_TIME in report.fields))
        }
        detail.exercises.forEach { e ->
            val name = e.exercise?.let { resources.getString(it.label) } ?: resources.getString(R.string.detail_unnamed_exercise)
            val parts = buildList {
                add(resources.getQuantityString(R.plurals.sets, e.sets, e.sets))
                if (e.repetitions > 0) add(resources.getQuantityString(R.plurals.repetitions, e.repetitions, e.repetitions))
                if (ReportField.ACTIVE_TIME in report.fields) add(fmt.duration(e.duration))
            }
            add(TextBlock("$name: ${parts.joinToString(SEPARATOR)}", body, after = 2f))
        }
        a.notes?.let { addAll(paragraph(it, small)) }
        add(Spacer(14f))
    }

    private fun activityTitle(a: Activity): String =
        a.title?.let { "${resources.getString(a.type.label)}: $it" } ?: resources.getString(a.type.label)

    private fun metricsLine(a: Activity, fields: Set<ReportField>): String {
        val m = a.metrics
        return listOfNotNull(
            "${resources.getString(R.string.kpi_time)} ${fmt.duration(a.duration)}".takeIf { ReportField.ACTIVE_TIME in fields },
            m.distanceMeters?.takeIf {
                ReportField.DISTANCE in fields
            }?.let { "${resources.getString(R.string.kpi_distance)} ${fmt.distance(it)}" },
            m.kcal?.takeIf { ReportField.CALORIES in fields }?.let { "${resources.getString(R.string.kpi_calories)} ${fmt.kcal(it)}" },
            m.avgHeartRate?.let { "${resources.getString(R.string.detail_avg_hr)} ${fmt.bpm(it)}" },
            m.maxHeartRate?.let { "${resources.getString(R.string.detail_max_hr)} ${fmt.bpm(it)}" },
            m.steps?.let { "${resources.getString(R.string.data_steps)} ${fmt.integer(it)}" },
            m.elevationGainMeters?.takeIf { it >= 1 }?.let { "${resources.getString(R.string.data_elevation)} ${fmt.distance(it)}" },
            m.avgPowerWatts?.let { "${resources.getString(R.string.detail_power)} ${fmt.watts(it)}" },
            a.sourceApp?.let { resources.getString(R.string.detail_recorded_by, appName(it)) },
        ).joinToString(SEPARATOR)
    }

    /**
     * Column widths as shares of the table. Columns of hidden [fields] (null: always shown) are
     * left out, and the column [flexible] gets their width.
     */
    private inner class Table(private val widths: List<Float>, private val fields: List<ReportField?>, private val flexible: Int) {
        fun row(
            cells: List<String>,
            shown: Set<ReportField>,
            header: Boolean = false,
            repeat: TableRow? = null,
            swatch: Int? = null,
        ): TableRow {
            val visible = widths.indices.filter { i -> fields[i]?.let { it in shown } ?: true }
            val freed = widths.sum() - visible.sumOf { widths[it].toDouble() }.toFloat()
            val columns = visible.map { if (it == flexible) widths[it] + freed else widths[it] }
            return TableRow(columns.toFloatArray(), visible.map(cells::get), header, repeat, swatch)
        }
    }

    private val activityTable = Table(
        listOf(0.17f, 0.10f, 0.27f, 0.13f, 0.12f, 0.11f, 0.10f),
        listOf(null, null, null, ReportField.ACTIVE_TIME, ReportField.DISTANCE, ReportField.CALORIES, null),
        flexible = 2,
    )

    private fun activityHeaderCells() = listOf(
        resources.getString(R.string.report_col_date),
        resources.getString(R.string.report_col_time),
        resources.getString(R.string.report_col_activity),
        resources.getString(R.string.kpi_time),
        resources.getString(R.string.kpi_distance),
        resources.getString(R.string.report_col_kcal),
        resources.getString(R.string.report_col_avg_hr),
    )

    private fun activityCells(a: Activity, report: Report) = listOf(
        fmt.day(a.day(report.zone)),
        fmt.time(a.start, report.zone),
        activityTitle(a),
        fmt.duration(a.duration),
        a.metrics.distanceMeters?.let(fmt::distance) ?: DASH,
        a.metrics.kcal?.let { fmt.decimal(it, 0) } ?: DASH,
        a.metrics.avgHeartRate?.toString() ?: DASH,
    )

    private val typeTable = Table(
        listOf(0.46f, 0.16f, 0.2f, 0.18f),
        listOf(null, null, ReportField.ACTIVE_TIME, ReportField.DISTANCE),
        flexible = 0,
    )

    private fun typeHeaderCells() = listOf(
        resources.getString(R.string.report_col_activity),
        resources.getString(R.string.report_col_count),
        resources.getString(R.string.kpi_time),
        resources.getString(R.string.kpi_distance),
    )

    // ---- Blocks --------------------------------------------------------------------------

    private inner class TitleBlock(private val report: Report) : Block {
        private val lines: List<Pair<String, TextPaint>> = buildList {
            add(resources.getString(R.string.report_title) to title)
            add(fmt.range(report.summary.range) to h2)
            if (report.name.isNotEmpty()) add(report.name to body)
            if (report.filter.isActive) {
                val parts = report.filter.types.sortedBy { it.ordinal }.map { resources.getString(it.label) } +
                    report.filter.sources.sorted().map(appName)
                add(resources.getString(R.string.report_filtered, parts.joinToString()) to small)
            }
            val generated = report.generatedAt.toLocalDateTime(report.zone)
            add(resources.getString(R.string.report_generated, fmt.day(generated.date), fmt.time(report.generatedAt, report.zone)) to small)
        }

        /** Text keeps clear of the logo mark in the top right corner. */
        private fun textWidth(width: Float) = width - LOGO - 12

        override fun measure(width: Float) =
            maxOf(lines.sumOf { (t, p) -> textHeight(t, p, textWidth(width)).toDouble() + 3 }.toFloat(), LOGO) + 14f

        override fun draw(canvas: Canvas, x: Float, y: Float, width: Float) {
            var cy = y
            lines.forEach { (t, p) -> cy += canvas.drawText(t, p, x, cy, textWidth(width)) + 3 }
            cy = maxOf(cy, y + LOGO)
            drawLogo(canvas, x + width - LOGO, y)
            // A rule that fades from the accent into the coral of the logo
            val rule = fill(ACCENT).apply {
                shader = LinearGradient(x, 0f, x + width, 0f, ACCENT, CORAL, Shader.TileMode.CLAMP)
            }
            canvas.drawRoundRect(RectF(x, cy + 5, x + width, cy + 7.5f), 1.25f, 1.25f, rule)
        }

        /** The app's mark, as on the launcher icon: a sheet with three rising bars. */
        private fun drawLogo(canvas: Canvas, left: Float, top: Float) {
            val s = LOGO / 108f
            canvas.drawRoundRect(RectF(left, top, left + LOGO, top + LOGO), 8f, 8f, fill(ACCENT))
            canvas.withTranslation(left, top) {
                scale(s, s)
                drawPath(
                    Path().apply {
                        moveTo(38f, 30f)
                        lineTo(62f, 30f)
                        lineTo(72f, 40f)
                        lineTo(72f, 74f)
                        quadTo(72f, 78f, 68f, 78f)
                        lineTo(38f, 78f)
                        quadTo(34f, 78f, 34f, 74f)
                        lineTo(34f, 34f)
                        quadTo(34f, 30f, 38f, 30f)
                        close()
                    },
                    fill(Color.WHITE),
                )
                drawRoundRect(RectF(41f, 60f, 48f, 70f), 2f, 2f, fill(ACCENT))
                drawRoundRect(RectF(51.5f, 54f, 58.5f, 70f), 2f, 2f, fill(ACCENT))
                drawRoundRect(RectF(62f, 47f, 69f, 70f), 2f, 2f, fill(CORAL))
            }
        }
    }

    /** [change] is against the period before; null without a comparison. */
    private class Tile(val label: String, val value: String, val change: String?)

    private inner class KpiBlock(private val report: Report) : Block {
        private val tiles: List<Tile> = buildList {
            val summary = report.summary
            val c = report.comparison
            fun add(field: ReportField, @StringRes label: Int, value: String, percent: Int?) {
                if (field in report.fields) add(Tile(resources.getString(label), value, percent?.let(fmt::changePercent)))
            }
            add(
                Tile(
                    resources.getQuantityString(R.plurals.kpi_activities, summary.count),
                    fmt.integer(summary.count.toLong()),
                    c?.let { fmt.change(it.count) },
                ),
            )
            add(ReportField.ACTIVE_TIME, R.string.kpi_time, fmt.duration(summary.totalDuration), c?.durationPercent)
            add(ReportField.DISTANCE, R.string.kpi_distance, summary.totalDistanceMeters?.let(fmt::distance) ?: DASH, c?.distancePercent)
            add(ReportField.CALORIES, R.string.kpi_calories, summary.totalKcal?.let(fmt::kcal) ?: DASH, c?.kcalPercent)
        }
        private val caption = report.comparison?.let(fmt::comparedWith)
        private val tileHeight = if (caption == null) 46f else 58f

        override fun measure(width: Float) = tileHeight + 12f + (caption?.let { textHeight(it, small, width) + 2f } ?: 0f)

        override fun draw(canvas: Canvas, x: Float, y: Float, width: Float) {
            val gap = 8f
            // A single tile across the whole page would look empty
            val columns = tiles.size.coerceAtLeast(2)
            val w = (width - gap * (columns - 1)) / columns
            tiles.forEachIndexed { i, tile ->
                val left = x + i * (w + gap)
                canvas.drawRoundRect(RectF(left, y, left + w, y + tileHeight), 8f, 8f, fill(TILE))
                canvas.drawText(tile.value, kpiValue, left + 10, y + 8, w - 20)
                canvas.drawText(tile.label, small, left + 10, y + 29, w - 20)
                tile.change?.let { canvas.drawText(it, kpiChange, left + 10, y + 41, w - 20) }
            }
            caption?.let { canvas.drawText(it, small, x, y + tileHeight + 6, width) }
        }
    }

    private inner class Heading(private val text: String, private val sub: String? = null, private val style: TextPaint = h2) : Block {
        override val keepWithNext = true

        override fun measure(width: Float) =
            10f + textHeight(text, style, width) + (sub?.let { textHeight(it, small, width) + 2 } ?: 0f) + 6f

        override fun draw(canvas: Canvas, x: Float, y: Float, width: Float) {
            var cy = y + 10
            cy += canvas.drawText(text, style, x, cy, width)
            sub?.let { canvas.drawText(it, small, x, cy + 2, width) }
        }
    }

    private inner class TextBlock(
        private val text: String,
        private val paint: TextPaint,
        private val after: Float = 4f,
        override val keepWithNext: Boolean = false,
    ) : Block {
        override fun measure(width: Float) = textHeight(text, paint, width) + after

        override fun draw(canvas: Canvas, x: Float, y: Float, width: Float) {
            canvas.drawText(text, paint, x, y, width)
        }
    }

    /**
     * Free text of any length as one block per line, so it can continue on the next page
     * (blocks never split, and a single block taller than a page would run off it).
     */
    private fun paragraph(text: String, paint: TextPaint): List<Block> {
        val layout = textLayout(text, paint, CONTENT_WIDTH)
        return (0 until layout.lineCount).map { i ->
            val line = text.substring(layout.getLineStart(i), layout.getLineEnd(i)).trimEnd('\n', '\r')
            LineBlock(line, paint, (layout.getLineBottom(i) - layout.getLineTop(i)).toFloat())
        }
    }

    private class LineBlock(private val text: String, private val paint: TextPaint, private val height: Float) : Block {
        override fun measure(width: Float) = height

        override fun draw(canvas: Canvas, x: Float, y: Float, width: Float) {
            canvas.drawText(text, paint, x, y, width)
        }
    }

    private class Spacer(private val height: Float) : Block {
        override fun measure(width: Float) = height

        override fun draw(canvas: Canvas, x: Float, y: Float, width: Float) = Unit
    }

    /** A table row; [columns] are shares of the width. The header row is repeated after a page break. */
    private inner class TableRow(
        private val columns: FloatArray,
        private val cells: List<String>,
        private val header: Boolean = false,
        private val repeat: TableRow? = null,
        private val swatch: Int? = null,
    ) : Block {
        override val keepWithNext = header
        override val repeatOnBreak: Block? get() = repeat
        private val paint get() = if (header) bodyBold else body

        override fun measure(width: Float): Float {
            val text = cells.mapIndexed { i, c -> textHeight(c, paint, cellTextWidth(i, width)) }.max()
            return text + 2 * CELL_PAD
        }

        /** Same width in measure and draw, so the measured height is exact. */
        private fun cellTextWidth(i: Int, width: Float) = width * columns[i] - 2 * CELL_PAD - if (i == 0 && swatch != null) SWATCH else 0f

        override fun draw(canvas: Canvas, x: Float, y: Float, width: Float) {
            val h = measure(width)
            if (header) canvas.drawRect(x, y, x + width, y + h, fill(TILE))
            var cx = x
            cells.forEachIndexed { i, c ->
                val w = width * columns[i]
                var textX = cx + CELL_PAD
                if (i == 0 && swatch != null) {
                    canvas.drawCircle(textX + 3, y + CELL_PAD + paint.textSize * 0.55f, 3f, fill(swatch))
                    textX += SWATCH
                }
                canvas.drawText(c, paint, textX, y + CELL_PAD, cellTextWidth(i, width))
                cx += w
            }
            canvas.drawLine(x, y + h, x + width, y + h, line(GRID, 0.5f))
        }
    }

    private inner class DayChartBlock(private val report: Report) : Block {
        private val legend = report.summary.types.map { it.type }.sortedBy { it.ordinal }.map { it to resources.getString(it.label) }

        /** Legend entries wrapped into rows that fit [width]; entry = (type, text, x offset). */
        private fun legendRows(width: Float): List<List<Triple<ActivityType, String, Float>>> {
            val rows = mutableListOf(mutableListOf<Triple<ActivityType, String, Float>>())
            var lx = LEGEND_INDENT
            legend.forEach { (type, text) ->
                val w = 9 + small.measureText(text)
                if (lx + w > width && rows.last().isNotEmpty()) {
                    rows += mutableListOf<Triple<ActivityType, String, Float>>()
                    lx = LEGEND_INDENT
                }
                rows.last() += Triple(type, text, lx)
                lx += w + 14
            }
            return rows
        }

        override fun measure(width: Float) = 138f + legendRows(width).size * LEGEND_ROW

        override fun draw(canvas: Canvas, x: Float, y: Float, width: Float) {
            val days = report.summary.days
            val chartTop = y + 6
            val chartHeight = 100f
            val axis = 34f
            val scale = ChartScale.forMinutes(days.maxOfOrNull { it.totalDuration.inWholeMinutes } ?: 0)
            scale.ticks.forEach { tick ->
                val ty = chartTop + chartHeight * (1 - tick.toFloat() / scale.max)
                val paint = line(GRID, 0.5f).apply { if (tick > 0) pathEffect = DashPathEffect(floatArrayOf(3f, 3f), 0f) }
                canvas.drawLine(x + axis, ty, x + width, ty, paint)
                if (tick > 0) canvas.drawText(fmt.chartMinutes(tick), small, x, ty - small.textSize / 2, axis - 4)
            }
            val slot = (width - axis) / days.size.coerceAtLeast(1)
            val bar = (slot * 0.62f).coerceAtMost(22f)
            days.forEachIndexed { i, day ->
                val bx = x + axis + slot * i + (slot - bar) / 2
                var top = chartTop + chartHeight
                day.durationByType.entries.sortedBy { it.key.ordinal }.forEach { (type, d) ->
                    val h = chartHeight * d.inWholeMinutes.toFloat() / scale.max
                    canvas.drawRoundRect(RectF(bx, top - h, bx + bar, top), 2f, 2f, fill(TypePalette.argb(type)))
                    top -= h
                }
                if (ChartScale.showDayLabel(i, days.size)) {
                    // As wide as the slot, so a weekday with its date stays on one line
                    val labelWidth = if (report.chartDates) maxOf(slot, bar + 20) else bar + 20
                    canvas.drawText(
                        fmt.chartDayLabel(day.date, days.size, report.chartDates),
                        small,
                        bx + (bar - labelWidth) / 2,
                        chartTop + chartHeight + 3,
                        labelWidth,
                        Layout.Alignment.ALIGN_CENTER,
                    )
                }
            }
            // Legend, wrapped into as many rows as needed
            legendRows(width).forEachIndexed { row, entries ->
                val ly = chartTop + chartHeight + 22 + row * LEGEND_ROW
                entries.forEach { (type, text, offset) ->
                    val lx = x + offset
                    canvas.drawCircle(lx + 3, ly + small.textSize * 0.55f, 3f, fill(TypePalette.argb(type)))
                    canvas.drawText(text, small, lx + 9, ly, x + width - lx - 9)
                }
            }
        }
    }

    /** Ring chart of the time per type, with the shares listed beside it. */
    private inner class RingBlock(report: Report) : Block {
        private val shares = typeShares(report.summary)
        private val total = fmt.duration(report.summary.totalDuration)
        private val totalLabel = resources.getString(R.string.kpi_time)

        // Not alone at the bottom of a page, apart from the table it illustrates
        override val keepWithNext = true

        private fun listWidth(width: Float) = minOf(width - RING - 28, 200f)

        /** Long names wrap, so each row is as tall as its label, at least [RING_ROW]. */
        private fun rowHeights(width: Float) =
            shares.map { maxOf(RING_ROW, textHeight(resources.getString(it.type.label), body, listWidth(width) - 60) + 4) }

        override fun measure(width: Float) = maxOf(RING, rowHeights(width).sum()) + 14f

        override fun draw(canvas: Canvas, x: Float, y: Float, width: Float) {
            val stroke = RING * 0.15f
            val oval = RectF(x + stroke / 2, y + 4 + stroke / 2, x + RING - stroke / 2, y + 4 + RING - stroke / 2)
            canvas.drawArc(oval, 0f, 360f, false, line(TILE, stroke))
            val gap = if (shares.size > 1) 2f else 0f
            var start = -90f
            shares.forEach { s ->
                val sweep = 360f * s.share
                canvas.drawArc(oval, start + gap / 2, (sweep - gap).coerceAtLeast(0.1f), false, line(TypePalette.argb(s.type), stroke))
                start += sweep
            }
            val inner = RING - 2 * stroke - 8
            val cx = x + (RING - inner) / 2
            val valueHeight = textHeight(total, h3, inner)
            val labelHeight = textHeight(totalLabel, small, inner)
            val top = y + 4 + (RING - valueHeight - labelHeight) / 2
            canvas.drawText(total, h3, cx, top, inner, Layout.Alignment.ALIGN_CENTER)
            canvas.drawText(totalLabel, small, cx, top + valueHeight, inner, Layout.Alignment.ALIGN_CENTER)

            val listX = x + RING + 28
            val listWidth = listWidth(width)
            val rows = rowHeights(width)
            var ly = y + 4 + maxOf(0f, (RING - rows.sum()) / 2)
            shares.forEachIndexed { i, s ->
                canvas.drawCircle(listX + 4, ly + body.textSize * 0.55f, 4f, fill(TypePalette.argb(s.type)))
                canvas.drawText(resources.getString(s.type.label), body, listX + 14, ly, listWidth - 60)
                val percent = resources.getString(R.string.percent, fmt.decimal(s.share * 100.0, 0))
                canvas.drawText(percent, bodyBold, listX, ly, listWidth, Layout.Alignment.ALIGN_OPPOSITE)
                ly += rows[i]
            }
        }
    }

    private inner class HeartRateBlock(private val detail: ActivityDetail, private val maxBpm: Int) : Block {
        override val keepWithNext = true

        override fun measure(width: Float) = 96f

        override fun draw(canvas: Canvas, x: Float, y: Float, width: Float) {
            val curve = detail.heartRate
            val axis = 26f
            val h = 84f
            val w = width - axis
            fun py(bpm: Int) = y + h * (1 - (bpm - curve.minBpm).toFloat() / (curve.maxBpm - curve.minBpm))
            val bounds = HeartRateZones.lowerBpm(maxBpm) + Int.MAX_VALUE
            for (zone in 1..HeartRateZones.COUNT) {
                val lo = bounds[zone - 1].coerceIn(curve.minBpm, curve.maxBpm)
                val hi = bounds[zone].coerceIn(curve.minBpm, curve.maxBpm)
                if (hi > lo) canvas.drawRect(x + axis, py(hi), x + width, py(lo), fill(withAlpha(TypePalette.zones[zone], 40)))
            }
            curve.gridBpm.forEach { bpm -> canvas.drawText(bpm.toString(), small, x, py(bpm) - small.textSize / 2, axis - 4) }
            val stroke = line(ACCENT, 1.2f).apply { strokeJoin = Paint.Join.ROUND }
            curve.runs.forEach { run ->
                val path = Path()
                run.forEachIndexed { i, p ->
                    val px = x + axis + w * p.position
                    if (i == 0) path.moveTo(px, py(p.bpm)) else path.lineTo(px, py(p.bpm))
                }
                canvas.drawPath(path, stroke)
            }
        }
    }

    /** Without [showTime] the zones show their share, as their minutes add up to the active time. */
    private inner class ZonesBlock(private val zones: List<Duration>, private val showTime: Boolean) : Block {
        override fun measure(width: Float) = 22f

        override fun draw(canvas: Canvas, x: Float, y: Float, width: Float) {
            val total = zones.drop(1).fold(Duration.ZERO, Duration::plus)
            val gap = 6f
            val w = (width - gap * 4) / 5
            for (zone in 1..HeartRateZones.COUNT) {
                val left = x + (zone - 1) * (w + gap)
                val share = if (total.isPositive()) (zones[zone] / total).toFloat() else 0f
                canvas.drawRoundRect(RectF(left, y + 2, left + w, y + 6), 2f, 2f, fill(GRID))
                canvas.drawRoundRect(RectF(left, y + 2, left + w * share, y + 6), 2f, 2f, fill(TypePalette.zones[zone]))
                val value = if (showTime) {
                    fmt.duration(
                        zones[zone],
                    )
                } else {
                    resources.getString(R.string.percent, fmt.decimal(share * 100.0, 0))
                }
                canvas.drawText(resources.getString(R.string.report_zone_time, zone, value), small, left, y + 8, w)
            }
        }
    }

    // ---- Paint helpers -------------------------------------------------------------------

    private fun paint(size: Float, bold: Boolean = false, color: Int = TEXT) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }

    private fun line(color: Int, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        strokeWidth = width
        style = Paint.Style.STROKE
    }

    private fun withAlpha(color: Int, alpha: Int) = (color and 0x00FFFFFF) or (alpha shl 24)

    companion object {
        /** A4 in points. */
        const val PAGE_WIDTH = 595f
        const val PAGE_HEIGHT = 842f
        private const val MARGIN = 40f
        private const val HEADER = 14f
        private const val FOOTER = 18f
        private const val CONTENT_WIDTH = PAGE_WIDTH - 2 * MARGIN
        private const val CELL_PAD = 4f
        private const val SWATCH = 10f
        private const val LEGEND_INDENT = 34f
        private const val LEGEND_ROW = 14f
        private const val LOGO = 30f
        private const val RING = 92f
        private const val RING_ROW = 16f

        /** Shown for a missing value; a plain hyphen, readable in every font. */
        private const val DASH = "-"
        private const val SEPARATOR = " · "

        private const val TEXT = 0xFF1C1B1F.toInt()
        private const val MUTED = 0xFF5F5C66.toInt()
        private const val ACCENT = 0xFF4F46B8.toInt()
        private const val CORAL = 0xFFFF7A59.toInt()
        private const val TILE = 0xFFEFEDF8.toInt()
        private const val GRID = 0xFFD9D7E0.toInt()
    }
}
