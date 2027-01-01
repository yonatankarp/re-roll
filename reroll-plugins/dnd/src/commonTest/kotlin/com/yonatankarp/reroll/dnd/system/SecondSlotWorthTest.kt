package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.A_HEALING_SPENDING_A_LEVEL_2_SLOT
import com.yonatankarp.reroll.dnd.spellcasting.A_TWO_SLOT_WARD
import com.yonatankarp.reroll.dnd.spellcasting.A_WARD_SPENDING_A_LEVEL_2_SLOT
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_ARMOR
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// What the party's judge weighs a spell spending a second slot worth, as Contingency spends one: the price of both
// slots' levels, where a spell spending one pays only its own. The level 3 cleric pregen (four level 1 slots, two level
// 2) on 5,5 beside its ally at 3 of 12 Hit Points on 6,5, or the level 3 wizard pregen knowing Mage Armor, each facing a
// goblin warrior on 5,4.

/** The level 3 cleric knowing [levelled] as its levelled spells, in that order, beside its hurt ally. */
private fun theClericKnowing(vararg levelled: Spell): DndState = anArena(
    thePlayer(SRD_CLERIC).copy(build = clericPregen(3, levelled = levelled.toList()).built(), spent = withChannelDivinitySpent(3, slotsSpent())) to
        Square(5, 5),
    anAlly(hp = 3) to Square(6, 5),
    aGoblin() to Square(5, 4),
)

/** The level 3 wizard knowing Mage Armor and [ward], facing the goblin. */
private fun theWizardKnowing(ward: Spell): DndState = anArena(
    thePlayer(SRD_WIZARD).copy(build = wizardPregen(3, levelled = listOf(MAGE_ARMOR, ward)).built()) to Square(5, 5),
    aGoblin() to Square(5, 4),
)

/** Casting [spell] at [target], with the slot it would spend. */
private fun castingAtThe(spell: Spell, target: ActorId) = TurnChoice.Cast(spell.id, TurnChoice.Cast.Aim.At(target, TurnChoice.Use.Looks.HitPoints(0)))

/** What the wizard knowing [ward] weighs casting it on itself worth. */
private fun wardWorth(ward: Spell): Double = checkNotNull(theWizardKnowing(ward).worthOfTheTurns(castingAtThe(ward, ActorId.PLAYER)))

class SecondSlotWorthTest {
    @Test
    fun `the heal spending a second level 2 slot is worth less than cure wounds, the same heal spending one`() {
        // Given
        val fight = theClericKnowing(CURE_WOUNDS, A_HEALING_SPENDING_A_LEVEL_2_SLOT)
        val expected = true

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(castingAtThe(A_HEALING_SPENDING_A_LEVEL_2_SLOT, ALLY))) <
            checkNotNull(fight.worthOfTheTurns(castingAtThe(CURE_WOUNDS, ALLY)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second level 2 slot beside mage armor's ward costs twice what a second level 1 slot does`() {
        // Given: each level of a slot priced alike, so the level 2 second slot takes off twice the level 1 one
        val expected = (wardWorth(MAGE_ARMOR) - wardWorth(A_TWO_SLOT_WARD)) * 2

        // When
        val actual = wardWorth(MAGE_ARMOR) - wardWorth(A_WARD_SPENDING_A_LEVEL_2_SLOT)

        // Then
        assertEquals(expected, actual, 1e-12)
    }

    @Test
    fun `knowing both heals, the one spending a second slot offered first, the cleric casts cure wounds at its hurt ally`() {
        // Given
        val fight = theClericKnowing(A_HEALING_SPENDING_A_LEVEL_2_SLOT, CURE_WOUNDS)
        val expected = Option.Id("$CURE_WOUNDS_KEY|ally")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
