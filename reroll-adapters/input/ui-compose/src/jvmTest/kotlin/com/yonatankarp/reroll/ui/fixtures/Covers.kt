package com.yonatankarp.reroll.ui.fixtures

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import com.yonatankarp.reroll.ui.shelf.COVER
import org.jetbrains.compose.resources.decodeToImageBitmap
import java.nio.file.Path
import kotlin.io.path.readBytes

/** The old road's cover, ready to draw, as a screen's state holds it once read. */
val OLD_ROAD_PAINTING: ImageBitmap =
    Path.of(requireNotNull(System.getProperty("reroll.repository"))).resolve(OLD_ROAD_COVER.value).readBytes().decodeToImageBitmap()

/** The old road's painting of the road through the pines, small: 597 by 334. */
val ROAD_PAINTING: ImageBitmap =
    Path.of(requireNotNull(System.getProperty("reroll.repository"))).resolve(ROAD_PAINTED.value).readBytes().decodeToImageBitmap()

/** The old road's painting of the road made safe, as the shipped paintings are: 1200 by 672. */
val SAFE_ROAD_PAINTING: ImageBitmap =
    Path.of(requireNotNull(System.getProperty("reroll.repository"))).resolve(SAFE_ROAD_PAINTED.value).readBytes().decodeToImageBitmap()

/** Waits until [count] covers are drawn, since they are read off the thread that draws. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.coversDrawn(count: Int) {
    waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithTag(COVER, useUnmergedTree = true).fetchSemanticsNodes().size == count }
}

/** How many covers are drawn, looked for inside the cards whose semantics they merge into. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.covers(): Int = onAllNodesWithTag(COVER, useUnmergedTree = true).fetchSemanticsNodes().size
