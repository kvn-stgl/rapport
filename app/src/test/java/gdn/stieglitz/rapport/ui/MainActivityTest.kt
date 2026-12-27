package gdn.stieglitz.rapport.ui

import android.os.Bundle
import gdn.stieglitz.rapport.RapportApp
import gdn.stieglitz.rapport.domain.Exclusions
import gdn.stieglitz.rapport.testing.activity
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class MainActivityTest {
    private val excluded = (RuntimeEnvironment.getApplication() as RapportApp).container.excluded
    private val gym = Exclusions.NONE.exclude(activity("2026-12-07T18:05"))

    private fun save() = Bundle().also { Robolectric.buildActivity(MainActivity::class.java).create().saveInstanceState(it) }

    @Test
    fun `activities stay left out when Android ends the process in the background`() {
        excluded.value = gym
        val state = save()
        // What a new process starts with
        excluded.value = Exclusions.NONE
        Robolectric.buildActivity(MainActivity::class.java).create(state)
        assertEquals(gym, excluded.value)
    }

    @Test
    fun `an old state does not replace the choice of the running process`() {
        excluded.value = gym
        val state = save()
        val newer = gym.exclude(activity("2026-12-08T18:05"))
        excluded.value = newer
        Robolectric.buildActivity(MainActivity::class.java).create(state)
        assertEquals(newer, excluded.value)
    }
}
