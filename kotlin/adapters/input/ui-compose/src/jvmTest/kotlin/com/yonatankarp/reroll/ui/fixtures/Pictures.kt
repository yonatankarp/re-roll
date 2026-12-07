package com.yonatankarp.reroll.ui.fixtures

import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import io.github.takahirom.roborazzi.captureRoboImage

/**
 * Takes a picture of the whole window, popups and sheets included, once everything has settled, and compares it with
 * the committed picture of [name] when Roborazzi is asked to verify (CI, on Linux), or records it when asked to record.
 * Asked neither, as in a local check, it only renders.
 */
@OptIn(ExperimentalTestApi::class)
fun DesktopComposeUiTest.picture(name: String) {
    settled()
    captureToImage().captureRoboImage("$SCREENSHOTS/$name.png")
}

/** Where the committed pictures are kept, from the module's folder, where the tests run. */
const val SCREENSHOTS = "src/jvmTest/screenshots"
