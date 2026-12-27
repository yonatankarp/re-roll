package com.yonatankarp.reroll.ui.table

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.board.BOARD
import com.yonatankarp.reroll.ui.board.fitted
import com.yonatankarp.reroll.ui.board.middleOf
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.theSquareByThePines
import com.yonatankarp.reroll.ui.frame.WidthClass
import kotlin.test.Test
import kotlin.test.assertEquals

// The wizard Corin Vale's first turn in the fight on the road as recorded, with a fighter picked on the
// board: the actions narrowed to those aimed at it, numbered afresh, or why there are none, and the ways back to all.
@OptIn(ExperimentalTestApi::class)
class PlayAimedTest {
    private val theFight = theOldRoadOn(Page.of(aWalkInTheFight()))

    @Test
    fun `with oren picked the 1 key picks helping oren the first action aimed at him`() = inADesktopWindow {
        // Given
        val chosen = mutableListOf<Option.Id>()
        setContent { aPlay(theFight.copy(picked = OREN), onChoose = { chosen += it.option }) }
        val expected = listOf(Option.Id("tactic:help|companion-3"))

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.One) }
        waitForIdle()
        val actual = chosen.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the chief picked dashing is not offered as it is aimed at no one`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight.copy(picked = THE_CHIEF)) }
        val expected = listOf(1, 0)

        // When
        // Fire Bolt's row is drawn by its name; that it is aimed at the chief is read out with its full label.
        val fireBolt = onAllNodes(hasText(FIRE_BOLT_AT_THE_CHIEF) and hasContentDescription(GOBLIN_CHIEF, substring = true))
        val actual = listOf(fireBolt.fetchSemanticsNodes().size, onAllNodesWithText(DASH).fetchSemanticsNodes().size)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the goblin warrior picked the panel says it is out of reach`() = inADesktopWindow {
        // Given
        setContent { aPlay(theFight.copy(picked = THE_WARRIOR)) }
        val expected = 1

        // When
        val actual = onAllNodesWithText(OUT_OF_REACH).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chief picked with actions aimed at it shows no words for why not`() = inADesktopWindow {
        // Given
        val fight = requireNotNull(theFight.page?.combat)
        val chief = fight.fighters.first { it.id == THE_CHIEF }
        val saidWhyNot = Combat.Fighter(
            chief.id, chief.name, chief.side, chief.acting, chief.details, chief.square, chief.picture, chief.aimedAt, chief.reach, chief.cover, whyNot = NO_ATTACK_LEFT,
        )
        val combat = Combat(fight.title, fight.fighters.map { if (it.id == THE_CHIEF) saidWhyNot else it }, fight.board)
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight(combat = combat))).copy(picked = THE_CHIEF)) }
        val expected = 0

        // When
        val actual = onAllNodesWithText(NO_ATTACK_LEFT).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `all actions puts the pick away`() = inADesktopWindow {
        // Given
        val picks = mutableListOf<ActorId?>()
        setContent { aPlay(theFight.copy(picked = THE_CHIEF), onPickFighter = { picks += it }) }
        val expected = listOf<ActorId?>(null)

        // When
        onNodeWithText(ALL_ACTIONS).performClick()
        waitForIdle()
        val actual = picks.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `esc puts the pick away`() = inADesktopWindow {
        // Given
        val picks = mutableListOf<ActorId?>()
        setContent { aPlay(theFight.copy(picked = THE_CHIEF), onPickFighter = { picks += it }) }
        val expected = listOf<ActorId?>(null)

        // When
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.Escape) }
        waitForIdle()
        val actual = picks.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone confirm walks to the square tapped once`() = onAPhone {
        // Given
        val walked = mutableListOf<Combat.Board.Spot>()
        setContent { aPlay(theFight, WidthClass.Phone, onWalk = { walked += it }) }
        fitted()
        val expected = listOf(theSquareByThePines())
        onNodeWithTag(BOARD).performTouchInput { click(middleOf(requireNotNull(theFight.page?.combat?.board), expected.single().square)) }
        waitForIdle()

        // When
        onNodeWithText("$CONFIRM: ${expected.single().said}").performClick()
        waitForIdle()
        val actual = walked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the sheet pulled up by its handle offers to let it down again`() = onAPhone {
        // Given
        setContent { aPlay(theFight, WidthClass.Phone) }
        val expected = 1

        // When
        onNodeWithContentDescription(RAISE_ACTIONS).performClick()
        waitForIdle()
        val actual = onAllNodesWithContentDescription(LOWER_ACTIONS).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the sheet pulled up by its handle stands higher over the board`() = onAPhone {
        // Given
        setContent { aPlay(theFight, WidthClass.Phone) }
        val lowered = onNodeWithContentDescription(RAISE_ACTIONS).fetchSemanticsNode().boundsInRoot.top
        val expected = true

        // When
        onNodeWithContentDescription(RAISE_ACTIONS).performClick()
        waitForIdle()
        val actual = onNodeWithContentDescription(LOWER_ACTIONS).fetchSemanticsNode().boundsInRoot.top < lowered

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone picking a fighter pulls the sheet of actions up`() = onAPhone {
        // Given
        var screen by mutableStateOf(theFight)
        setContent { aPlay(screen, WidthClass.Phone) }
        val expected = 1

        // When
        screen = theFight.copy(picked = THE_CHIEF)
        waitForIdle()
        val actual = onAllNodesWithContentDescription(LOWER_ACTIONS).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the sheet let down by hand while a fighter is picked stays down`() = onAPhone {
        // Given
        setContent { aPlay(theFight.copy(picked = THE_CHIEF), WidthClass.Phone) }
        val expected = 1

        // When
        onNodeWithContentDescription(LOWER_ACTIONS).performClick()
        waitForIdle()
        val actual = onAllNodesWithContentDescription(RAISE_ACTIONS).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone putting the pick away leaves the sheet pulled up`() = onAPhone {
        // Given
        var screen by mutableStateOf(theFight.copy(picked = THE_CHIEF))
        setContent { aPlay(screen, WidthClass.Phone) }
        val expected = 1

        // When
        screen = theFight
        waitForIdle()
        val actual = onAllNodesWithContentDescription(LOWER_ACTIONS).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone picking another fighter pulls up the sheet let down by hand`() = onAPhone {
        // Given
        var screen by mutableStateOf(theFight.copy(picked = THE_CHIEF))
        setContent { aPlay(screen, WidthClass.Phone) }
        onNodeWithContentDescription(LOWER_ACTIONS).performClick()
        waitForIdle()
        val expected = 1

        // When
        screen = theFight.copy(picked = OREN)
        waitForIdle()
        val actual = onAllNodesWithContentDescription(LOWER_ACTIONS).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone enter picking the chief under the cursor pulls the sheet up and leaves the keyboard on the board`() = onAPhone {
        // Given
        var screen by mutableStateOf(theFight)
        setContent { aPlay(screen, WidthClass.Phone, onPickFighter = { screen = screen.copy(picked = it) }) }
        val expected = listOf(1, 1)

        // When
        onNodeWithTag(BOARD).requestFocus()
        waitForIdle()
        onNodeWithTag(BOARD).performKeyInput {
            repeat(5) { pressKey(Key.DirectionRight) }
            repeat(3) { pressKey(Key.DirectionDown) }
            pressKey(Key.Enter)
        }
        waitForIdle()
        val actual = listOf(
            onAllNodesWithContentDescription(LOWER_ACTIONS).fetchSemanticsNodes().size,
            onAllNodes(isFocused() and hasTestTag(BOARD)).fetchSemanticsNodes().size,
        )

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val OREN = ActorId("companion-3")
        val THE_CHIEF = ActorId("rearguard:chief-1")
        val THE_WARRIOR = ActorId("rearguard:goblin-warrior-1")

        /** Fire Bolt's row, aimed at the chief, by the name it is drawn with. */
        const val FIRE_BOLT_AT_THE_CHIEF = "Fire Bolt"
        const val GOBLIN_CHIEF = "Goblin Chief"
        const val DASH = "Dash (30 ft more this turn)"
        const val NO_ATTACK_LEFT = "You have no attack left this turn."
        const val OUT_OF_REACH = "Goblin Warrior is out of reach. Move closer first."
    }
}
