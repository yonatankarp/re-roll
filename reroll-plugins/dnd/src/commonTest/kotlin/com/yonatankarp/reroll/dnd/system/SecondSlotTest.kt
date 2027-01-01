package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.WIZARD_LEVELLED
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.spellcasting.A_HEALING_SPENDING_A_LEVEL_2_SLOT
import com.yonatankarp.reroll.dnd.spellcasting.A_TWO_SLOT_WARD
import com.yonatankarp.reroll.dnd.spellcasting.A_WARD_SPENDING_A_LEVEL_2_SLOT
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell that spends a second slot besides its own, as Contingency spends the slot of the spell it stores: both slots
// are spent, the second the lowest left of its least level or higher once the first is, and with no second slot left
// it is not cast. A level 1 wizard has two level 1 slots; a level 3 wizard four level 1 slots and two level 2.

private val PLAYER = ActorId.PLAYER
private val A_LEVEL_1_SLOT = Actor.Resource.SpellSlot(1)
private val A_LEVEL_2_SLOT = Actor.Resource.SpellSlot(2)
private val A_LEVEL_3_SLOT = Actor.Resource.SpellSlot(3)

/** The wizard pregen at [level] knowing [spell] beside its spells, having spent [spent], between fights. */
private fun aWizardKnowing(spell: Spell, level: Int = 1, spent: Actor.Spent = Actor.Spent.Nothing): DndState {
    val run = aRunAs(SRD_WIZARD)
    return run.withPlayerAt(run.player.hp, spent, wizardPregen(level, WIZARD_LEVELLED + spell).built())
}

/** The run once [this] wizard has cast [spell] on itself between fights. */
private fun DndState.afterCasting(spell: Spell): DndState = after(applying(DndEffect.CastBetween(PLAYER, spell.id, ritual = false)).events)

private val FREE_WARDS = Pool.of("free-wards")

/** A made-up class whose level 1 grants one cast of [A_TWO_SLOT_WARD] a Long Rest without a slot. */
private val A_FREE_WARD_CLASS = characterClass(
    "test:class/free-warder",
    grants = mapOf(
        Level.of(1) to listOf(
            Feature(
                Feature.Id(requireNotNull(ContentId.parse("test:feature/free-ward"))),
                "Free Ward",
                listOf(Passive.FreeCasts(FREE_WARDS, setOf(A_TWO_SLOT_WARD.id))),
                Feature.Uses(FREE_WARDS, Formula(1, emptyList(), null), mapOf(Rest.Long to Feature.Uses.Recharge.All)),
                emptyList(),
            ),
        ),
    ),
)

class SecondSlotTest {
    @Test
    fun `a ward spending a second level 1 slot spends both of the level 1 wizards slots`() {
        // Given
        val expected = 2

        // When
        val actual = aWizardKnowing(A_TWO_SLOT_WARD).afterCasting(A_TWO_SLOT_WARD).player.spent[A_LEVEL_1_SLOT]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cast spends its own level 1 slot and then the second level 2 one`() {
        // Given
        val expected = listOf(DndEvent.ResourceSpent(PLAYER, A_LEVEL_1_SLOT, 1), DndEvent.ResourceSpent(PLAYER, A_LEVEL_2_SLOT, 1))

        // When
        val actual = aWizardKnowing(A_WARD_SPENDING_A_LEVEL_2_SLOT, level = 3)
            .applying(DndEffect.CastBetween(PLAYER, A_WARD_SPENDING_A_LEVEL_2_SLOT.id, ritual = false))
            .ownEvents().filterIsInstance<DndEvent.ResourceSpent>()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with one level 2 slot left the ward spending a level 2 slot spends a level 1 slot and that last level 2 one`() {
        // Given
        val expected = 1 to 2

        // When
        val cast = aWizardKnowing(A_WARD_SPENDING_A_LEVEL_2_SLOT, level = 3, spent = slotsSpent(2 to 1))
            .afterCasting(A_WARD_SPENDING_A_LEVEL_2_SLOT)
        val actual = cast.player.spent[A_LEVEL_1_SLOT] to cast.player.spent[A_LEVEL_2_SLOT]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 5 wizard casting the ward spending a second level 1 slot spends two level 1 slots and no higher one`() {
        // Given
        val expected = 2 to 0

        // When
        val cast = aWizardKnowing(A_TWO_SLOT_WARD, level = 5).afterCasting(A_TWO_SLOT_WARD)
        val actual = cast.player.spent[A_LEVEL_1_SLOT] to cast.player.spent[A_LEVEL_2_SLOT]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with one slot left the ward spending a second is not offered and mage armor still is`() {
        // Given
        val expected = listOf("cast:player:srd52:spell/mage-armor" to false)

        // When
        val actual = aWizardKnowing(A_TWO_SLOT_WARD, spent = slotsSpent(1 to 1)).castsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with both slots left the ward spending a second is offered`() {
        // Given
        val expected = listOf("cast:player:srd52:spell/mage-armor" to false, "cast:player:srd52:spell/two-slot-ward" to false)

        // When
        val actual = aWizardKnowing(A_TWO_SLOT_WARD).castsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the second slot is the lowest left of its least level, a level 2 one beside a level 1 slot spent first`() {
        // Given
        val expected = 1 to 1

        // When
        val cast = aWizardKnowing(A_WARD_SPENDING_A_LEVEL_2_SLOT, level = 3).afterCasting(A_WARD_SPENDING_A_LEVEL_2_SLOT)
        val actual = cast.player.spent[A_LEVEL_1_SLOT] to cast.player.spent[A_LEVEL_2_SLOT]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with level 2 and level 3 slots left the second slot is a level 2 one, never the higher`() {
        // Given: a level 5 wizard, with four level 1 slots, three level 2 and two level 3
        val expected = listOf(1, 1, 0)

        // When
        val cast = aWizardKnowing(A_WARD_SPENDING_A_LEVEL_2_SLOT, level = 5).afterCasting(A_WARD_SPENDING_A_LEVEL_2_SLOT)
        val actual = listOf(A_LEVEL_1_SLOT, A_LEVEL_2_SLOT, A_LEVEL_3_SLOT).map { cast.player.spent[it] }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with level 1 slots left but none of level 2 the ward spending a level 2 slot is not cast`() {
        // Given
        val expected = false

        // When
        val actual = aWizardKnowing(A_WARD_SPENDING_A_LEVEL_2_SLOT, level = 3, spent = slotsSpent(2 to 2)).player
            .canCast(A_WARD_SPENDING_A_LEVEL_2_SLOT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a higher slot is offered where a second of its level is left for the cast`() {
        // Given
        val expected = listOf(Spell.Level.of(2))

        // When
        val actual = aWizardKnowing(A_HEALING_SPENDING_A_LEVEL_2_SLOT, level = 3).player.upcastSlots(A_HEALING_SPENDING_A_LEVEL_2_SLOT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a higher slot that would take the last one the second needs is not offered`() {
        // Given
        val expected = emptyList<Spell.Level>()

        // When
        val actual = aWizardKnowing(A_HEALING_SPENDING_A_LEVEL_2_SLOT, level = 3, spent = slotsSpent(2 to 1)).player
            .upcastSlots(A_HEALING_SPENDING_A_LEVEL_2_SLOT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature casting the ward spending a second slot without a slot does not cast it`() {
        // Given
        val caster = thePlayer(SRD_WIZARD).copy(build = buildOf(levels = listOf(level(A_FREE_WARD_CLASS))).built())
        val expected = false

        // When
        val actual = caster.canCastFreeNow(A_TWO_SLOT_WARD, ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }
}
