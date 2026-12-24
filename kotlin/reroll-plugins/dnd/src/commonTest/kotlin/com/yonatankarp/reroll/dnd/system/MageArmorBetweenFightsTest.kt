package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_ARMOR
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Mage Armor cast between fights: its 8 hours run through the fights in them, counted down as hours pass, and the
// ward ends when armour is put on. The wizard pregen at level 1, Armor Class 12 in no armour, 15 warded.

private val PLAYER = ActorId.PLAYER

/** The wizard pregen having cast Mage Armor on itself between fights. */
private fun theWardedWizard(): DndState {
    val run = aRunAs(SRD_WIZARD)
    return run.after(run.applying(DndEffect.CastBetween(PLAYER, MAGE_ARMOR.id, ritual = false)).events)
}

class MageArmorBetweenFightsTest {
    @Test
    fun `cast between fights on itself it spends a level 1 slot and wards the wizard for 8 hours`() {
        // Given
        val expected = listOf(DndEvent.ResourceSpent(PLAYER, Actor.Resource.SpellSlot(1), 1), wardOf(MAGE_ARMOR))

        // When
        val actual = aRunAs(SRD_WIZARD).applying(DndEffect.CastBetween(PLAYER, MAGE_ARMOR.id, ritual = false)).ownEvents()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard warded before a fight has armor class 15 in it`() {
        // Given
        val warded = theWardedWizard().player
        val fight = anArena(warded to Square(5, 9), aGoblin() to Square(5, 8))
        val expected = 15

        // When
        val actual = fight.actors.getValue(PLAYER).armorClass(SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ward is still on after 7 hours and ends after 8`() {
        // Given
        val warded = theWardedWizard()
        val expected = 15 to 12

        // When
        val actual = warded.afterAll(DndEvent.TimePassed(7)).player.armorClass(SRD_RULEBOOK) to
            warded.afterAll(DndEvent.TimePassed(8)).player.armorClass(SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `putting on armour ends the ward`() {
        // Given
        val warded = theWardedWizard().withFound(listOf(SrdItems.leatherArmor), stowed = listOf(SrdItems.leatherArmor))
        val leather = GearChoice.Change.Equip(SrdItems.leatherArmor, "Leather Armor")
        val expected = DndEvent.EffectEnded(PLAYER, MAGE_ARMOURED, PLAYER)

        // When
        val actual = warded.applying(DndEffect.ChangeGear(leather)).ownEvents().last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `going on to another scene passes an hour while only mage armor lingers`() {
        // Given
        val warded = theWardedWizard()
        val expected = listOf<DndEvent>(DndEvent.TimePassed(1))

        // When
        val actual = THE_RULES.sceneEntered(warded)

        // Then
        assertEquals(expected, actual)
    }
}
