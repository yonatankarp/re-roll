package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.application.port.input.shown.Rest
import com.yonatankarp.reroll.ui.fixtures.A_LONG_REST
import com.yonatankarp.reroll.ui.fixtures.A_SHORT_REST
import com.yonatankarp.reroll.ui.fixtures.LONG_REST
import com.yonatankarp.reroll.ui.fixtures.RESTORE_EVERYTHING
import com.yonatankarp.reroll.ui.fixtures.SHORT_REST
import com.yonatankarp.reroll.ui.fixtures.SPEND_HIT_DICE
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.theOldRoadAt
import kotlin.test.Test
import kotlin.test.assertEquals

// The party's camp, opened by the bar's Rest: the rests the scene offers, or why it offers none.
@OptIn(ExperimentalTestApi::class)
class CampTest {
    private val rested = mutableListOf<ChoiceGroup.Choice>()
    private var closed = 0

    private fun ComposeUiTest.theCampAt(stop: String) = setContent {
        aPlay(theOldRoadAt(stop, open = PlayScreen.Open.Camp), onRest = { rested += it }, onClose = { closed++ })
    }

    @Test
    fun `the camp shows each rest the scene offers with its small print`() = inADesktopWindow {
        // Given
        theCampAt("road")
        val expected = listOf(MAKE_CAMP, STOPS_TO_REST, A_SHORT_REST, SPEND_HIT_DICE, A_LONG_REST, RESTORE_EVERYTHING)

        // When
        val actual = expected.filter { onAllNodesWithText(it).fetchSemanticsNodes().size == 1 }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the camp is told to a screen reader as a pane titled make camp`() = inADesktopWindow {
        // Given
        theCampAt("road")
        val expected = 1

        // When
        val actual = onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, MAKE_CAMP)).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pressing a rest sends it up`() = inADesktopWindow {
        // Given
        theCampAt("road")
        val expected = listOf(LONG_REST)

        // When
        onNode(hasText(A_LONG_REST, substring = true) and hasClickAction()).performClick()
        val actual = rested.map { it.option }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the number key of a rest's seal takes it`() = inADesktopWindow {
        // Given
        theCampAt("road")
        waitForIdle()
        val expected = listOf(LONG_REST)

        // When
        onAllNodes(isFocused()).onLast().performKeyInput { pressKey(Key.Two) }
        waitForIdle()
        val actual = rested.map { it.option }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `not now holds the keyboard as the camp opens`() = inADesktopWindow {
        // Given
        theCampAt("road")
        val expected = listOf(NOT_NOW)

        // When
        waitForIdle()
        val actual = onAllNodes(isFocused()).onLast().fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `not now puts the camp away`() = inADesktopWindow {
        // Given
        theCampAt("road")
        val expected = 1

        // When
        onNodeWithText(NOT_NOW).performClick()
        val actual = closed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in a fight the camp says why there is no rest, and offers none`() = inADesktopWindow {
        // Given
        theCampAt("fight")
        val expected = listOf(1, 1, 0)

        // When
        val actual = listOf(NO_REST, WHY_NO_REST, A_SHORT_REST).map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in a fight going on the camp says it is a fight that keeps the party from resting`() = inADesktopWindow {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight()), open = PlayScreen.Open.Camp)) }
        val expected = listOf(1, 0)

        // When
        val actual = listOf(NO_REST_IN_A_FIGHT, WHY_NO_REST).map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rest shown in full gives its name, how long it takes and what it comes to for each of the party`() = inADesktopWindow {
        // Given
        val page = Page.of(aWalkOnTheOldRoad(at = "road")).copy(camp = mapOf(SHORT_REST to A_FULL_SHORT_REST))
        setContent { aPlay(theOldRoadOn(page, open = PlayScreen.Open.Camp)) }
        val expected = listOf("Short rest", "1 hour", SPEND_HIT_DICE) + A_FULL_SHORT_REST.preview + A_LONG_REST

        // When
        val actual = expected.filter { onAllNodesWithText(it).fetchSemanticsNodes().size == 1 }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val A_FULL_SHORT_REST = Rest(
            "Short rest", "1 hour", Icon.ShortRest,
            listOf("Ash, 9 of 12 HP and 2 of 3 Hit Dice (d10)", "Wren, 7 of 7 HP and 1 of 1 Hit Dice (d6)"),
        )
    }
}
