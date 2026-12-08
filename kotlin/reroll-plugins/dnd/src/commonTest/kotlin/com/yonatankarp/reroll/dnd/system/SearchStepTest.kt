package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Where a party member steps to look for a foe it doesn't see: along the shortest walk to the nearest square the
// party doesn't see now, as far as it can go this turn. The room, the fighter on 1,0.

private val PLAYER = ActorId.PLAYER

private fun com.yonatankarp.reroll.dnd.state.DndState.stepOf(actor: ActorId) =
    searchStep(actors.getValue(actor), SRD_RULEBOOK)

class SearchStepTest {
    @Test
    fun `the fighter steps through the door toward the nearest square unseen`() {
        // Given
        val fight = aFoggedFight(thePlayer(SRD_FIGHTER) to Square(1, 0), aGoblin() to Square(9, 1))
        val expected = Square(7, 2)

        // When
        val actual = fight.stepOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with 10 feet left the fighter goes only as far as the walk allows`() {
        // Given
        val fight = aFoggedFight(thePlayer(SRD_FIGHTER) to Square(1, 0), aGoblin() to Square(9, 1)).havingMoved(20)
        val expected = Square(3, 0)

        // When
        val actual = fight.stepOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `from the doorway the nearest square unseen is past it`() {
        // Given
        val fight = aFoggedFight(thePlayer(SRD_FIGHTER) to Square(4, 3), aGoblin() to Square(11, 0))
        val expected = Square(7, 1)

        // When
        val actual = fight.stepOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the only goblin down there is no one to look for`() {
        // Given
        val fight = aFoggedFight(thePlayer(SRD_FIGHTER) to Square(1, 0), aGoblin(hp = 0) to Square(9, 1))
        val expected: Square? = null

        // When
        val actual = fight.stepOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `when the party sees every square there is nowhere left to look`() {
        // Given
        val fight = aFoggedFight(
            thePlayer(SRD_FIGHTER) to Square(1, 1), aGoblin(effects = hiding(GOBLIN)) to Square(5, 1),
            rows = listOf("......", "......", "......"),
        )
        val expected: Square? = null

        // When
        val actual = fight.stepOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }
}
