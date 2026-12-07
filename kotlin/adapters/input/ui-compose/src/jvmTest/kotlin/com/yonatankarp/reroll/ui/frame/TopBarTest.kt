package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.CHOOSE_AN_ADVENTURE
import com.yonatankarp.reroll.ui.fixtures.LARGER
import com.yonatankarp.reroll.ui.fixtures.RE_ROLL
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.settled
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class TopBarTest {
    @Test
    fun `on a phone at the largest text the game's name keeps to one line`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = 1

        // When
        atTheLargestText()
        val actual = nameLayout().lineCount

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone at the largest text the bar is no taller than on a desktop`() {
        // Given
        val onADesktop = pageTopAtTheLargestText(::inADesktopWindow)
        val expected = true

        // When
        val actual = pageTopAtTheLargestText(::onAPhone) <= onADesktop

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone at the largest text every control of the bar is inside the window`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = emptyList<String>()

        // When
        atTheLargestText()
        val window = onRoot().fetchSemanticsNode().boundsInRoot
        val actual = onAllNodes(hasClickAction()).fetchSemanticsNodes()
            .filter { it.boundsInRoot.left < window.left || it.boundsInRoot.right > window.right }
            .map { it.config.toString() }

        // Then
        assertEquals(expected, actual)
    }

    /** Steps the text up to its largest size, and waits for the screen to settle. */
    private fun ComposeUiTest.atTheLargestText() {
        repeat(LARGEST_STEP) { onNodeWithText(LARGER).performClick() }
        settled()
    }

    /** How the game's name on the bar is laid out. */
    private fun ComposeUiTest.nameLayout(): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        onNodeWithText(RE_ROLL).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        return layouts.single()
    }

    /** Where the page begins below the bar, at the top of its heading, in a [window] at the largest text. */
    private fun pageTopAtTheLargestText(window: (DesktopComposeUiTest.() -> Unit) -> Unit): Float {
        var top = Float.NaN
        window {
            setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
            atTheLargestText()
            top = onNodeWithText(CHOOSE_AN_ADVENTURE).getUnclippedBoundsInRoot().top.value
        }
        return top
    }

    private companion object {
        /** The steps up from the book's own text size to the largest. */
        const val LARGEST_STEP = 4
    }
}
