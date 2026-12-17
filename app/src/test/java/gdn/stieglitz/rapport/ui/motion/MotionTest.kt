package gdn.stieglitz.rapport.ui.motion

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MotionTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `an entrance starts at zero and ends at one`() {
        compose.mainClock.autoAdvance = false
        lateinit var progress: State<Float>
        compose.setContent { progress = rememberEntrance("week", id = "bars", durationMillis = 500) }
        assertEquals(0f, progress.value, 0f)
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals(1f, progress.value, 0f)
    }

    @Test
    fun `an entrance that already played does not play again`() {
        compose.mainClock.autoAdvance = false
        val played = mutableSetOf<Any>("week" to "bars")
        lateinit var progress: State<Float>
        compose.setContent {
            CompositionLocalProvider(LocalPlayedEntrances provides played) {
                progress = rememberEntrance("week", id = "bars", durationMillis = 500)
            }
        }
        assertEquals(1f, progress.value, 0f)
    }

    @Test
    fun `a played entrance is remembered`() {
        val played = mutableSetOf<Any>()
        compose.setContent {
            CompositionLocalProvider(LocalPlayedEntrances provides played) { rememberEntrance("week", id = "ring") }
        }
        compose.waitForIdle()
        assertTrue(("week" to "ring") in played)
    }
}
