package gdn.stieglitz.rapport.domain

import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.time.TimeSource

/**
 * Writes every call to [source] to the [log] while [enabled]: what was asked, how long it took
 * and how much came back or what failed. Never the measured values themselves.
 */
class LoggingActivitySource(
    private val source: ActivitySource,
    private val log: DebugLog,
    private val clock: Clock,
    /** Asked after each call: a call that outlives the developer mode must not fill the cleared log. */
    private val enabled: suspend () -> Boolean,
) : ActivitySource {

    override suspend fun availability(): SourceAvailability = logged("availability()", { it.name }) { source.availability() }

    override suspend fun access(): SourceAccess = logged(
        "access()",
        { "canReadActivities=${it.canReadActivities} historyLimited=${it.historyLimited} missingOptional=${it.missingOptional}" },
    ) { source.access() }

    override suspend fun activities(from: Instant, to: Instant): List<Activity> = logged(
        "activities($from, $to)",
        { "${it.size} records" },
        { list -> countPerApp(list) { it.sourceApp } },
    ) { source.activities(from, to) }

    override suspend fun heartRate(from: Instant, to: Instant): List<HeartRateSample> =
        logged("heartRate($from, $to)", { "${it.size} samples" }, { list -> countPerApp(list) { it.sourceApp } }) {
            source.heartRate(from, to)
        }

    override suspend fun steps(from: Instant, to: Instant): Long? =
        logged("steps($from, $to)", { if (it == null) "no data" else "has data" }) { source.steps(from, to) }

    private suspend fun <T> logged(call: String, result: (T) -> String, detail: (T) -> String? = { null }, block: suspend () -> T): T {
        val at = clock.now()
        val start = TimeSource.Monotonic.markNow()
        val value = try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val took = start.elapsedNow()
            val causes = generateSequence<Throwable>(e) { it.cause }.take(MAX_CAUSES).joinToString("\n")
            if (enabled()) log.add(at, took, "$call: failed", causes, error = true)
            throw e
        }
        val took = start.elapsedNow()
        if (enabled()) log.add(at, took, "$call: ${result(value)}", detail(value))
        return value
    }

    private companion object {
        const val MAX_CAUSES = 5
    }
}

/** One line per app with the number of its [items], for the developer mode; null without any. */
fun <T> countPerApp(items: List<T>, app: (T) -> String?): String? =
    items.groupingBy(app).eachCount().entries.joinToString("\n") { (name, n) -> "$name: $n" }.ifEmpty { null }
