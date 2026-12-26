package gdn.stieglitz.rapport.domain

import kotlin.time.Duration
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** One call to the data source. Texts are technical and therefore not translated. */
data class DebugEntry(
    /** Unique within the log. */
    val id: Long,
    val at: Instant,
    val took: Duration,
    val message: String,
    val detail: String?,
    val error: Boolean,
) {
    override fun toString(): String = listOfNotNull("$at ${if (error) "ERROR " else ""}$message (${took.inWholeMilliseconds} ms)", detail)
        .joinToString("\n")
}

/**
 * The log of the developer mode: the last [MAX] entries. In memory only, because the app stores
 * no health data, and even the number of activities in a period would be some.
 */
class DebugLog {
    private val _entries = MutableStateFlow<List<DebugEntry>>(emptyList())

    /** Oldest first. */
    val entries: StateFlow<List<DebugEntry>> = _entries.asStateFlow()

    fun add(at: Instant, took: Duration, message: String, detail: String? = null, error: Boolean = false) = _entries.update { list ->
        (list + DebugEntry((list.lastOrNull()?.id ?: 0) + 1, at, took, message, detail, error)).takeLast(MAX)
    }

    fun clear() {
        _entries.value = emptyList()
    }

    /** The newest entries that fit into [maxLength] characters, oldest first: a shared text must not grow without limit. */
    fun export(maxLength: Int = MAX_EXPORT): String = entries.value.joinToString("\n").takeLast(maxLength)

    companion object {
        const val MAX = 500
        private const val MAX_EXPORT = 100_000
    }
}
