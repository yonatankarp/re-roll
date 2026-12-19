package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The judge of a fight and the flight rule weigh only the foes the party sees; the monsters weigh everyone. The room,
// or the dark room, the fighter (longsword +5, 1d8+3) facing goblin warriors.

private val PLAYER = ActorId.PLAYER
private const val SLASHED = 1.7325000000000002
private const val UNHAMPERED = 4.331250000000001

private fun theFighterAloneInTheCorner(): DndState =
    aFoggedFight(thePlayer(SRD_FIGHTER) to Square(1, 0), aGoblin() to Square(9, 1))

/** The fighter on 1,4 in the light of the dark room, a goblin beside it in the darkness, another seen on 4,1. */
private fun aGoblinInTheDarkBesideTheFighter(): DndState = aFoggedFight(
    thePlayer(SRD_FIGHTER) to Square(1, 4), aGoblin() to Square(1, 5), aGoblin(GOBLIN_2) to Square(4, 1),
    rows = THE_DARK_ROOM,
)

/** The fighter at 4 Hit Points on 1,0, which may flee, one goblin seen on 4,0 and four beyond the wall. */
private fun aCrowdTheFighterMightFlee(): DndState = aFoggedFight(
    thePlayer(SRD_FIGHTER, hp = 4) to Square(1, 0), aGoblin() to Square(4, 0),
    *listOf(Square(8, 1), Square(9, 1), Square(10, 1), Square(9, 2))
        .mapIndexed { place, at -> aGoblin(ActorId("goblin-${place + 2}")) to at }.toTypedArray(),
).thatThePartyMayFlee()

class FogJudgeTest {
    @Test
    fun `the fighter seeing no goblin is likely to deal nothing`() {
        // Given
        val expected = 0.0

        // When
        val actual = theFighterAloneInTheCorner().threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no fog the fighter is likely to deal its longsword's damage`() {
        // Given
        val expected = UNHAMPERED

        // When
        val actual = theFighterAloneInTheCorner().unfogged().threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin unseen is still likely to slash the fighter, knowing where it is`() {
        // Given
        val expected = SLASHED

        // When
        val actual = theFighterAloneInTheCorner().threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the pressure on the party is weighed only on the goblin it sees`() {
        // Given
        val expected = 0.33333333333333337

        // When
        val actual = aGoblinInTheDarkBesideTheFighter().pressure(SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no fog the pressure on the party is weighed on both goblins`() {
        // Given
        val expected = 1.3333333333333335

        // When
        val actual = aGoblinInTheDarkBesideTheFighter().unfogged().pressure(SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter outlasted only by goblins it doesn't see does not flee`() {
        // Given
        val expected = MOVE_ANSWER

        // When
        val actual = aCrowdTheFighterMightFlee().policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no fog the fighter outlasted by the goblins flees`() {
        // Given
        val expected = fleeOption().id

        // When
        val actual = aCrowdTheFighterMightFlee().unfogged().policyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
