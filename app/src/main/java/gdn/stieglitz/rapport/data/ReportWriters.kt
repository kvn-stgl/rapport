package gdn.stieglitz.rapport.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.core.graphics.createBitmap
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.report.CsvFormat
import gdn.stieglitz.rapport.report.CsvLabels
import gdn.stieglitz.rapport.report.CsvWriter
import gdn.stieglitz.rapport.report.Report
import gdn.stieglitz.rapport.report.pdf.PdfReportRenderer
import gdn.stieglitz.rapport.ui.AppNames
import gdn.stieglitz.rapport.ui.Fmt
import gdn.stieglitz.rapport.ui.label
import java.io.File
import java.io.OutputStream
import java.text.DecimalFormatSymbols
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Turns a [Report] into PDF or CSV in the app's current language, and renders PDF previews.
 * Resources are read at call time, so a language change applies to the next export.
 */
class ReportWriters(private val context: Context) {
    private val appNames = AppNames(context.packageManager)

    private val resources get() = context.resources
    private val locale get() = resources.configuration.locales[0]

    fun writePdf(report: Report, out: OutputStream): Int =
        PdfReportRenderer(resources, Fmt(resources, locale), appNames::nameOf).write(report, out)

    fun writeCsv(report: Report, out: OutputStream) {
        val decimalComma = DecimalFormatSymbols.getInstance(locale).decimalSeparator == ','
        val labels = CsvLabels(
            header = resources.getStringArray(R.array.csv_header).toList(),
            typeLabel = { resources.getString(it.label) },
            activityLabel = { resources.getString(it.label) },
            appName = appNames::nameOf,
        )
        val text = CsvWriter(CsvFormat.forDecimalComma(decimalComma), labels).write(report.summary.activities, report.zone, report.fields)
        out.write(text.toByteArray(Charsets.UTF_8))
    }

    /** Renders up to [maxPages] pages of a PDF at [widthPx] for the preview. */
    suspend fun previewPdf(file: File, widthPx: Int, maxPages: Int = 6): List<Bitmap> = withContext(Dispatchers.IO) {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { renderer ->
                (0 until minOf(renderer.pageCount, maxPages)).map { i ->
                    renderer.openPage(i).use { page ->
                        val bitmap = createBitmap(widthPx, widthPx * page.height / page.width)
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                }
            }
        }
    }

    /** The first lines of a CSV for the preview, without the byte order mark. */
    suspend fun previewCsv(file: File, maxLines: Int = 12): String = withContext(Dispatchers.IO) {
        file.useLines { lines -> lines.take(maxLines).joinToString("\n") }.removePrefix("\uFEFF")
    }
}
