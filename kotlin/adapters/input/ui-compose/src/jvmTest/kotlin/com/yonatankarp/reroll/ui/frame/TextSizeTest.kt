package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.height
import com.yonatankarp.reroll.ui.ReRoll
import com.yonatankarp.reroll.ui.fixtures.CHOOSE_AN_ADVENTURE
import com.yonatankarp.reroll.ui.fixtures.LARGER
import com.yonatankarp.reroll.ui.fixtures.SMALLER
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.settled
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class TextSizeTest {
    @Test
    fun `a step up makes the text of the page larger by a step`() = inADesktopWindow {
        // Given
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD)) }
        settled()
        val regular = onNodeWithText(CHOOSE_AN_ADVENTURE).getUnclippedBoundsInRoot().height.value
        val expected = regular * TextSize.Large.percent / TextSize.Regular.percent

        // When
        onNodeWithText(LARGER).performClick()
        settled()
        val actual = onNodeWithText(CHOOSE_AN_ADVENTURE).getUnclippedBoundsInRoot().height.value

        // Then
        assertEquals(expected, actual, absoluteTolerance = 1f)
    }

    @Test
    fun `a step down after a step up brings the text back to its size`() = inADesktopWindow {
        // Given
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD)) }
        settled()
        val expected = onNodeWithText(CHOOSE_AN_ADVENTURE).getUnclippedBoundsInRoot().height.value

        // When
        onNodeWithText(LARGER).performClick()
        onNodeWithText(SMALLER).performClick()
        settled()
        val actual = onNodeWithText(CHOOSE_AN_ADVENTURE).getUnclippedBoundsInRoot().height.value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the text cannot be made smaller than the book's own size`() = inADesktopWindow {
        // Given
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD)) }

        // When
        val actual = onNodeWithText(SMALLER)

        // Then
        actual.assertIsNotEnabled()
    }

    @Test
    fun `the text cannot be made larger than its largest step`() = inADesktopWindow {
        // Given
        setContent { ReRoll(aShelfOf(THE_OLD_ROAD)) }
        val steps = TextSize.entries.size - 1

        // When
        repeat(steps) { onNodeWithText(LARGER).performClick() }
        val actual = onNodeWithText(LARGER)

        // Then
        actual.assertIsNotEnabled()
    }
}
