package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.LARGER
import com.yonatankarp.reroll.ui.fixtures.LEAVE
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.PlatformBack
import com.yonatankarp.reroll.ui.fixtures.SMALLER
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.inATabletWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.look.Sizes
import kotlin.test.Test
import kotlin.test.assertEquals

// The figures the player's sheet keeps in view, in the top bar during a run of the old road, where Ash, the hero, has
// 9 hit points of 12 and an armour class of 16.
@OptIn(ExperimentalTestApi::class)
class PlayerFiguresTest {
    private val ashsFigures = "Ash, Hit points 9 of 12, Armour class 16"

    @Test
    fun `on a desktop the bar shows the hero's name and each of the figures their sheet keeps in view`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = 1

        // When
        ontoTheRoad()
        val actual = onAllNodesWithText("Ash  Hit points 9 of 12  Armour class 16").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop the figures end a gap before the text size's buttons, away from the name`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = Sizes.near

        // When
        ontoTheRoad()
        val actual = onNodeWithText(SMALLER).getUnclippedBoundsInRoot().left -
            onNodeWithContentDescription(ashsFigures).getUnclippedBoundsInRoot().right

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the bar's figures are read out one after another`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = 1

        // When
        ontoTheRoad()
        val actual = onAllNodesWithContentDescription(ashsFigures).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the bar shows only the first figure`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = 1

        // When
        ontoTheRoad()
        val actual = onAllNodesWithContentDescription("Hit points 9 of 12").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the bar shows the first figure's value without its label`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = 1

        // When
        ontoTheRoad()
        val actual = onAllNodesWithText("9 of 12").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the largest text leaves the figures out rather than cut short`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        ontoTheRoad()
        val expected = 0

        // When
        repeat(TextSize.Largest.ordinal) { onNodeWithText(LARGER).performClick() }
        settled()
        // The figures stay in the tree; left out, they are not placed in the bar.
        val actual = onAllNodesWithContentDescription("Hit points 9 of 12").fetchSemanticsNodes().count { it.layoutInfo.isPlaced }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a tablet the bar shows the hero's name and each of the figures whole`() = inATabletWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = 1

        // When
        ontoTheRoad()
        val actual = onAllNodesWithContentDescription(ashsFigures).fetchSemanticsNodes().count { it.layoutInfo.isPlaced }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the bar shows no figures on the shelf`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = 0

        // When
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(titleOf(THE_OLD_ROAD)).fetchSemanticsNodes().isNotEmpty() }
        val actual = onAllNodesWithContentDescription(ashsFigures).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the bar's figures go once the run is left`() = inADesktopWindow {
        // Given
        val back = PlatformBack()
        setContent { back.watched { TheGame(aShelfOf(THE_OLD_ROAD)) } }
        ontoTheRoad()
        val expected = 0

        // When
        with(back) { pressBack() }
        onNodeWithText(LEAVE).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(titleOf(THE_OLD_ROAD)).fetchSemanticsNodes().isNotEmpty() }
        val actual = onAllNodesWithContentDescription(ashsFigures).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone at the largest text every control of the bar stays inside the window during a run`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        ontoTheRoad()
        val expected = emptyList<String>()

        // When
        repeat(LARGEST_STEP) { onNodeWithText(LARGER).performClick() }
        settled()
        val window = onRoot().fetchSemanticsNode().boundsInRoot
        val actual = onAllNodes(hasClickAction()).fetchSemanticsNodes()
            .filter { it.boundsInRoot.left < window.left || it.boundsInRoot.right > window.right }
            .map { it.config.toString() }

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
        /** The steps up from the book's own text size to the largest. */
        const val LARGEST_STEP = 4
    }
}
