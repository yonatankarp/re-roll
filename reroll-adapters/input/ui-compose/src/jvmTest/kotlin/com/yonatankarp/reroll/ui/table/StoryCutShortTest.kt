package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.largerBy
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.frame.TextSize
import kotlin.test.Test
import kotlin.test.assertEquals

// The old road's scene on a phone at the largest text, too long for the room the choices leave it: it scrolls, and
// where it runs on past its foot it fades into the page there, so no line stands cut in half.
@OptIn(ExperimentalTestApi::class)
class StoryCutShortTest {
    @Test
    fun `on a phone at the largest text no ink is drawn at the foot of a scene that runs on`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        ontoTheRoad()
        largerBy(TextSize.Largest.ordinal)
        settled()
        val expected = 0

        // When
        val drawn = onNodeWithTag(STORY).captureToImage().toPixelMap()
        val actual = (0 until drawn.width).sumOf { across -> (1..FOOT).count { up -> drawn[across, drawn.height - up].luminance() < INK } }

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

    private companion object {
        /** Darker than this is ink, not the page. */
        const val INK = 0.3f

        /** The rows at the scene's foot where a line cut short would show, in pixels. */
        const val FOOT = 6
    }
}
