package com.yonatankarp.reroll.ui.shelf

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.titleOf
import kotlin.test.Test
import kotlin.test.assertEquals

// The desktop's shelf with no save kept: the left page, under its heading, holds the first adventure's cover and words
// down most of its height, rather than standing empty.
@OptIn(ExperimentalTestApi::class)
class FrontispieceTest {
    @Test
    fun `with no save kept the left page shows the first adventure down most of its height`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(titleOf(THE_OLD_ROAD)).fetchSemanticsNodes().isNotEmpty() }
        val expected = listOf(true)

        // When
        val window = onRoot().fetchSemanticsNode().boundsInRoot
        val actual = onAllNodesWithTag(FRONTISPIECE, useUnmergedTree = true).fetchSemanticsNodes().map { it.boundsInRoot.height > window.height / 2 }

        // Then
        assertEquals(expected, actual)
    }
}
