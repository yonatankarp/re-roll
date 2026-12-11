package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.fixtures.titleOf
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class FrameWidthTest {
    @Test
    fun `in a phone's window the frame lays the shelf out for a phone`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE)) }
        settled()
        val expected = true

        // When
        val actual = theSecondCardIsBelowTheFirst()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in a desktop window the frame lays the shelf out for a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE)) }
        settled()
        val expected = false

        // When
        val actual = theSecondCardIsBelowTheFirst()

        // Then
        assertEquals(expected, actual)
    }

    /** The shelf lists by title, so the old road's card, the ambush, comes first. */
    private fun ComposeUiTest.theSecondCardIsBelowTheFirst(): Boolean =
        onNodeWithText(titleOf(MERE_LANE)).getUnclippedBoundsInRoot().top >=
            onNodeWithText(titleOf(THE_OLD_ROAD)).getUnclippedBoundsInRoot().bottom
}
