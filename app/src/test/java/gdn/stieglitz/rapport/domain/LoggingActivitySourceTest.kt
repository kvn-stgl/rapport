package gdn.stieglitz.rapport.domain

import gdn.stieglitz.rapport.testing.FakeActivitySource
import gdn.stieglitz.rapport.testing.activity
import gdn.stieglitz.rapport.testing.at
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoggingActivitySourceTest {
    private val from = at("2026-12-07T00:00")
    private val to = at("2026-12-14T00:00")
    private val fake = FakeActivitySource(activities = listOf(activity("2026-12-08T07:00").copy(sourceApp = "com.example")), steps = 4321)
    private val log = DebugLog()
    private var enabled = true
    private val source = LoggingActivitySource(fake, log, Clock.System) { enabled }

    @Test
    fun `logs what came back, but not the values`() = runTest {
        assertEquals(1, source.activities(from, to).size)
        assertEquals(4321L, source.steps(from, to))
        val (activities, steps) = log.entries.value
        assertTrue(activities.message.endsWith("1 records"))
        assertEquals("com.example: 1", activities.detail)
        assertFalse("${steps.message} ${steps.detail}".contains("4321"))
    }

    @Test
    fun `names the apps behind the heart rate, but not the values`() = runTest {
        fake.heartRate =
            listOf(HeartRateSample(from, 171, "com.watch"), HeartRateSample(from, 172, "com.watch"), HeartRateSample(from, 173))
        source.heartRate(from, to)
        val entry = log.entries.value.single()
        assertEquals("com.watch: 2\nnull: 1", entry.detail)
        // Not the whole entry: its timestamp may contain these digits
        assertFalse(entry.message.contains("17[123]".toRegex()))
    }

    @Test
    fun `logs and passes on errors`() = runTest {
        fake.throwOnce = SourceException(SourceException.Reason.RATE_LIMITED, IllegalStateException("quota"))
        val thrown = runCatching { source.activities(from, to) }.exceptionOrNull()
        assertTrue(thrown is SourceException)
        val entry = log.entries.value.single()
        assertTrue(entry.error)
        assertTrue(entry.detail!!.contains("quota"))
    }

    @Test
    fun `a cancelled call is no error, and nothing is logged while off`() = runTest {
        fake.throwOnce = CancellationException()
        assertTrue(runCatching { source.activities(from, to) }.exceptionOrNull() is CancellationException)
        enabled = false
        source.activities(from, to)
        assertEquals(emptyList<DebugEntry>(), log.entries.value)
    }

    @Test
    fun `a call that ends after the mode was turned off is not logged`() = runTest {
        val slow = object : ActivitySource by fake {
            override suspend fun steps(from: Instant, to: Instant): Long? {
                enabled = false
                return 1
            }
        }
        assertEquals(1L, LoggingActivitySource(slow, log, Clock.System) { enabled }.steps(from, to))
        assertEquals(emptyList<DebugEntry>(), log.entries.value)
    }

    @Test
    fun `keeps the newest entries and limits the exported text`() {
        repeat(DebugLog.MAX + 5) { log.add(from, Duration.ZERO, "call $it") }
        val entries = log.entries.value
        assertEquals(DebugLog.MAX, entries.size)
        assertEquals("call ${DebugLog.MAX + 4}", entries.last().message)
        assertEquals(entries.size, entries.distinctBy { it.id }.size)
        assertEquals(50, log.export(maxLength = 50).length)
    }
}
