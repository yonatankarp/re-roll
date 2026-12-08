package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.system.aFight
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.goblin
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Two creatures trading places in the Initiative order: the turn stays at its place in the order, so whoever now
// stands there takes it.

private val PLAYER = ActorId.PLAYER
private val FIRST = ActorId("companion-1")
private val SECOND = ActorId("companion-2")
private val THIRD = ActorId("companion-3")
private val GOBLIN_1 = ActorId("roadside:goblin-warrior-1")
private val GOBLIN_2 = ActorId("roadside:goblin-warrior-2")

/** The road's fight as Initiative ordered it, the second companion's turn first. */
private fun theRoadOrdered() = aFight(
    fighter(SECOND), goblin(GOBLIN_1), fighter(THIRD), fighter(FIRST), fighter(PLAYER), goblin(GOBLIN_2),
)

class InitiativeSwappedTest {
    @Test
    fun `swapping with the ally whose turn it is puts the hero first`() {
        // Given
        val fight = theRoadOrdered()
        val expected = listOf(PLAYER, GOBLIN_1, THIRD, FIRST, SECOND, GOBLIN_2) to PLAYER

        // When
        val actual = fight.apply(DndEvent.InitiativeSwapped(PLAYER, SECOND)).combat?.let { it.order to it.current }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `swapping with an ally whose turn is not now leaves the turn where it is`() {
        // Given
        val fight = theRoadOrdered()
        val expected = listOf(SECOND, GOBLIN_1, THIRD, PLAYER, FIRST, GOBLIN_2) to SECOND

        // When
        val actual = fight.apply(DndEvent.InitiativeSwapped(PLAYER, FIRST)).combat?.let { it.order to it.current }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a swap outside a fight changes nothing`() {
        // Given
        val party = DndState(listOf(fighter(PLAYER), fighter(FIRST)))
        val expected = party

        // When
        val actual = party.apply(DndEvent.InitiativeSwapped(PLAYER, FIRST))

        // Then
        assertEquals(expected, actual)
    }
}
