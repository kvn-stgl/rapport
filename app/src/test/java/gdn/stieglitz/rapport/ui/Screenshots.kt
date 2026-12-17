package gdn.stieglitz.rapport.ui

import androidx.compose.ui.test.SemanticsNodeInteraction
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage

/**
 * Captures a reference screenshot under `app/src/test/screenshots/`.
 *
 * References are recorded on macOS and verified on Linux in CI; anti-aliasing differs a
 * little between the two, so a change below 1 % of the pixels is not a failure.
 */
@OptIn(ExperimentalRoborazziApi::class)
fun SemanticsNodeInteraction.captureScreenshot(name: String) {
    captureRoboImage(
        filePath = "src/test/screenshots/$name.png",
        roborazziOptions = RoborazziOptions(
            compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f),
        ),
    )
}

/** Captures a reference image of a bitmap, such as a rendered PDF page, with the same tolerance. */
@OptIn(ExperimentalRoborazziApi::class)
fun android.graphics.Bitmap.captureScreenshot(name: String) {
    captureRoboImage(
        filePath = "src/test/screenshots/$name.png",
        roborazziOptions = RoborazziOptions(
            compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f),
        ),
    )
}
