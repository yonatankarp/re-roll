package com.yonatankarp.reroll.ui.fixtures

import androidx.compose.runtime.remember
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.application.port.input.play.Session

/** The game over the old road, its run begun from the shelf and standing as [walk] does, the journal's button in view. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.begunAt(walk: Session) {
    setContent { TheGame(aShelfOf(THE_OLD_ROAD), starts = remember { StartsAt(walk) }) }
    onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
    waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
    onNodeWithText(BEGIN).performClick()
    waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithContentDescription(JOURNAL).fetchSemanticsNodes().isNotEmpty() }
    waitForIdle()
}

/** What the old road's content asks to be credited with, made up: its rules' attribution, then two of its pictures. */
val THE_OLD_ROADS_CREDITS = listOf(
    "The old road's rules draw on the Lantern Codex by Imaginary Press, under the Creative Commons Attribution 4.0 licence.",
    "“A Road at Dusk” by Ben Hollow (public domain), https://example.org/road.webp; cropped, WebP",
    "“The Mere at Noon” by Cy Fenn (CC BY 3.0), https://example.org/mere.webp",
)
