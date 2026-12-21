package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Mage Armor on offer: a touch, at each of the wizard's side within 5 feet, itself and the dying included, armoured or
// not and already warded or not, while its action and a slot are left. The wizard on 5,9 (8 Hit Points at level 1), a
// goblin warrior on 5,1.

private val PLAYER = ActorId.PLAYER

private fun theWizardWith(vararg others: Pair<Actor, Square>, wizard: Actor = aWizard(1)): DndState =
    anArena(wizard to Square(5, 9), *others, aGoblin() to Square(5, 1))

class MageArmorOfferTest {
    @Test
    fun `the wizard alone may ward only itself`() {
        // Given
        val fight = theWizardWith()
        val expected = listOf(castAt(MAGE_ARMOR_KEY, PLAYER, "8 HP"))

        // When
        val actual = fight.castingOffered(MAGE_ARMOR_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally beside the wizard may be warded after it, in its armour all the same`() {
        // Given
        val fight = theWizardWith(aCompanion(pregen = SRD_FIGHTER) to Square(6, 9))
        val expected = listOf(castAt(MAGE_ARMOR_KEY, PLAYER, "8 HP"), castAt(MAGE_ARMOR_KEY, ALLY, "12 HP"))

        // When
        val actual = fight.castingOffered(MAGE_ARMOR_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally 10 feet off is out of the touch`() {
        // Given
        val fight = theWizardWith(aCompanion(pregen = SRD_FIGHTER) to Square(7, 9))
        val expected = listOf(castAt(MAGE_ARMOR_KEY, PLAYER, "8 HP"))

        // When
        val actual = fight.castingOffered(MAGE_ARMOR_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying ally beside the wizard may be warded`() {
        // Given
        val fight = theWizardWith(aCompanion(pregen = SRD_FIGHTER, hp = 0) to Square(6, 9))
        val expected = listOf(castAt(MAGE_ARMOR_KEY, PLAYER, "8 HP"), castAt(MAGE_ARMOR_KEY, ALLY, "0 HP"))

        // When
        val actual = fight.castingOffered(MAGE_ARMOR_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard already warded may cast it again`() {
        // Given
        val fight = theWizardWith(wizard = aWizard(1).copy(effects = listOf(mageArmorFrom())))
        val expected = listOf(castAt(MAGE_ARMOR_KEY, PLAYER, "8 HP"))

        // When
        val actual = fight.castingOffered(MAGE_ARMOR_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with both slots spent it is not on offer`() {
        // Given
        val fight = theWizardWith(wizard = aWizard(1, slotsSpent(1 to 2)))
        val expected = emptyList<Any>()

        // When
        val actual = fight.castingOffered(MAGE_ARMOR_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 3 wizard with its level 1 slots spent may cast it once, with no slot named and none higher offered`() {
        // Given
        val fight = theWizardWith(wizard = aWizard(3, slotsSpent(1 to 4)))
        val expected = listOf(castAt(MAGE_ARMOR_KEY, PLAYER, "8 HP"))

        // When
        val actual = fight.castingOffered(MAGE_ARMOR_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shield is never on offer, as it waits for a hit`() {
        // Given
        val fight = theWizardWith()
        val expected = emptyList<Any>()

        // When
        val actual = fight.castingOffered(SHIELD_KEY)

        // Then
        assertEquals(expected, actual)
    }
}
