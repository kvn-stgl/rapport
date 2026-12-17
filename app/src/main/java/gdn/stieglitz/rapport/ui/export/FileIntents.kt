package gdn.stieglitz.rapport.ui.export

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri

/** Sends a created report to another app through the system chooser. */
internal fun shareFile(context: Context, uri: Uri, mimeType: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        // The URI must also be in the ClipData: only then does the read grant reach the
        // system chooser (for its preview) and the app picked there
        clipData = ClipData.newRawUri(null, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    } catch (_: ActivityNotFoundException) {
        // No app can receive the file; saving still works
    }
}

/**
 * Opens a created report in the viewer app the user prefers (a PDF reader, a spreadsheet).
 * Returns false when no installed app can open the type.
 */
internal fun openWithOtherApp(context: Context, uri: Uri, mimeType: String): Boolean {
    val view = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mimeType)
        clipData = ClipData.newRawUri(null, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return try {
        context.startActivity(view)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
