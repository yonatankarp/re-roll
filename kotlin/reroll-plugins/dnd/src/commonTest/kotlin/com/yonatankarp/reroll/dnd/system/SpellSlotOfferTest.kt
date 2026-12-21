package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.FLAT_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.ODD_BOLT
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import kotlin.test.Test
import kotlin.test.assertEquals

// A levelled spell is offered while a slot of its level or higher is left: at every foe with the slot it would spend,
// then at every foe again with each higher slot left, when a higher slot adds to it. The caster on 5,5, a goblin
// warrior beside it on 5,4.

private val THE_GOBLIN = aGoblin() to Square(5, 4)

private fun facingTheGoblin(caster: Actor): DndState = anArena(caster to Square(5, 5), THE_GOBLIN)

private fun guidingBoltAtTheGoblin(vararg slots: Int?) = slots.map { castingOption(GUIDING_BOLT_KEY, GOBLIN, it) }

private fun acidArrowAtTheGoblin(vararg slots: Int?) = slots.map { castingOption(ACID_ARROW_KEY, GOBLIN, it) }

class SpellSlotOfferTest {
    @Test
    fun `the cleric at level 1 may cast guiding bolt with the slot it has, and no higher one`() {
        // Given
        val fight = facingTheGoblin(aCleric(1))
        val expected = guidingBoltAtTheGoblin(null)

        // When
        val actual = fight.castingOffered(GUIDING_BOLT_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at level 3 guiding bolt is offered at every foe, then at every foe again with a level 2 slot`() {
        // Given
        val fight = anArena(aCleric(3) to Square(5, 5), THE_GOBLIN, aGoblin(GOBLIN_2, hp = 4) to Square(6, 4))
        val expected = listOf(
            castingOption(GUIDING_BOLT_KEY, GOBLIN),
            castingOption(GUIDING_BOLT_KEY, GOBLIN_2, looks = "bloodied"),
            castingOption(GUIDING_BOLT_KEY, GOBLIN, 2),
            castingOption(GUIDING_BOLT_KEY, GOBLIN_2, 2, looks = "bloodied"),
        )

        // When
        val actual = fight.castingOffered(GUIDING_BOLT_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its level 1 slots spent the cleric is offered guiding bolt once, with the level 2 slot it would spend`() {
        // Given
        val fight = facingTheGoblin(aCleric(3, slotsSpent(1 to 4)))
        val expected = guidingBoltAtTheGoblin(null)

        // When
        val actual = fight.castingOffered(GUIDING_BOLT_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with one level 1 slot left a level 2 slot is still offered`() {
        // Given
        val fight = facingTheGoblin(aCleric(3, slotsSpent(1 to 3)))
        val expected = guidingBoltAtTheGoblin(null, 2)

        // When
        val actual = fight.castingOffered(GUIDING_BOLT_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its level 2 slots spent only the level 1 slot is offered`() {
        // Given
        val fight = facingTheGoblin(aCleric(3, slotsSpent(2 to 2)))
        val expected = guidingBoltAtTheGoblin(null)

        // When
        val actual = fight.castingOffered(GUIDING_BOLT_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with every slot spent the cleric at level 3 is not offered guiding bolt`() {
        // Given
        val fight = facingTheGoblin(aCleric(3, slotsSpent(1 to 4, 2 to 2)))
        val expected = guidingBoltAtTheGoblin()

        // When
        val actual = fight.castingOffered(GUIDING_BOLT_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric at level 1 with both its slots spent is not offered guiding bolt`() {
        // Given
        val fight = facingTheGoblin(aCleric(1, slotsSpent(1 to 2)))
        val expected = guidingBoltAtTheGoblin()

        // When
        val actual = fight.castingOffered(GUIDING_BOLT_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at level 5 each higher slot is offered in turn`() {
        // Given
        val fight = facingTheGoblin(aCleric(5))
        val expected = guidingBoltAtTheGoblin(null, 2, 3)

        // When
        val actual = fight.castingOffered(GUIDING_BOLT_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a higher level with every slot spent is passed over for the one above it`() {
        // Given
        val fight = facingTheGoblin(aCleric(5, slotsSpent(2 to 3)))
        val expected = guidingBoltAtTheGoblin(null, 3)

        // When
        val actual = fight.castingOffered(GUIDING_BOLT_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the highest level with every slot spent is not offered`() {
        // Given
        val fight = facingTheGoblin(aCleric(5, slotsSpent(3 to 2)))
        val expected = guidingBoltAtTheGoblin(null, 2)

        // When
        val actual = fight.castingOffered(GUIDING_BOLT_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the lowest and highest levels spent the middle slot is spent and nothing higher is offered`() {
        // Given
        val fight = facingTheGoblin(aCleric(5, slotsSpent(1 to 4, 3 to 2)))
        val expected = guidingBoltAtTheGoblin(null)

        // When
        val actual = fight.castingOffered(GUIDING_BOLT_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard at level 3 casts acid arrow with a level 2 slot and has no higher one`() {
        // Given
        val fight = facingTheGoblin(aWizard(3))
        val expected = acidArrowAtTheGoblin(null)

        // When
        val actual = fight.castingOffered(ACID_ARROW_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `level 1 slots do not do for acid arrow, a level 2 spell`() {
        // Given
        val fight = facingTheGoblin(aWizard(3, slotsSpent(2 to 2)))
        val expected = acidArrowAtTheGoblin()

        // When
        val actual = fight.castingOffered(ACID_ARROW_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard at level 5 is offered acid arrow with a level 3 slot too`() {
        // Given
        val fight = facingTheGoblin(aWizard(5))
        val expected = acidArrowAtTheGoblin(null, 3)

        // When
        val actual = fight.castingOffered(ACID_ARROW_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its level 2 slots spent the wizard casts acid arrow with its level 3 slot and nothing higher`() {
        // Given
        val fight = facingTheGoblin(aWizard(5, slotsSpent(2 to 3)))
        val expected = acidArrowAtTheGoblin(null)

        // When
        val actual = fight.castingOffered(ACID_ARROW_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its level 2 and 3 slots spent the wizard is not offered acid arrow`() {
        // Given
        val fight = facingTheGoblin(aWizard(5, slotsSpent(2 to 3, 3 to 2)))
        val expected = acidArrowAtTheGoblin()

        // When
        val actual = fight.castingOffered(ACID_ARROW_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell whose higher slots add dice of another die is still offered with them`() {
        // Given
        val fight = facingTheGoblin(aClericKnowing(ODD_BOLT, 3))
        val key = "spell:test:spell/odd-bolt"
        val expected = listOf(castingOption(key, GOBLIN), castingOption(key, GOBLIN, 2))

        // When
        val actual = fight.castingOffered(key)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell no higher slot adds to is offered only with the slot it would spend`() {
        // Given
        val fight = facingTheGoblin(aClericKnowing(FLAT_BOLT, 3))
        val key = "spell:test:spell/flat-bolt"
        val expected = listOf(castingOption(key, GOBLIN))

        // When
        val actual = fight.castingOffered(key)

        // Then
        assertEquals(expected, actual)
    }
}
