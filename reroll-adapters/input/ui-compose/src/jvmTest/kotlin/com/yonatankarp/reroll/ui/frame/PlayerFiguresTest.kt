package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.LEAVE
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.PLAY_AGAIN
import com.yonatankarp.reroll.ui.fixtures.PlatformBack
import com.yonatankarp.reroll.ui.fixtures.REST
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_READS
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.inATabletWindow
import com.yonatankarp.reroll.ui.fixtures.largerBy
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.table.YOURS
import kotlin.test.Test
import kotlin.test.assertEquals

// The hero's vitals, the figures the player's sheet keeps in view, in the top bar during a run of the old road, where
// Ash, the hero, has 9 hit points of 12 and an armour class of 16.
@OptIn(ExperimentalTestApi::class)
class PlayerFiguresTest {
    private val ashsFigures = "Ash, HP 9/12, AC 16"

    @Test
    fun `on a desktop the bar shows the hero's name and each figure their sheet keeps in view by its label`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = 1

        // When
        ontoTheRoad()
        val actual = onAllNodesWithText(ASHS_FIGURES, useUnmergedTree = true).fetchSemanticsNodes().count { it.layoutInfo.isPlaced }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop the vitals end before the bar's rest`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = true

        // When
        ontoTheRoad()
        val actual = onNodeWithContentDescription(ashsFigures).getUnclippedBoundsInRoot().right <=
            onNodeWithContentDescription(REST).getUnclippedBoundsInRoot().left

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
    fun `on a phone at the book's own text size the bar shows each figure by its label`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = 1

        // When
        ontoTheRoad()
        val actual = onAllNodesWithText(ASHS_FIGURES, useUnmergedTree = true).fetchSemanticsNodes().count { it.layoutInfo.isPlaced }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone at the largest text the figures still stand whole by their labels beside the name, the bar holding only the menu besides`() = onAPhone {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        ontoTheRoad()
        val expected = 1

        // When
        largerBy(TextSize.Largest.ordinal)
        settled()
        val actual = onAllNodesWithText(ASHS_FIGURES, useUnmergedTree = true).fetchSemanticsNodes().count { it.layoutInfo.isPlaced }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a tablet the bar shows the hero's name and each of the figures whole by its label`() = inATabletWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = 1

        // When
        ontoTheRoad()
        val actual = onAllNodesWithText(ASHS_FIGURES, useUnmergedTree = true).fetchSemanticsNodes().count { it.layoutInfo.isPlaced }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the hero has died the bar and the party under the plate read them fallen, not their last hit points`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        ontoTheRoad()
        val expected = mapOf("Ash, $FALLEN" to 1, "Ash, $YOURS, $FALLEN" to 1, ashsFigures to 0)

        // When
        take("Take the hill path", THE_AMBUSH_READS)
        take("Scimitar", PLAY_AGAIN)
        val actual = expected.keys.associateWith { onAllNodesWithContentDescription(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the hero has died the party under the plate shows them fallen, not their last hit points`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        ontoTheRoad()
        val expected = mapOf(FALLEN to 2, "9/12" to 0)

        // When
        take("Take the hill path", THE_AMBUSH_READS)
        take("Scimitar", PLAY_AGAIN)
        val actual = expected.keys.associateWith { words ->
            onAllNodesWithText(words, useUnmergedTree = true).fetchSemanticsNodes().count { it.layoutInfo.isPlaced }
        }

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
        largerBy(LARGEST_STEP)
        settled()
        // The game's own window: the menu closed gives the keyboard back to its button, whose name hangs in a tip of its own.
        val window = onAllNodes(isRoot()).fetchSemanticsNodes().first().boundsInRoot
        val actual = onAllNodes(hasClickAction()).fetchSemanticsNodes()
            .filter { it.boundsInRoot.left < window.left || it.boundsInRoot.right > window.right }
            .map { it.config.toString() }

        // Then
        assertEquals(expected, actual)
    }

    /** Takes [choice] and waits for [next] to be told. */
    private fun ComposeUiTest.take(choice: String, next: String) {
        onNodeWithText(choice, substring = true).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(next, substring = true).fetchSemanticsNodes().isNotEmpty() }
    }

    /** Begins a run on the old road from the shelf. */
    private fun ComposeUiTest.ontoTheRoad() {
        onNodeWithText(titleOf(THE_OLD_ROAD)).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(BEGIN).performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(THE_ROAD_READS, substring = true).fetchSemanticsNodes().isNotEmpty() }
    }

    private companion object {
        /** Ash's figures as the bar shows them where there is room, each by its label. */
        const val ASHS_FIGURES = "HP 9/12 · AC 16"

        /** The steps up from the book's own text size to the largest. */
        const val LARGEST_STEP = 4
    }
}
