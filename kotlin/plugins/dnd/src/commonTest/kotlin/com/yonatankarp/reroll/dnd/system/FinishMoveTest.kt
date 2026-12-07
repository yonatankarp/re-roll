package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A walk finishing once the Opportunity Attacks it provoked are made: the walker gets to 5,8, spending the feet, unless
// they left it down, it has no movement left to spend, or the fight is over. The fighter on 5,5 and a goblin warrior on
// 5,4.

private val PLAYER = ActorId.PLAYER
private val TO = Square(5, 8)
private val NOTHING = emptyList<Occurrence<DndEvent>>()

private fun DndState.finishing(actor: ActorId, feet: Int) =
    TACTIC_RULES.runFrame(DndFrame.FinishMove(actor, TO, feet), this, noDice()).events

class FinishMoveTest {
    @Test
    fun `a finishing walk keeps those it drags when the list it was given changes`() {
        // Given
        val given = mutableListOf(Walk.Dragged(GOBLIN, Square(5, 7)))
        val finishing = DndFrame.FinishMove(PLAYER, TO, 20, given)
        val expected = 1

        // When
        given += Walk.Dragged(GOBLIN_2, Square(4, 7))
        val actual = finishing.dragged.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter still up gets there, spending the feet`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = listOf(Occurrence.Own(DndEvent.Moved(PLAYER, TO, 10)))

        // When
        val actual = fight.finishing(PLAYER, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter dropped to 0 hit points stays where it fell`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER, hp = 0) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = NOTHING

        // When
        val actual = fight.finishing(PLAYER, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter dead of exhaustion, though it keeps its hit points, stays where it is`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER, exhaustion = 6) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = NOTHING

        // When
        val actual = fight.finishing(PLAYER, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter held in place by then stays where it is`() {
        // Given
        val grappled = thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Grappled, by = GOBLIN)))
        val fight = anArena(grappled to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = NOTHING

        // When
        val actual = fight.finishing(PLAYER, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a walk that costs nothing finishes even for a fighter held in place`() {
        // Given
        val grappled = thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Grappled, by = GOBLIN)))
        val fight = anArena(grappled to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = listOf(Occurrence.Own(DndEvent.Moved(PLAYER, TO, 0)))

        // When
        val actual = fight.finishing(PLAYER, 0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter that has moved its whole speed stays where it is`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 4))
            .standing(PLAYER, Square(5, 5), moved = 30)
        val expected = NOTHING

        // When
        val actual = fight.finishing(PLAYER, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a walk finishes nowhere once the fight is over, even one that costs nothing`() {
        // Given
        val over = DndState(listOf(thePlayer(SRD_FIGHTER)))
        val expected = NOTHING

        // When
        val actual = over.finishing(PLAYER, 0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a walker no longer in the run finishes no walk`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = NOTHING

        // When
        val actual = fight.finishing(GOBLIN_2, 10)

        // Then
        assertEquals(expected, actual)
    }
}
