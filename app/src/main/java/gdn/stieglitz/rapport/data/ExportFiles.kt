package gdn.stieglitz.rapport.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.content.FileProvider
import gdn.stieglitz.rapport.domain.DateRange
import java.io.File
import java.io.OutputStream
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class ExportFormat(val extension: String, val mimeType: String) {
    PDF("pdf", "application/pdf"),
    CSV("csv", "text/csv"),
}

/**
 * Export files live in the app's private cache (`cache/exports/`), are shared through a
 * [FileProvider] and deleted after [MAX_AGE]. Health data is never written to shared storage
 * unless the user picks a location.
 */
class ExportFiles(private val context: Context, private val clock: Clock = Clock.System) {
    private val dir: File get() = File(context.cacheDir, DIR).apply { mkdirs() }

    /** File name like `rapport_2026-12-07_2026-12-13.pdf`; dates only, no personal data. */
    fun fileName(range: DateRange, format: ExportFormat) = "rapport_${range.start}_${range.endInclusive}.${format.extension}"

    /** Writes a new export, replacing one with the same name. */
    suspend fun write(name: String, content: (OutputStream) -> Unit): File = withContext(Dispatchers.IO) {
        cleanUp()
        val target = File(dir, name)
        val partial = File(dir, "$name.partial")
        partial.outputStream().use(content)
        if (!partial.renameTo(target)) {
            partial.copyTo(target, overwrite = true)
            partial.delete()
        }
        target
    }

    fun uriFor(file: File): Uri = FileProvider.getUriForFile(context, "${context.packageName}.exports", file)

    /** Copies an export to a location the user picked (Storage Access Framework). */
    suspend fun copyTo(file: File, destination: Uri) = withContext(Dispatchers.IO) {
        val out = context.contentResolver.openOutputStream(destination) ?: error("Cannot open $destination")
        out.use { file.inputStream().use { input -> input.copyTo(it) } }
    }

    /** Deletes a document created through the Storage Access Framework; failures are ignored. */
    suspend fun discard(destination: Uri) {
        withContext(Dispatchers.IO) {
            try {
                DocumentsContract.deleteDocument(context.contentResolver, destination)
            } catch (_: Exception) {
                // The provider may not support deleting; an empty file is left behind then
            }
        }
    }

    /** Deletes exports older than [MAX_AGE]; called at app start and before each export. */
    suspend fun cleanUp() = withContext(Dispatchers.IO) {
        val cutoff = clock.now().toEpochMilliseconds() - MAX_AGE.inWholeMilliseconds
        dir.listFiles()?.filter { it.lastModified() < cutoff || it.name.endsWith(".partial") }?.forEach { it.delete() }
    }

    private companion object {
        const val DIR = "exports"
        val MAX_AGE = 24.hours
    }
}
