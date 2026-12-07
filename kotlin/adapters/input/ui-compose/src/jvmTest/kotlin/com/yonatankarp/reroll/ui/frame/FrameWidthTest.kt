package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import com.yonatankarp.reroll.ui.ReRoll
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.settled
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class FrameWidthTest {
    @Test
    fun `in a phone's window the frame lays the shelf out for a phone`() = onAPhone {
        // Given
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD, MERE_LANE)) }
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
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD, MERE_LANE)) }
        settled()
        val expected = false

        // When
        val actual = theSecondCardIsBelowTheFirst()

        // Then
        assertEquals(expected, actual)
    }

    /** The shelf lists by id, so mere-lane's card comes first. */
    private fun ComposeUiTest.theSecondCardIsBelowTheFirst(): Boolean =
        onNodeWithText(THE_OLD_ROAD).getUnclippedBoundsInRoot().top >= onNodeWithText(MERE_LANE).getUnclippedBoundsInRoot().bottom
}
