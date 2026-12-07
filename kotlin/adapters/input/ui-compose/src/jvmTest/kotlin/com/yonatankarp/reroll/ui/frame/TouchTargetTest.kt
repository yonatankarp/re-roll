package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.ui.ReRoll
import com.yonatankarp.reroll.ui.fixtures.ABOUT
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.settled
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class TouchTargetTest {
    @Test
    fun `every control of the frame and the shelf is a fingertip wide and tall on a phone`() = onAPhone {
        // Given
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD)) }
        settled()
        val expected = emptyList<String>()

        // When
        val actual = controlsSmallerThanAFingertip()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every control of the frame and the open drawer is a fingertip wide and tall on a desktop`() = inADesktopWindow {
        // Given
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD)) }
        onNodeWithText(ABOUT).performClick()
        settled()
        val expected = emptyList<String>()

        // When
        val actual = controlsSmallerThanAFingertip()

        // Then
        assertEquals(expected, actual)
    }

    /** Each control whose touch area is under 48dp either way, by what it says. */
    private fun ComposeUiTest.controlsSmallerThanAFingertip(): List<String> {
        val fingertip = with(density) { 48.dp.toPx() }
        return onAllNodes(hasClickAction()).fetchSemanticsNodes()
            .filter { it.touchBoundsInRoot.width < fingertip || it.touchBoundsInRoot.height < fingertip }
            .map { it.config.toString() }
    }
}
