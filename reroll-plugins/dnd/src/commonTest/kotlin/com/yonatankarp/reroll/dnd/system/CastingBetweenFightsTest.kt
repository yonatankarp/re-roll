package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.WIZARD_LEVELLED
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.spellcasting.A_SHORT_WARD
import com.yonatankarp.reroll.dnd.spellcasting.A_WARDING_RITUAL
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_ARMOR
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Casting between a scene's choices, outside a fight: a slot is spent as in a fight and stays spent, a ritual costs
// none and needs the scene's time, and only a spell that does something then for someone in the party is offered.

private val PLAYER = ActorId.PLAYER
private val A_LEVEL_1_SLOT = Actor.Resource.SpellSlot(1)

/** What the player is left under while it lasts: [what], as a rage bars spells or a spell puts it to sleep. */
private fun leftUnder(what: ActiveEffect.What) =
    DndEvent.EffectAdded(PLAYER, ActiveEffect(ActiveEffect.Source.of("test:left-under"), PLAYER, what, ActiveEffect.Lasts.UntilEnded))

class CastingBetweenFightsTest {
    @Test
    fun `a slot spent on cure wounds between fights stays spent as the hours pass`() {
        // Given
        val run = aHurtCleric()
        val expected = 1 to 1

        // When
        val cast = run.after(run.applying(DndEffect.CastBetween(PLAYER, CURE_WOUNDS.id, ritual = false), seeded("cure")).events)
        val actual = cast.player.spent[A_LEVEL_1_SLOT] to cast.afterAll(DndEvent.TimePassed(8)).player.spent[A_LEVEL_1_SLOT]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with both level 1 slots spent the cleric casts no healing between fights`() {
        // Given
        val run = aHurtCleric().withPlayerAt(3, slotsSpent(1 to 2))
        val expected = emptyList<Pair<String, Boolean>>()

        // When
        val actual = run.castsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hurt cleric is offered its healing spells and needs no rest for them`() {
        // Given
        val expected = listOf("cast:player:srd52:spell/cure-wounds" to false, "cast:player:srd52:spell/healing-word" to false)

        // When
        val actual = aHurtCleric().castsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ritual is offered with no slot left and needs the scenes time to rest`() {
        // Given
        val run = aWizardKnowingTheRitual(slotsSpent(1 to 2))
        val expected = listOf("ritual:player:srd52:spell/warding-ritual" to true)

        // When
        val actual = run.castsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with a slot left the ritual is offered both with the slot and as a ritual`() {
        // Given
        val run = aWizardKnowingTheRitual()
        val expected = listOf(
            "cast:player:srd52:spell/mage-armor" to false,
            "cast:player:srd52:spell/warding-ritual" to false,
            "ritual:player:srd52:spell/warding-ritual" to true,
        )

        // When
        val actual = run.castsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ritual cast spends no slot and only wards`() {
        // Given
        val run = aWizardKnowingTheRitual(slotsSpent(1 to 2))
        val expected = listOf(wardOf(A_WARDING_RITUAL))

        // When
        val actual = run.applying(DndEffect.CastBetween(PLAYER, A_WARDING_RITUAL.id, ritual = true)).ownEvents()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizards attack and fight spells are not offered between fights, only mage armor`() {
        // Given
        val expected = listOf("cast:player:srd52:spell/mage-armor" to false)

        // When
        val actual = aRunAs(SRD_WIZARD).castsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unhurt cleric is offered nothing to cast between fights`() {
        // Given
        val expected = emptyList<Pair<String, Boolean>>()

        // When
        val actual = aRunAs(SRD_CLERIC).castsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell no longer offered is refused`() {
        // Given
        val expected = "player can't cast srd52:spell/cure-wounds now"

        // When
        val actual = assertFailsWith<Refusal> {
            aRunAs(SRD_CLERIC).applying(DndEffect.CastBetween(PLAYER, CURE_WOUNDS.id, ritual = false))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `mage armor is not offered to one it already wards`() {
        // Given
        val run = aRunAs(SRD_WIZARD).afterAll(wardOf(MAGE_ARMOR))
        val expected = emptyList<Pair<String, Boolean>>()

        // When
        val actual = run.castsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `mage armor is not offered to one wearing armour`() {
        // Given
        val run = aRunAs(SRD_WIZARD).withFound(listOf(SrdItems.leatherArmor))
        val expected = emptyList<Pair<String, Boolean>>()

        // When
        val actual = run.castsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in a fight a hurt cleric is offered nothing to cast between choices`() {
        // Given
        val expected = emptyList<Pair<String, Boolean>>()

        // When
        val actual = aSkirmish(aCleric(1).copy(hp = 3)).castsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ward of less than an hour is not offered between fights`() {
        // Given
        val run = aRunAs(SRD_WIZARD).let { it.withPlayerAt(it.player.hp, build = wizardPregen(1, WIZARD_LEVELLED + A_SHORT_WARD).built()) }
        val expected = listOf("cast:player:srd52:spell/mage-armor" to false)

        // When
        val actual = run.castsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `mage armor helps the wizard in no armour and not the fighter beside it in chain mail`() {
        // Given
        val run = aRunAs(SRD_WIZARD).joinedBy(aCompanion())
        val expected = listOf(PLAYER)

        // When
        val actual = run.castsBetweenFights(SRD_RULEBOOK).single().targets

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard barred from spells is offered no ritual`() {
        // Given
        val run = aWizardKnowingTheRitual(slotsSpent(1 to 2)).afterAll(leftUnder(ActiveEffect.What.Changes(Modifier.NoSpells)))
        val expected = emptyList<Pair<String, Boolean>>()

        // When
        val actual = run.castsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconscious cleric above 0 hit points is offered nothing to cast`() {
        // Given
        val run = aHurtCleric().afterAll(leftUnder(ActiveEffect.What.Has(Condition.Unconscious)))
        val expected = emptyList<Pair<String, Boolean>>()

        // When
        val actual = run.castsOffered()

        // Then
        assertEquals(expected, actual)
    }
}
