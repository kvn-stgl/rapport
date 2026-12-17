package gdn.stieglitz.rapport.ui.export

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintJob
import android.print.PrintManager
import java.io.FileOutputStream
import java.io.IOException
import kotlin.concurrent.thread

/**
 * Opens the system print dialog for a created PDF. [context] must be an activity.
 * Returns false when the device cannot print.
 */
internal fun printPdf(context: Context, uri: Uri): Boolean {
    val manager = context.getSystemService(PrintManager::class.java) ?: return false
    // Also the suggested file name when the user picks "Save as PDF"
    val name = uri.lastPathSegment ?: "report.pdf"
    val a4 = PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build()
    return try {
        // Null when the device has no print service or its administrator turned printing off
        val job: PrintJob? = manager.print(name, PdfPrintAdapter(context.applicationContext, uri, name), a4)
        job != null
    } catch (_: RuntimeException) {
        false
    }
}

/** Hands the finished PDF to the print system as it is; the print system scales it to the paper. */
private class PdfPrintAdapter(private val context: Context, private val uri: Uri, private val name: String) : PrintDocumentAdapter() {
    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal,
        callback: LayoutResultCallback,
        extras: Bundle?,
    ) {
        if (cancellationSignal.isCanceled) {
            callback.onLayoutCancelled()
            return
        }
        val info = PrintDocumentInfo.Builder(name)
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
            .build()
        // The file never changes with the paper, so one write is enough
        callback.onLayoutFinished(info, oldAttributes == null)
    }

    override fun onWrite(
        pages: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal,
        callback: WriteResultCallback,
    ) {
        // Called on the main thread; the print system closes the destination after the callback
        thread(name = "print-report") {
            try {
                val input = context.contentResolver.openInputStream(uri) ?: throw IOException("No data for the report")
                input.use { it.copyTo(FileOutputStream(destination.fileDescriptor)) }
                if (cancellationSignal.isCanceled) {
                    callback.onWriteCancelled()
                } else {
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }
            } catch (_: IOException) {
                // The export was cleaned up meanwhile, or the dialog closed the destination
                if (cancellationSignal.isCanceled) callback.onWriteCancelled() else callback.onWriteFailed(null)
            }
        }
    }
}
