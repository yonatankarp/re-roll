package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.SystemResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// A decision the rules ask, asked again of the same state, is the same decision, what it resumes with included, so a
// replay of the same run compares equal: choosing a character, a turn, where to move, and whether to reroll a miss.

private val PLAYER = ActorId.PLAYER

private fun DndSystem.asked(state: DndState) = requireNotNull(nextDecision(state))

/** Where the fighter on 4,7 of the field is asked to move, once it chooses to. */
private fun DndState.whereTo(): Decision<DndFrame, DndResume> =
    THE_RULES.runFrame(DndFrame.TakeAction(PLAYER, TurnChoice.Move(30)), this, noDice()).asked()

/** Whether the inspired fighter rerolls its longsword's miss at the goblin beside it, on a d20 showing 2. */
private fun aMissToReroll(): Decision<DndFrame, DndResume> {
    val fighter = thePlayer(SRD_FIGHTER).copy(heroicInspiration = true)
    val fight = anArena(fighter to Square(5, 5), aGoblin() to Square(5, 4))
    return TACTIC_RULES.runFrame(DndFrame.AttackRoll(PLAYER, LONGSWORD, GOBLIN), fight, ScriptedDice(listOf(2))).asked()
}

private fun SystemResult<DndEvent, DndFrame, DndResume>.asked() =
    when (val next = next.single()) {
        is Next.Ask -> next.decision
        is Next.Run -> error("Ran ${next.frame}")
    }

class DecisionSamenessTest {
    @Test
    fun `the choice of character asked twice is the same decision`() {
        // Given
        val expected = THE_RULES.asked(aNewRun())
        val expectedHash = expected.hashCode()

        // When
        val actual = THE_RULES.asked(aNewRun())
        val actualHash = actual.hashCode()

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedHash, actualHash)
    }

    @Test
    fun `the choice among pregens offered in another order is not the same`() {
        // Given
        val expected = ChooseCharacter(listOf(SRD_FIGHTER, SRD_WIZARD))

        // When
        val actual = ChooseCharacter(listOf(SRD_WIZARD, SRD_FIGHTER))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a turn asked twice of the same fight is the same decision`() {
        // Given
        val expected = THE_RULES.asked(aRoadsideFight())
        val expectedHash = expected.hashCode()

        // When
        val actual = THE_RULES.asked(aRoadsideFight())
        val actualHash = actual.hashCode()

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedHash, actualHash)
    }

    @Test
    fun `a turn offering other choices is not the same`() {
        // Given
        val expected = TurnOf(PLAYER, listOf(TurnChoice.Move(30), TurnChoice.Pass))

        // When
        val actual = TurnOf(PLAYER, listOf(TurnChoice.Move(15), TurnChoice.Pass))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `the same choices on another creature's turn are not the same turn`() {
        // Given
        val expected = TurnOf(PLAYER, listOf(TurnChoice.Pass))

        // When
        val actual = TurnOf(GOBLIN, listOf(TurnChoice.Pass))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `where to move asked twice of the same fight is the same decision`() {
        // Given
        val expected = aField().whereTo()
        val expectedHash = expected.hashCode()

        // When
        val actual = aField().whereTo()
        val actualHash = actual.hashCode()

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedHash, actualHash)
    }

    @Test
    fun `where to move from another square is not the same`() {
        // Given
        val expected = aField().whereTo()

        // When
        val actual = aField().standing(PLAYER, Square(4, 6)).whereTo()

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `moving the same creature to other squares is not the same move`() {
        // Given
        val field = aField()
        val stepped = field.standing(PLAYER, Square(4, 6))
        val expected = MoveTo(PLAYER, field.actors.getValue(PLAYER).squaresToMove(field, SRD_RULEBOOK))

        // When
        val actual = MoveTo(PLAYER, stepped.actors.getValue(PLAYER).squaresToMove(stepped, SRD_RULEBOOK))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `whether to reroll the same miss asked twice is the same decision`() {
        // Given
        val expected = aMissToReroll()
        val expectedHash = expected.hashCode()

        // When
        val actual = aMissToReroll()
        val actualHash = actual.hashCode()

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedHash, actualHash)
    }

    @Test
    fun `the fighter chosen from a rulebook built again is the same choice`() {
        // Given
        val builtAgain = pregen("fighter", "Human Fighter", fighterPregen(1).built(), "longsword", "shortbow", "chain-mail", "shield")
        val expected = DndFrame.CharacterChosen(SRD_FIGHTER)

        // When
        val actual = ChooseCharacter(listOf(SRD_CLERIC, builtAgain)).answered(Option.Id("srd52:pregen/fighter"))

        // Then
        assertEquals(expected, actual)
    }
}
