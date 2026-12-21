package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// Running from a fight the story lets the party run from: the player alone is offered it, last before the end of its
// turn, counting the Opportunity Attacks of the foes that have it in reach. The fighter on 5,5 and a goblin warrior
// beside it on 5,4, the first creature's turn.

private val PLAYER = ActorId.PLAYER
private val PASS = TurnChoice.Pass.option
private val AT_THE_GOBLIN =
    listOf("weapon:srd52:item/longsword", "weapon:srd52:item/shortbow").map { attackOption(it, GOBLIN, "unhurt") } +
        SECOND_WIND_OPTION + attackOption("unarmed-strike", GOBLIN, "unhurt")

/** The option to run from this fight, if the turn offers it. */
private fun DndState.fleeing(): List<Option> = offeredTurn().filter { it.id == fleeOption().id }

private fun theFighterBeside(goblin: Actor) =
    anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), goblin to Square(5, 4)).thatThePartyMayFlee()

class FleeChoiceTest {
    @Test
    fun `the fighter beside a goblin may flee for one opportunity attack, before ending its turn`() {
        // Given
        val fight = theFighterBeside(aGoblin())
        val expected = AT_THE_GOBLIN + moveOption(30) + THE_PLAYERS_TACTICS + studyOption(GOBLIN) +
            grapplingAndShoving(GOBLIN) + fleeOption(1) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fleeing is not offered where the story does not let the party flee`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = emptyList<Option>()

        // When
        val actual = fight.fleeing()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin is never offered to flee`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5)).thatThePartyMayFlee()
        val expected = emptyList<Option>()

        // When
        val actual = fight.fleeing()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned fighter may only end its turn`() {
        // Given
        val stunned = thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Stunned, by = GOBLIN)))
        val fight = anArena(stunned to Square(5, 5), aGoblin() to Square(5, 4)).thatThePartyMayFlee()
        val expected = listOf(PASS)

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter far from the goblin flees for no opportunity attack`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 15), aGoblin() to Square(5, 4)).thatThePartyMayFlee()
        val expected = listOf(fleeOption(0))

        // When
        val actual = fight.fleeing()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter between two goblins flees for two opportunity attacks`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 4), aGoblin(GOBLIN_2) to Square(5, 6),
        ).thatThePartyMayFlee()
        val expected = listOf(fleeOption(2))

        // When
        val actual = fight.fleeing()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with its reaction spent counts for no opportunity attack`() {
        // Given
        val expected = listOf(fleeOption(0))

        // When
        val actual = theFighterBeside(aGoblin().copy(budget = REACTION_SPENT)).fleeing()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter that disengaged flees for no opportunity attack`() {
        // Given
        val disengaged = thePlayer(SRD_FIGHTER, effects = listOf(tookThe(Tactic.Disengage, by = PLAYER)))
        val fight = anArena(disengaged to Square(5, 5), aGoblin() to Square(5, 4)).thatThePartyMayFlee()
        val expected = listOf(fleeOption(0))

        // When
        val actual = fight.fleeing()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with only its shortbow counts for no opportunity attack`() {
        // Given
        val expected = listOf(fleeOption(0))

        // When
        val actual = theFighterBeside(anArcherGoblin()).fleeing()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin 10 feet off reaching 10 feet counts for one opportunity attack`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 6), aPikeGoblin() to Square(5, 4)).thatThePartyMayFlee()
        val expected = listOf(fleeOption(1))

        // When
        val actual = fight.fleeing()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin 10 feet off reaching 5 feet counts for no opportunity attack`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 6), aGoblin() to Square(5, 4)).thatThePartyMayFlee()
        val expected = listOf(fleeOption(0))

        // When
        val actual = fight.fleeing()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned goblin counts for no opportunity attack`() {
        // Given
        val expected = listOf(fleeOption(0))

        // When
        val actual = theFighterBeside(aGoblin(effects = listOf(given(Condition.Stunned, by = PLAYER)))).fleeing()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible fighter flees for no opportunity attack`() {
        // Given
        val invisible = thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Invisible, by = PLAYER)))
        val fight = anArena(invisible to Square(5, 5), aGoblin() to Square(5, 4)).thatThePartyMayFlee()
        val expected = listOf(fleeOption(0))

        // When
        val actual = fight.fleeing()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin at 0 hit points counts for no opportunity attack`() {
        // Given
        val expected = listOf(fleeOption(0))

        // When
        val actual = theFighterBeside(aGoblin(hp = 0)).fleeing()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of three goblins only the middle one, beside the fighter, counts for an opportunity attack`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(15, 15), aGoblin(GOBLIN_2) to Square(5, 4),
            aGoblin(GOBLIN_3) to Square(20, 20),
        ).thatThePartyMayFlee()
        val expected = listOf(fleeOption(1))

        // When
        val actual = fight.fleeing()

        // Then
        assertEquals(expected, actual)
    }
}
