package gdn.stieglitz.rapport.ui.debug

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DebugStateTest {
    @Test
    fun `lists permissions by their short names`() = runTest {
        assertEquals("READ_EXERCISE\nREAD_STEPS", permissionsText { setOf("a.b.READ_STEPS", "a.b.READ_EXERCISE") })
        assertEquals("none", permissionsText { emptySet() })
    }

    @Test
    fun `an unsupported device shows the reason instead of crashing`() = runTest {
        assertTrue(permissionsText { throw UnsupportedOperationException("SDK version too low") }.contains("SDK version too low"))
    }
}
