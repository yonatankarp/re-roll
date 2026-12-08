package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Cure Wounds (a touch, with the action) and Healing Word (60 feet, with the Bonus Action) on offer: at each of the
// cleric's side in reach, itself and the dying included but not the dead, while the part of the turn each spends and a
// slot are left, and no slot has been spent this turn. The cleric on 5,5 (10 Hit Points at level 1), its ally on 6,5
// (12 Hit Points), a goblin warrior on 5,4.

private val PLAYER = ActorId.PLAYER

private fun theClericBesideItsAlly(cleric: Actor = aCleric(1), ally: Actor = anAlly(), at: Square = Square(6, 5)) =
    anArena(cleric to Square(5, 5), ally to at, aGoblin() to Square(5, 4))

private fun DndState.healingOffered() = castingOffered(CURE_WOUNDS_KEY) + castingOffered(HEALING_WORD_KEY)

private fun both(key: String, cleric: String, ally: String, slot: Int? = null) =
    listOf(castAt(key, PLAYER, cleric, slot), castAt(key, ALLY, ally, slot))

class HealingSpellOfferTest {
    @Test
    fun `the cleric may heal itself or its ally with cure wounds or healing word`() {
        // Given
        val fight = theClericBesideItsAlly()
        val expected = both(CURE_WOUNDS_KEY, "10 HP", "12 HP") + both(HEALING_WORD_KEY, "10 HP", "12 HP")

        // When
        val actual = fight.healingOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 3 cleric may also heal with a level 2 slot`() {
        // Given
        val fight = theClericBesideItsAlly(aCleric(3))
        val expected = both(CURE_WOUNDS_KEY, "10 HP", "12 HP") + both(CURE_WOUNDS_KEY, "10 HP", "12 HP", slot = 2) +
            both(HEALING_WORD_KEY, "10 HP", "12 HP") + both(HEALING_WORD_KEY, "10 HP", "12 HP", slot = 2)

        // When
        val actual = fight.healingOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its action spent only healing word is on offer`() {
        // Given
        val fight = theClericBesideItsAlly(aCleric(1).copy(budget = ACTION_SPENT))
        val expected = both(HEALING_WORD_KEY, "10 HP", "12 HP")

        // When
        val actual = fight.healingOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its bonus action spent only cure wounds is on offer`() {
        // Given
        val fight = theClericBesideItsAlly(aCleric(1).copy(budget = BONUS_ACTION_SPENT))
        val expected = both(CURE_WOUNDS_KEY, "10 HP", "12 HP")

        // When
        val actual = fight.healingOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with a slot already spent this turn no healing is on offer`() {
        // Given
        val fight = theClericBesideItsAlly().apply(DndEvent.OncePerTurnUsed(PLAYER, Actor.TurnMark.of("slotSpent")))
        val expected = emptyList<Any>()

        // When
        val actual = fight.healingOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its slots spent no healing is on offer`() {
        // Given
        val fight = theClericBesideItsAlly(aCleric(1, slotsSpent(1 to 2)))
        val expected = emptyList<Any>()

        // When
        val actual = fight.healingOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying ally may be healed`() {
        // Given
        val fight = theClericBesideItsAlly(ally = anAlly(hp = 0))
        val expected = both(CURE_WOUNDS_KEY, "10 HP", "0 HP") + both(HEALING_WORD_KEY, "10 HP", "0 HP")

        // When
        val actual = fight.healingOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead ally is healed no more`() {
        // Given
        val fight = theClericBesideItsAlly(ally = anAlly(hp = 0, failures = 3))
        val expected = listOf(castAt(CURE_WOUNDS_KEY, PLAYER, "10 HP"), castAt(HEALING_WORD_KEY, PLAYER, "10 HP"))

        // When
        val actual = fight.healingOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally 75 feet off is out of reach of both`() {
        // Given
        val fight = theClericBesideItsAlly(at = Square(5, 20))
        val expected = listOf(castAt(CURE_WOUNDS_KEY, PLAYER, "10 HP"), castAt(HEALING_WORD_KEY, PLAYER, "10 HP"))

        // When
        val actual = fight.healingOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally 15 feet off is in reach of healing word but not of cure wounds`() {
        // Given
        val fight = theClericBesideItsAlly(at = Square(5, 8))
        val expected = listOf(castAt(CURE_WOUNDS_KEY, PLAYER, "10 HP")) + both(HEALING_WORD_KEY, "10 HP", "12 HP")

        // When
        val actual = fight.healingOffered()

        // Then
        assertEquals(expected, actual)
    }
}
