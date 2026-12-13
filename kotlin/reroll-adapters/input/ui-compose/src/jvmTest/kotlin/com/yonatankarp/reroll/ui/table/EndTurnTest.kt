package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.WidthClass
import kotlin.test.Test
import kotlin.test.assertEquals

// The wizard Corin Vale's first turn in the fight on the road as the old game recorded it, its End your turn marked by
// the fight as the choice that ends the turn: pinned at the foot of the actions, apart from the rest.
@OptIn(ExperimentalTestApi::class)
class EndTurnTest {
    private val theTurn = Page.of(aWalkInTheFight())
    private val theFight = theOldRoadOn(theTurn)

    @Test
    fun `the turns end is not listed among the other choices`() {
        // Given
        val expected = emptyList<Option.Id>()

        // When
        val actual = theFight.listed.flatMap { it.choices }.map { it.option }.filter { it == END_TURN }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the key that picks the turns end is the last of the twenty four choices numbered`() {
        // Given
        val expected = 24 to END_TURN

        // When
        val actual = theFight.endTurnKey to theFight.numbered.last().option

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a turns end drawn first among the choices is still numbered last so the seals of the rest run on from 1`() {
        // Given
        val end = requireNotNull(theTurn.choiceOf(END_TURN))
        val rest = theTurn.choices.map { group -> ChoiceGroup(group.title, group.choices - end) }
        val screen = theOldRoadOn(theTurn.copy(choices = listOf(ChoiceGroup(null, listOf(end))) + rest))
        val expected = rest.flatMap { it.choices } + end

        // When
        val actual = screen.numbered

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with a goblin picked the turns end has no number key as only what is aimed at the goblin is numbered`() {
        // Given
        val expected: Int? = null

        // When
        val actual = theFight.copy(picked = THE_CHIEF).endTurnKey

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the wizards own token picked the turns end is pinned once and not listed again`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight.copy(picked = ActorId.PLAYER)) }
        val expected = 1

        // When
        val actual = onAllNodesWithText(END_YOUR_TURN).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pressing the pinned end your turn ends the turn`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Option.Id>()
        setContent { aPlay(theFight, onChoose = { chosen += it.option }) }
        val expected = listOf(END_TURN)

        // When
        onNodeWithText(END_YOUR_TURN).performClick()
        waitForIdle()
        val actual = chosen.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the turns end is pinned at the foot of the sheet and ends the turn`() = onAPhone {
        // Given
        val chosen = mutableListOf<Option.Id>()
        setContent { aPlay(theFight, WidthClass.Phone, onChoose = { chosen += it.option }) }
        val expected = listOf(END_TURN)

        // When
        onNodeWithText(END_YOUR_TURN).performClick()
        waitForIdle()
        val actual = chosen.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the number key under the pinned seal ends the turn`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Option.Id>()
        val withNineChoices = theTurn.copy(choices = theTurn.choices.takeLast(2))
        setContent { aPlay(theOldRoadOn(withNineChoices), onChoose = { chosen += it.option }) }
        val expected = listOf(END_TURN)

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.Nine) }
        waitForIdle()
        val actual = chosen.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the pinned end your turn bears the seal of the number key that picks it`() = inADesktopWindow {
        // Given
        val withNineChoices = theTurn.copy(choices = theTurn.choices.takeLast(2))
        setContent { aPlay(theOldRoadOn(withNineChoices)) }
        val expected = 1

        // When
        val actual = onAllNodes(hasText(END_YOUR_TURN) and hasText(NINE)).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val NINE = "9"
        val END_TURN = Option.Id("pass")
        val THE_CHIEF = ActorId("rearguard:chief-1")
        const val END_YOUR_TURN = "End your turn"
    }
}
