package com.yonatankarp.reroll.ui.shelf

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.unit.DpRect
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.LOAD_A_GAME
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.SLATE_ROOFS
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ORCHARD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.coversDrawn
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.inATabletWindow
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.look.Sizes
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals

// The old road and Mere Lane side by side in one row of the shelf, their words of different lengths: their cards
// stand level, each part of one at the height of the other's.
@OptIn(ExperimentalTestApi::class)
class ShelfRowsTest {
    private val row = listOf(THE_OLD_ROAD, MERE_LANE)

    /** Each part of a row's cards that every card of it should share, with how many different values the row has. */
    private val level = mapOf(
        "card top" to 1, "card foot" to 1, "cover top" to 1, "cover height" to 1, "cover inset" to 1, "title top" to 1,
    )

    @Test
    fun `cards in one row beside continue stand level on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(*row.toTypedArray()), chest = Chest().apply { keep(aWalkOnTheOldRoad(), "on the road") }) }
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(LOAD_A_GAME, substring = true).fetchSemanticsNodes().isNotEmpty() }
        coversDrawn(3)
        val expected = level

        // When
        val actual = howLevel()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cards in one row stand level on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(*row.toTypedArray())) }
        coversDrawn(2)
        val expected = level

        // When
        val actual = howLevel()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cards in one row stand level on a tablet`() = inATabletWindow {
        // Given
        setContent { TheGame(aShelfOf(*row.toTypedArray())) }
        coversDrawn(2)
        val expected = level

        // When
        val actual = howLevel()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cards in one row stand a margin apart on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(*row.toTypedArray())) }
        coversDrawn(2)
        val expected = Sizes.margin

        // When
        val (first, second) = row.map { onAllNodes(hasText(titleOf(it)) and hasClickAction()).onFirst().getUnclippedBoundsInRoot() }
        val actual = second.left - first.right

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blurb that takes a second line keeps its row level on a desktop`() = inADesktopWindow {
        // Given
        val roofs = listOf(SLATE_ROOFS, THE_ORCHARD)
        setContent { TheGame(aShelfOf(*roofs.toTypedArray())) }
        waitUntil(timeoutMillis = PATIENCE) { onAllNodes(hasText(titleOf(THE_ORCHARD)) and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }
        val expected = 1

        // When
        val actual = roofs.map { onAllNodes(hasText(titleOf(it)) and hasClickAction()).onFirst().getUnclippedBoundsInRoot().bottom }.distinct().size

        // Then
        assertEquals(expected, actual)
    }

    /** How many different values the row's cards have of each part, measured to a tenth of a dp. */
    private fun ComposeUiTest.howLevel(): Map<String, Int> {
        val covers = onAllNodesWithTag(COVER, useUnmergedTree = true).fetchSemanticsNodes().map { it.boundsInRootDp() }
        val parts = row.map { adventure ->
            val card = onAllNodes(hasText(titleOf(adventure)) and hasClickAction()).onFirst().getUnclippedBoundsInRoot()
            val title = onAllNodes(hasText(titleOf(adventure)) and hasAnyAncestor(hasClickAction()), useUnmergedTree = true)
                .onFirst().getUnclippedBoundsInRoot()
            val cover = covers.single { it.left >= card.left && it.right <= card.right && it.top >= card.top && it.bottom <= card.bottom }
            mapOf(
                "card top" to card.top, "card foot" to card.bottom, "cover top" to cover.top, "cover height" to cover.bottom - cover.top,
                "cover inset" to cover.left - card.left, "title top" to title.top,
            )
        }
        return level.keys.associateWith { part -> parts.map { (it.getValue(part).value * TENTHS).roundToInt() }.distinct().size }
    }

    private fun androidx.compose.ui.semantics.SemanticsNode.boundsInRootDp(): DpRect = with(layoutInfo.density) {
        DpRect(boundsInRoot.left.toDp(), boundsInRoot.top.toDp(), boundsInRoot.right.toDp(), boundsInRoot.bottom.toDp())
    }

    private companion object {
        /** Tenths of a dp in a dp. */
        const val TENTHS = 10
    }
}

