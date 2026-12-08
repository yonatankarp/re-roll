package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Who may Search: anyone with its action and a foe in the fight that hid, standing or not. It comes after making a
// dying ally Stable and before escaping a grapple. The fighter on 5,5, the goblins out of its reach from 20,20 on, the
// first creature's turn.

private val PLAYER = ActorId.PLAYER
private val SEARCH = TurnChoice.Search.option
private val PASS = TurnChoice.Pass.option
private val FAR = Square(20, 20)

private fun aHiddenGoblin(id: ActorId = GOBLIN, hp: Int = 10) = aGoblin(id, hp = hp, effects = hiding(id))

private fun theFighterFacing(vararg foes: Pair<Actor, Square>) = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), *foes)

/** The fighter facing three goblins, on 20,20, 21,21 and 22,22 in turn. */
private fun theFighterFacingThree(first: Actor, second: Actor, third: Actor) =
    theFighterFacing(first to FAR, second to Square(21, 21), third to Square(22, 22))

private fun shortbowAt(foe: ActorId) = attackOption("weapon:srd52:item/shortbow", foe, "unhurt")

class SearchChoiceTest {
    @Test
    fun `the fighter may search for a goblin that hid, after dodging and before disengaging`() {
        // Given
        val fight = theFighterFacing(aHiddenGoblin() to FAR)
        val expected = listOf(shortbowAt(GOBLIN), SECOND_WIND_OPTION, moveOption(30), dashOption(), DODGE_OPTION) +
            SEARCH + DISENGAGE_OPTION + studyOption(GOBLIN) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter with no foe hidden may not search`() {
        // Given
        val fight = theFighterFacing(aGoblin() to FAR)
        val expected = false

        // When
        val actual = SEARCH in fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally that hid gives the fighter nothing to search for`() {
        // Given
        val fight = theFighterFacing(anAlly().copy(effects = hiding(ALLY)) to Square(6, 6), aGoblin() to FAR)
        val expected = false

        // When
        val actual = SEARCH in fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter with its action spent may not search`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER).copy(budget = ACTION_SPENT) to Square(5, 5), aHiddenGoblin() to FAR)
        val expected = false

        // When
        val actual = SEARCH in fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter may search after making a dying ally stable`() {
        // Given
        val fight = theFighterFacing(aDyingCompanion(ALLY) to Square(5, 6), aHiddenGoblin() to FAR)
        val expected = listOf(shortbowAt(GOBLIN), SECOND_WIND_OPTION, moveOption(30), dashOption(), DODGE_OPTION) +
            stabiliseOption(ALLY) + SEARCH + DISENGAGE_OPTION + studyOption(GOBLIN) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the grappled fighter may search before escaping the grapple`() {
        // Given
        val grappled = thePlayer(SRD_FIGHTER, effects = listOf(grappledBy(GOBLIN_2)))
        val fight = anArena(grappled to Square(5, 5), aGoblin(GOBLIN_2) to Square(5, 4), aHiddenGoblin() to FAR)
        val escape = escapeOption(GOBLIN_2, 9, source = "tactic:grapple")
        val compared = setOf(DODGE_OPTION, SEARCH, escape)
        val expected = listOf(DODGE_OPTION, SEARCH, escape)

        // When
        val actual = fight.offeredTurn().filter { it in compared }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter may search when the first of three goblins hid`() {
        // Given
        val fight = theFighterFacingThree(aHiddenGoblin(GOBLIN), aGoblin(GOBLIN_2), aGoblin(GOBLIN_3))
        val expected = listOf(GOBLIN, GOBLIN_2, GOBLIN_3).map(::shortbowAt) +
            listOf(SECOND_WIND_OPTION, moveOption(30), dashOption(), DODGE_OPTION) + SEARCH + DISENGAGE_OPTION + studyOption(GOBLIN) + studyOption(GOBLIN_2) + studyOption(GOBLIN_3) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter may search when the middle one of three goblins hid`() {
        // Given
        val fight = theFighterFacingThree(aGoblin(GOBLIN), aHiddenGoblin(GOBLIN_2), aGoblin(GOBLIN_3))
        val expected = true

        // When
        val actual = SEARCH in fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter may search when the last of three goblins hid`() {
        // Given
        val fight = theFighterFacingThree(aGoblin(GOBLIN), aGoblin(GOBLIN_2), aHiddenGoblin(GOBLIN_3))
        val expected = true

        // When
        val actual = SEARCH in fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin that hid and went down still gives the fighter something to search for`() {
        // Given
        val fight = theFighterFacing(aHiddenGoblin(hp = 0) to FAR, aGoblin(GOBLIN_2) to Square(22, 22))
        val expected = listOf(shortbowAt(GOBLIN_2), SECOND_WIND_OPTION, moveOption(30), dashOption(), DODGE_OPTION) +
            SEARCH + DISENGAGE_OPTION + studyOption(GOBLIN_2) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin may search for the rogue that hid`() {
        // Given
        val fight = anArena(aGoblin() to FAR, thePlayer(SRD_ROGUE, effects = hiding(PLAYER, 19)) to Square(5, 5))
        val expected = listOf(attackOption("monster:1", PLAYER, "10 HP"), moveOption(30)) + A_GOBLINS_TACTICS +
            SEARCH + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion may search for a goblin that hid`() {
        // Given
        val fight = anArena(
            aCompanion() to Square(6, 6), thePlayer(SRD_FIGHTER) to Square(5, 5), aHiddenGoblin() to FAR,
        )
        val expected = true

        // When
        val actual = SEARCH in fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the stunned fighter may not search`() {
        // Given
        val stunned = thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Stunned, by = GOBLIN)))
        val fight = anArena(stunned to Square(5, 5), aHiddenGoblin() to FAR)
        val expected = listOf(PASS)

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }
}
