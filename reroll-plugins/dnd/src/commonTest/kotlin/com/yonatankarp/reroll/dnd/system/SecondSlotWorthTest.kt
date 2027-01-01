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
import com.yonatankarp.reroll.dnd.state.Actor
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

/** The wizard at [level] knowing Mage Armor and [ward], having spent [spent], facing the goblin. */
private fun theWizardKnowing(ward: Spell, level: Int, spent: Actor.Spent): DndState = anArena(
    thePlayer(SRD_WIZARD).copy(build = wizardPregen(level, levelled = listOf(MAGE_ARMOR, ward)).built(), spent = spent) to Square(5, 5),
    aGoblin() to Square(5, 4),
)

/** Casting [spell] at [target], with the lowest slot that will do unless a higher [slot] is chosen. */
private fun castingAtThe(spell: Spell, target: ActorId, slot: Int? = null) =
    TurnChoice.Cast(spell.id, TurnChoice.Cast.Aim.At(target, TurnChoice.Use.Looks.HitPoints(0)), slot?.let(Spell.Level::of))

/**
 * What the wizard at [level], having spent [spent], weighs casting [ward] on itself worth, with the lowest slot that
 * will do unless a higher [slot] is chosen.
 */
private fun wardWorth(ward: Spell, level: Int = 3, spent: Actor.Spent = Actor.Spent.Nothing, slot: Int? = null): Double =
    checkNotNull(theWizardKnowing(ward, level, spent).worthOfTheTurns(castingAtThe(ward, ActorId.PLAYER, slot)))

/**
 * What casting [ward] with [slot], beside Mage Armor with a level 1 slot, costs the wizard at [level] having spent
 * [spent], counted in slot levels: Mage Armor's worth less the ward's, over what a second level 1 slot beside Mage Armor
 * takes off (the ward spending a second slot of level 1 or higher, a level 1 one while one is left). Mage Armor's ward
 * is the same at any slot, so only the slots' levels tell the casts apart.
 */
private fun levelsPaidBeyondMageArmor(ward: Spell, level: Int = 3, spent: Actor.Spent = Actor.Spent.Nothing, slot: Int? = null): Double {
    val mageArmor = wardWorth(MAGE_ARMOR, level, spent)
    return (mageArmor - wardWorth(ward, level, spent, slot)) / (mageArmor - wardWorth(A_TWO_SLOT_WARD, level, spent))
}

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
    fun `a second level 2 slot beside mage armor's ward costs two slot levels more than mage armor`() {
        // Given: the level 3 wizard, with level 2 slots left; each slot level priced alike
        val expected = 2.0

        // When
        val actual = levelsPaidBeyondMageArmor(A_WARD_SPENDING_A_LEVEL_2_SLOT)

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `with no level 2 slot left the second slot is a level 3 one, three slot levels beyond mage armor`() {
        // Given: a level 5 wizard, with four level 1 slots, three level 2 and two level 3, the level 2 ones spent
        val expected = 3.0

        // When
        val actual = levelsPaidBeyondMageArmor(A_WARD_SPENDING_A_LEVEL_2_SLOT, level = 5, spent = slotsSpent(2 to 3))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `cast with its last level 2 slot chosen the ward's second slot is a level 3 one, four slot levels beyond mage armor`() {
        // Given: a level 5 wizard with one level 2 slot left, the ward cast with it (2) and a level 3 second (3), Mage
        // Armor with a level 1 slot (1)
        val expected = 4.0

        // When
        val actual = levelsPaidBeyondMageArmor(A_WARD_SPENDING_A_LEVEL_2_SLOT, level = 5, spent = slotsSpent(2 to 2), slot = 2)

        // Then
        assertEquals(expected, actual, 1e-9)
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
