package com.yonatankarp.reroll.ui.board

import androidx.compose.foundation.layout.Row
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.fixtures.AtTextSize
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.frame.TextSize
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin chief's token with no picture, at the regular and the largest text: its initials are fitted to the disc
// its ring leaves, not to the player's text size, so they stand the same size either way and inside their share of it.
@OptIn(ExperimentalTestApi::class)
class TokenInitialsTest {
    private val chief = RecordedView.of("combat-gained").combat.fighters.single { it.name == CHIEF }.let {
        Combat.Fighter(it.id, it.name, it.side, false, it.details, it.square, null, it.aimedAt, it.reach, it.cover, it.whyNot, 0, null, emptyList(), it.kind)
    }

    @Test
    fun `a tokens initials stand the same size at any text size`() = inADesktopWindow {
        // Given
        tokens(TOKEN)
        val expected = true

        // When
        val (regular, largest) = initials()
        val actual = regular.size == largest.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tokens initials stand inside their share of the disc its ring leaves, and fill it across or down`() = inADesktopWindow {
        // Given
        tokens(TOKEN)
        val share = with(density) { ((TOKEN - Battle.tokenRing * 2) * Battle.INITIAL_SHARE).toPx() }
        val expected = listOf(true, true)

        // When
        val largest = initials().last()
        val actual = listOf(
            largest.width <= share + HALF_PIXEL && largest.height <= share + HALF_PIXEL,
            maxOf(largest.width, largest.height) >= share * MOSTLY,
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tokens initials lie inside the round disc its ring leaves, their corners too`() = inADesktopWindow {
        // Given
        tokens(TOKEN)
        val radius = with(density) { ((TOKEN - Battle.tokenRing * 2) / 2).toPx() }
        val token = onAllNodes(hasContentDescription(CHIEF, substring = true)).fetchSemanticsNodes().map { it.boundsInRoot }.maxBy { it.left }
        val expected = true

        // When
        val largest = initials().last()
        val farthest = listOf(largest.topLeft, largest.topRight, largest.bottomLeft, largest.bottomRight).maxOf { (it - token.center).getDistance() }
        val actual = farthest <= radius + HALF_PIXEL

        // Then
        assertEquals(expected, actual, "the initials at $largest reach ${farthest}px from the token's centre, its disc ${radius}px across half")
    }

    /** The chief's token [size] across, drawn at the regular text size and beside it at the largest. */
    private fun ComposeUiTest.tokens(size: Dp) {
        setContent {
            BookTheme {
                Row {
                    AtTextSize(TextSize.Regular) { Token(chief, null, size) }
                    AtTextSize(TextSize.Largest) { Token(chief, null, size) }
                }
            }
        }
        waitForIdle()
    }

    /** Where the chief's initials are drawn on each token, the regular text size's first. */
    private fun ComposeUiTest.initials(): List<Rect> =
        onAllNodesWithText(initials(CHIEF), useUnmergedTree = true).fetchSemanticsNodes().map { it.boundsInRoot }.sortedBy { it.left }

    private companion object {
        const val CHIEF = "Goblin Chief"
        val TOKEN = 48.dp
        const val HALF_PIXEL = 0.5f

        /** How much of its share, across or down, the initials fill at the least. */
        const val MOSTLY = 0.8f
    }
}
