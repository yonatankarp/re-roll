package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inATabletWindow
import com.yonatankarp.reroll.ui.fixtures.titleOf
import kotlin.test.Test
import kotlin.test.assertEquals

// The old road's first scene on a tablet: its width holds the painting beside the page, which runs down the window's
// height, so no half of the screen is left empty under the choices.
@OptIn(ExperimentalTestApi::class)
class TabletSpreadTest {
    @Test
    fun `on a tablet the painting stands beside the scene and runs down the window`() = inATabletWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        ontoTheRoad()
        val expected = true to true

        // When
        val painting = onNode(hasTestTag(PAINTING) or hasTestTag(SHARP_PAINTING), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val story = onNodeWithTag(STORY).fetchSemanticsNode().boundsInRoot
        val window = onRoot().fetchSemanticsNode().boundsInRoot
        val actual = (painting.right <= story.left) to (painting.height > window.height / 2)

        // Then
        assertEquals(expected, actual)
    }

    /** Begins a run on the old road from the shelf. */
    private fun ComposeUiTest.ontoTheRoad() {
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(THE_ROAD_READS, substring = true).fetchSemanticsNodes().isNotEmpty() }
    }
}
