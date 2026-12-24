package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// An Opportunity Attack is made only on a mover the foe sees: not one on a square too dark for it, nor one Invisible to
// it, nor while it is Blinded, but Blindsight and Truesight see past those as far as they reach. Bright Light, but
// Darkness on every row from 15 down.

private val PLAYER = ActorId.PLAYER

/**
 * What a walk to [to] of [feet] through [path] gives once [attacks], each a foe and its action, are provoked from
 * [mover] on [from].
 */
private fun provoking(
    mover: ActorId,
    to: Square,
    feet: Int,
    vararg attacks: Pair<ActorId, KnownAction.Id>,
    from: Square = Square(5, 5),
    path: List<Square>,
) =
    emptyList<Occurrence<DndEvent>>() to
        attacks.map { (foe, action) -> Next.Run(DndFrame.AttackRoll(foe, action, mover, opportunity = true, provokedFrom = from)) } +
        Next.Run(DndFrame.FinishMove(mover, to, feet, path = path)) + Next.Run(DndFrame.CheckCombatEnd)

class MoverUnseenTest {
    @Test
    fun `the fighter stepping away in the darkness from a goblin warrior provokes nothing`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 16), aGoblin() to Square(5, 15))
        val expected = provoking(PLAYER, Square(5, 18), 10, path = through("5,16 4,17 5,18"))

        // When
        val actual = fight.walkingTo(PLAYER, Square(5, 18))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter stepping away in the light from a goblin in the darkness provokes it`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 14), aGoblin() to Square(5, 15))
        val expected = provoking(PLAYER, Square(5, 12), 10, GOBLIN to SCIMITAR, from = Square(5, 14), path = through("5,14 4,13 5,12"))

        // When
        val actual = fight.walkingTo(PLAYER, Square(5, 12))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter stepping away in the darkness from a darkvision goblin provokes it`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 16), aDarkvisionGoblin() to Square(5, 15))
        val expected = provoking(PLAYER, Square(5, 18), 10, GOBLIN to SCIMITAR, from = Square(5, 16), path = through("5,16 4,17 5,18"))

        // When
        val actual = fight.walkingTo(PLAYER, Square(5, 18))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin stepping away in the darkness from the fighter provokes nothing`() {
        // Given
        val fight = aDarkenedArena(aGoblin() to Square(5, 16), theFighterWho() to Square(5, 15))
        val expected = provoking(GOBLIN, Square(5, 18), 10, path = through("5,16 4,17 5,18"))

        // When
        val actual = fight.walkingTo(GOBLIN, Square(5, 18))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the invisible fighter stepping away from a blindsight goblin provokes it`() {
        // Given
        val fight = aDarkenedArena(theFighterWho(Condition.Invisible) to Square(5, 5), aBlindsightGoblin() to Square(5, 4))
        val expected = provoking(PLAYER, Square(5, 7), 10, GOBLIN to SCIMITAR, path = through("5,5 4,6 5,7"))

        // When
        val actual = fight.walkingTo(PLAYER, Square(5, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter stepping away from a blinded goblin with blindsight provokes it`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 5), aBlindsightGoblin(GOBLIN, Condition.Blinded) to Square(5, 4))
        val expected = provoking(PLAYER, Square(5, 7), 10, GOBLIN to SCIMITAR, path = through("5,5 4,6 5,7"))

        // When
        val actual = fight.walkingTo(PLAYER, Square(5, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the invisible fighter stepping away from two goblins provokes only the second, which has blindsight`() {
        // Given
        val fight = aDarkenedArena(theFighterWho(Condition.Invisible) to Square(5, 5), aGoblin() to Square(6, 5), aBlindsightGoblin(GOBLIN_2) to Square(5, 4))
        val expected = provoking(PLAYER, Square(3, 7), 10, GOBLIN_2 to SCIMITAR, path = through("5,5 4,6 3,7"))

        // When
        val actual = fight.walkingTo(PLAYER, Square(3, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the invisible fighter stepping away from two goblins provokes only the first, which has blindsight`() {
        // Given
        val fight = aDarkenedArena(theFighterWho(Condition.Invisible) to Square(5, 5), aBlindsightGoblin() to Square(5, 4), aGoblin(GOBLIN_2) to Square(6, 5))
        val expected = provoking(PLAYER, Square(3, 7), 10, GOBLIN to SCIMITAR, path = through("5,5 4,6 3,7"))

        // When
        val actual = fight.walkingTo(PLAYER, Square(3, 7))

        // Then
        assertEquals(expected, actual)
    }
}
