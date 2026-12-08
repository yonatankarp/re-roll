package com.yonatankarp.reroll.ui.fixtures

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import io.github.takahirom.roborazzi.captureRoboImage

/** A picture of the whole window, popups and sheets included, once everything has settled. */
@OptIn(ExperimentalTestApi::class)
fun DesktopComposeUiTest.window(): ImageBitmap {
    settled()
    return captureToImage()
}

/**
 * Compares [actual] with the committed picture [expected] when Roborazzi is asked to verify (CI, on Linux), or records
 * it when asked to record. Asked neither, as in a local check, it only renders.
 */
fun assertPicture(expected: String, actual: ImageBitmap) {
    actual.captureRoboImage("$SCREENSHOTS/$expected.png")
}

/** Where the committed pictures are kept, from the module's folder, where the tests run. */
const val SCREENSHOTS = "src/jvmTest/screenshots"
