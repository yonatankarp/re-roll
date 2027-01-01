package com.yonatankarp.reroll.ui.moment

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.ui.fixtures.THE_PARTY_LEVELLED
import com.yonatankarp.reroll.ui.fixtures.THE_SHORT_REST_TAKEN
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theLevelBeingPicked
import com.yonatankarp.reroll.ui.fixtures.theLevelPickedAlone
import com.yonatankarp.reroll.ui.fixtures.theLevelsAllTaken
import com.yonatankarp.reroll.ui.fixtures.theSecondLevelBeingPicked
import com.yonatankarp.reroll.ui.frame.LocalWidthClass
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals

// The "Level up!" card on a phone while the player picks: folded to the player choosing and a line naming those done,
// so the picks stay in view, with Show unfolding the companions' rows.
@OptIn(ExperimentalTestApi::class)
class LevelCardFoldTest {
    @Test
    fun `those done are told by name in one line`() {
        // Given
        val table = listOf(
            listOf("Tobin") to "Tobin is done",
            listOf("Tobin", "Bram") to "Tobin and Bram are done",
            listOf("Tobin", "Bram", "Oren") to "Tobin, Bram and Oren are done",
        )
        val expected = table.map { it.second }

        // When
        val actual = table.map { doneLine(it.first) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the card folds to the player choosing and a line naming those done`() = onAPhone {
        // Given
        setContent { aCardAt(WidthClass.Phone, theLevelBeingPicked()) }
        val expected = listOf(0, 1, 1)

        // When
        val actual = listOf(
            onAllNodesWithContentDescription(", done", substring = true).fetchSemanticsNodes().size,
            onAllNodesWithContentDescription(", choosing", substring = true).fetchSemanticsNodes().size,
            onAllNodesWithText("Tobin, Bram and Oren are done").fetchSemanticsNodes().size,
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero still choosing for a second level is not named among those done`() = onAPhone {
        // Given
        setContent { aCardAt(WidthClass.Phone, theSecondLevelBeingPicked()) }
        val expected = 1

        // When
        val actual = onAllNodesWithText("Tobin, Bram and Oren are done").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `show unfolds the rows of those done`() = onAPhone {
        // Given
        setContent { aCardAt(WidthClass.Phone, theLevelBeingPicked()) }
        val expected = 3

        // When
        onNodeWithContentDescription("$SHOW $THE_DONE").performClick()
        val actual = onAllNodesWithContentDescription(", done", substring = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the button says hide once the rows are shown`() = onAPhone {
        // Given
        setContent { aCardAt(WidthClass.Phone, theLevelBeingPicked()) }
        val expected = listOf(0, 1)

        // When
        onNodeWithContentDescription("$SHOW $THE_DONE").performClick()
        val actual = listOf(
            onAllNodesWithText(SHOW, useUnmergedTree = true).fetchSemanticsNodes().size,
            onAllNodesWithText(HIDE, useUnmergedTree = true).fetchSemanticsNodes().size,
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hide folds them away again`() = onAPhone {
        // Given
        setContent { aCardAt(WidthClass.Phone, theLevelBeingPicked()) }
        val expected = 0

        // When
        onNodeWithContentDescription("$SHOW $THE_DONE").performClick()
        onNodeWithContentDescription("$HIDE $THE_DONE").performClick()
        val actual = onAllNodesWithContentDescription(", done", substring = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a card with every pick made keeps every row and no show`() = onAPhone {
        // Given
        setContent { aCardAt(WidthClass.Phone, theLevelsAllTaken()) }
        val expected = listOf(4, 0)

        // When
        val actual = listOf(
            onAllNodesWithContentDescription(", done", substring = true).fetchSemanticsNodes().size,
            onAllNodesWithContentDescription("$SHOW $THE_DONE").fetchSemanticsNodes().size,
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tablet's card keeps every row and no show`() = inADesktopWindow {
        // Given
        setContent { aCardAt(WidthClass.Tablet, theLevelBeingPicked()) }
        val expected = listOf(3, 0)

        // When
        val actual = listOf(
            onAllNodesWithContentDescription(", done", substring = true).fetchSemanticsNodes().size,
            onAllNodesWithContentDescription("$SHOW $THE_DONE").fetchSemanticsNodes().size,
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a folded card's title is set smaller than the fanfare's`() {
        // Given
        val fanfare = titleHeightAt(WidthClass.Desktop, theLevelBeingPicked())
        val expected = true

        // When
        val actual = titleHeightAt(WidthClass.Phone, theLevelBeingPicked()) < fanfare

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level reached with no pick under way keeps its fanfare on a phone`() {
        // Given
        val expected = titleHeightAt(WidthClass.Desktop, THE_PARTY_LEVELLED)

        // When
        val actual = titleHeightAt(WidthClass.Phone, THE_PARTY_LEVELLED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `show reads out whether the rows of those done are shown`() = onAPhone {
        // Given
        setContent { aCardAt(WidthClass.Phone, theLevelBeingPicked()) }
        val expected = listOf(HIDDEN, SHOWN)

        // When
        val folded = onNodeWithContentDescription("$SHOW $THE_DONE").fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)
        onNodeWithContentDescription("$SHOW $THE_DONE").performClick()
        val unfolded = onNodeWithContentDescription("$HIDE $THE_DONE").fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)
        val actual = listOf(folded, unfolded)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero alone choosing has no line of those done and no show`() = onAPhone {
        // Given
        setContent { aCardAt(WidthClass.Phone, theLevelPickedAlone()) }
        val expected = listOf(1, 0)

        // When
        val actual = listOf(
            onAllNodesWithContentDescription(", choosing", substring = true).fetchSemanticsNodes().size,
            onAllNodesWithContentDescription("$SHOW $THE_DONE").fetchSemanticsNodes().size,
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level's card that comes again after another moment comes folded`() = onAPhone {
        // Given
        val shown = mutableStateOf(theLevelBeingPicked())
        setContent { aCardAt(WidthClass.Phone, shown.value) }
        onNodeWithContentDescription("$SHOW $THE_DONE").performClick()
        val expected = 0

        // When
        shown.value = THE_SHORT_REST_TAKEN
        waitForIdle()
        shown.value = theLevelBeingPicked()
        waitForIdle()
        val actual = onAllNodesWithContentDescription(", done", substring = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }
}

/** [card] drawn as a screen [width] wide draws it. */
@Composable
private fun aCardAt(width: WidthClass, card: Card) =
    BookTheme { CompositionLocalProvider(LocalWidthClass provides width) { MomentCard(card) } }

/** How tall [card]'s title is set on a screen [width] wide. */
@OptIn(ExperimentalTestApi::class)
private fun titleHeightAt(width: WidthClass, card: Card): Int {
    var height = 0
    val measure: SemanticsNodeInteractionsProvider.() -> Unit = { height = onNodeWithText("Level up!").fetchSemanticsNode().size.height }
    when (width) {
        WidthClass.Phone -> onAPhone {
            setContent { aCardAt(width, card) }
            measure()
        }
        WidthClass.Tablet, WidthClass.Desktop -> inADesktopWindow {
            setContent { aCardAt(width, card) }
            measure()
        }
    }
    return height
}
