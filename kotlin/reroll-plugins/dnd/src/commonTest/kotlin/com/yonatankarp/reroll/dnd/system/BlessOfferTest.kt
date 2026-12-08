package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// Bless on offer: up to three creatures of the caster's side within 30 feet, one more for each higher slot level, chosen
// one by one. The caster is always one of them. The cleric on 5,5, a goblin warrior beside it on 5,4.

private val THE_GOBLIN = aGoblin() to Square(5, 4)

class BlessOfferTest {
    @Test
    fun `the cleric beside its ally may choose up to three to bless`() {
        // Given
        val fight = anArena(aCleric(1) to Square(5, 5), anAlly() to Square(6, 5), THE_GOBLIN)
        val expected = listOf(blessOffer())

        // When
        val actual = fight.castingOffered(BLESS_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric alone may still bless itself`() {
        // Given
        val fight = anArena(aCleric(1) to Square(5, 5), THE_GOBLIN)
        val expected = listOf(blessOffer())

        // When
        val actual = fight.castingOffered(BLESS_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at level 3 it is offered again with a level 2 slot, for up to four`() {
        // Given
        val fight = anArena(aCleric(3) to Square(5, 5), anAlly() to Square(6, 5), THE_GOBLIN)
        val expected = listOf(blessOffer(), blessOffer(4, slot = 2))

        // When
        val actual = fight.castingOffered(BLESS_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the action spent it is not offered`() {
        // Given
        val cleric = aCleric(1).copy(budget = Actor.Budget.Whole.without(Actor.Budget.Part.Action))
        val fight = anArena(cleric to Square(5, 5), anAlly() to Square(6, 5), THE_GOBLIN)
        val expected = emptyList<Option>()

        // When
        val actual = fight.castingOffered(BLESS_KEY)

        // Then
        assertEquals(expected, actual)
    }
}
