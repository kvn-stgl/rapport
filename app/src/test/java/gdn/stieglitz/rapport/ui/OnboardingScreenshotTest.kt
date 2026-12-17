package gdn.stieglitz.rapport.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import gdn.stieglitz.rapport.domain.SourceAvailability
import gdn.stieglitz.rapport.ui.onboarding.ConnectScreen
import gdn.stieglitz.rapport.ui.onboarding.PrivacyScreen
import gdn.stieglitz.rapport.ui.onboarding.UnavailableScreen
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
class OnboardingScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private fun capture(name: String, dark: Boolean = false, content: @Composable () -> Unit) {
        compose.setContent {
            RapportTheme(darkTheme = dark, dynamicColor = false) {
                Surface { content() }
            }
        }
        compose.onRoot().captureScreenshot(name)
    }

    @Test
    fun connect_light() = capture("connect_light") { ConnectScreen(onConnect = {}, onOpenSettings = {}, showSettingsLink = false) }

    @Test
    @Config(qualifiers = "+de-night")
    fun connect_dark_de() = capture("connect_dark_de", dark = true) {
        ConnectScreen(onConnect = {}, onOpenSettings = {}, showSettingsLink = false)
    }

    @Test
    fun connect_after_denial() = capture("connect_after_denial") {
        ConnectScreen(onConnect = {}, onOpenSettings = {}, showSettingsLink = true)
    }

    @Test
    fun unavailable_install() = capture("unavailable_install") { UnavailableScreen(SourceAvailability.NEEDS_INSTALL_OR_UPDATE) }

    @Test
    fun privacy() = capture("privacy") { PrivacyScreen(onClose = {}) }
}
