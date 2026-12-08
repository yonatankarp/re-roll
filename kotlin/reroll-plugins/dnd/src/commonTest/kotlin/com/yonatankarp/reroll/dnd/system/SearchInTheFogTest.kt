package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Searching in fog: the party is offered a Search only for a foe that hid where it sees the foe's square, not one it
// never knew of; the monsters search for anyone that hid. The room, the fighter on 1,0.

private val PLAYER = ActorId.PLAYER

/** Whether the turn going on in this fight offers a Search. */
private fun offersSearch(fight: com.yonatankarp.reroll.dnd.state.DndState): Boolean =
    requireNotNull(THE_RULES.nextDecision(fight)).options.contains(TurnChoice.Search.option)

class SearchInTheFogTest {
    @Test
    fun `the fighter may search for a goblin that hid where it sees the goblin's square`() {
        // Given
        val fight = aFoggedFight(thePlayer(SRD_FIGHTER) to Square(1, 0), aGoblin(effects = hiding(GOBLIN)) to Square(3, 1))
        val expected = true

        // When
        val actual = offersSearch(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter may not search for a goblin that hid behind the wall`() {
        // Given
        val fight = aFoggedFight(thePlayer(SRD_FIGHTER) to Square(1, 0), aGoblin(effects = hiding(GOBLIN)) to Square(9, 1))
        val expected = false

        // When
        val actual = offersSearch(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no fog the fighter may search for a goblin that hid behind the wall`() {
        // Given
        val fight = aFoggedFight(thePlayer(SRD_FIGHTER) to Square(1, 0), aGoblin(effects = hiding(GOBLIN)) to Square(9, 1))
        val expected = true

        // When
        val actual = offersSearch(fight.unfogged())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin may search for the fighter that hid behind the wall`() {
        // Given
        val fight = aFoggedFight(aGoblin() to Square(9, 1), thePlayer(SRD_FIGHTER, hiding(PLAYER)) to Square(1, 0))
        val expected = true

        // When
        val actual = offersSearch(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin may search for the fighter that hid and fell where the party sees nothing`() {
        // Given
        val dying = thePlayer(SRD_FIGHTER, hiding(PLAYER), hp = 0)
        val fight = aFoggedFight(aGoblin() to Square(9, 1), dying to Square(1, 0))
        val expected = true

        // When
        val actual = offersSearch(fight)

        // Then
        assertEquals(expected, actual)
    }
}
