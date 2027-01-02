package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.granted
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// Use Magic Device's Attunement: a character with it attunes to as many as four magic items at once, not three.
private val THREE = listOf(SrdItems.scrollOfMagicMissile, SrdItems.thievesTools, SrdItems.potionOfHealing)
private val FOUR = THREE + SrdItems.dagger

// The wizard carrying the Ring of Protection it found, attuned to [attuned], its species granting [passives].
private fun aWizardAttunedTo(attuned: List<ContentId>, vararg passives: Passive): DndState =
    aRunAs(SRD_WIZARD).withFound(listOf(SrdItems.ringOfProtection)).withPlayer { it.copy(build = checkNotNull(it.build).granted(*passives), attuned = attuned) }

class AttunementSlotsTest {
    @Test
    fun `a character with four attunement slots attuned to three is offered the ring as a fourth and told of four`() {
        // Given
        val expected = "Change your gear. You are attuned to 3 of 4 items." to true

        // When
        val asked = aWizardAttunedTo(THREE, Passive.AttunementSlots(4)).gearAtRestAsked()
        val actual = asked.prompt to asked.options.any { it.id == GearChoice.attuning(SrdItems.ringOfProtection) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character with four attunement slots attuned to four is offered no fifth`() {
        // Given
        val expected = false

        // When
        val actual = aWizardAttunedTo(FOUR, Passive.AttunementSlots(4)).gearAtRestAsked().options
            .any { it.id == GearChoice.attuning(SrdItems.ringOfProtection) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two passives raising the limit give the larger`() {
        // Given
        val expected = 5

        // When
        val actual = checkNotNull(aWizardAttunedTo(emptyList(), Passive.AttunementSlots(4), Passive.AttunementSlots(5)).actors[ActorId.PLAYER]).attunementLimit

        // Then
        assertEquals(expected, actual)
    }
}
