package gdn.stieglitz.rapport.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import gdn.stieglitz.rapport.ui.theme.RapportTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class AppShellScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun shell_light() {
        compose.setContent { RapportTheme(darkTheme = false, dynamicColor = false) { RapportAppUi() } }
        compose.onRoot().captureScreenshot("shell_light")
    }
}
