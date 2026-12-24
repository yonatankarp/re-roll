package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// Weapons hampered underwater: a melee attack with a weapon that does not pierce, by a creature with no Swim Speed, and
// any ranged attack with a weapon, each with Disadvantage. The fighter (longsword, shortbow) or the wizard (dagger) on
// 5,5, and a goblin beside it on 5,6 or 50 feet off on 5,15, within its shortbow's normal range.

private val PLAYER = ActorId.PLAYER

private fun theFighterBesideAGoblin() = anUnderwaterArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 6))

private fun aGoblinMadeUpBeside(statBlock: ContentId) =
    anUnderwaterArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblinMadeUp(statBlock) to Square(5, 6))

private fun aGoblinMadeUpFiftyFeetOff(statBlock: ContentId) =
    anUnderwaterArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblinMadeUp(statBlock) to Square(5, 15))

/** The goblin's printed attack at [place], the first being 0. */
private fun printedAt(place: Int) = KnownAction.Id.Printed(place)

class UnderwaterEdgesTest {
    @Test
    fun `underwater the fighter swings its longsword with disadvantage`() {
        // Given
        val fight = theFighterBesideAGoblin()
        val expected = Edge.Disadvantage

        // When
        val actual = fight.underwaterEdgeOf(PLAYER, LONGSWORD, GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `out of the water the fighter swings its longsword with no edge`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 6))
        val expected = Edge.None

        // When
        val actual = fight.underwaterEdgeOf(PLAYER, LONGSWORD, GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `underwater the wizard stabs with its piercing dagger with no edge`() {
        // Given
        val fight = anUnderwaterArena(thePlayer(SRD_WIZARD) to Square(5, 5), aGoblin() to Square(5, 6))
        val expected = Edge.None

        // When
        val actual = fight.underwaterEdgeOf(PLAYER, DAGGER, GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `underwater the fighter's unarmed strike has no edge`() {
        // Given
        val fight = theFighterBesideAGoblin()
        val expected = Edge.None

        // When
        val actual = fight.underwaterEdgeOf(PLAYER, KnownAction.Id.UnarmedStrike, GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `underwater a goblin with no swim speed slashes with its scimitar with disadvantage`() {
        // Given
        val fight = theFighterBesideAGoblin()
        val expected = Edge.Disadvantage

        // When
        val actual = fight.underwaterEdgeOf(GOBLIN, printedAt(0), PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `underwater a goblin with a swim speed slashes with its scimitar with no edge`() {
        // Given
        val fight = aGoblinMadeUpBeside(SWIMMING_GOBLIN)
        val expected = Edge.None

        // When
        val actual = fight.underwaterEdgeOf(GOBLIN, printedAt(0), PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `underwater a goblin with a swim speed shoots its shortbow within normal range with disadvantage`() {
        // Given
        val fight = aGoblinMadeUpFiftyFeetOff(SWIMMING_GOBLIN)
        val expected = Edge.Disadvantage

        // When
        val actual = fight.underwaterEdgeOf(GOBLIN, printedAt(1), PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `underwater a goblin casts its water bolt with no edge`() {
        // Given
        val fight = aGoblinMadeUpFiftyFeetOff(SPELL_SLINGING_GOBLIN)
        val expected = Edge.None

        // When
        val actual = fight.underwaterEdgeOf(GOBLIN, printedAt(0), PLAYER)

        // Then
        assertEquals(expected, actual)
    }
}
