package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A story sets a member of the party apart from the rest and brings it back: the fighter pregen and its ally. Setting
// apart one already apart, or no one of the party, and bringing back one not apart, change nothing.

private val PLAYER = ActorId.PLAYER

private fun theFighterAndItsAlly() = aRunAs(SRD_FIGHTER).joinedBy(aCompanion(ALLY))

private val NOTHING = emptyList<Occurrence<DndEvent>>()

class SetApartTest {
    @Test
    fun `a companion set apart is told apart`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.ApartChanged(ALLY, apart = true)))

        // When
        val actual = theFighterAndItsAlly().applying(DndEffect.SetApart(ALLY)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player's character can be set apart too`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.ApartChanged(PLAYER, apart = true)))

        // When
        val actual = theFighterAndItsAlly().applying(DndEffect.SetApart(PLAYER)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion already apart is not set apart again`() {
        // Given
        val expected = NOTHING

        // When
        val actual = theFighterAndItsAlly().withApart(ALLY).applying(DndEffect.SetApart(ALLY)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion the party does not have is set apart from nothing`() {
        // Given
        val expected = NOTHING

        // When
        val actual = theFighterAndItsAlly().applying(DndEffect.SetApart(ActorId("companion-5"))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a foe is not set apart from the party`() {
        // Given
        val expected = NOTHING

        // When
        val actual = theFighterAndItsAlly().joinedBy(goblin()).applying(DndEffect.SetApart(goblin().id)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion apart rejoins the party`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.ApartChanged(ALLY, apart = false)))

        // When
        val actual = theFighterAndItsAlly().withApart(ALLY).applying(DndEffect.Rejoin(ALLY)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion never apart has nothing to rejoin`() {
        // Given
        val expected = NOTHING

        // When
        val actual = theFighterAndItsAlly().withApart(PLAYER).applying(DndEffect.Rejoin(ALLY)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion who died apart still rejoins`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.ApartChanged(ALLY, apart = false)))

        // When
        val actual = theFighterAndItsAlly().withApart(ALLY).afterAll(DndEvent.ExhaustedToDeath(ALLY)).applying(DndEffect.Rejoin(ALLY)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion who died apart is still dead once it rejoins`() {
        // Given
        val dead = theFighterAndItsAlly().withApart(ALLY).afterAll(DndEvent.ExhaustedToDeath(ALLY))
        val expected = true

        // When
        val actual = dead.afterAll(DndEvent.ApartChanged(ALLY, apart = false)).actors.getValue(ALLY).isDead

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion who died of failed death saves apart is still dead once it rejoins`() {
        // Given
        val dead = aRunAs(SRD_FIGHTER).joinedBy(aCompanion(ALLY, hp = 0).copy(deathSaves = Actor.DeathSaves(0, 3))).withApart(ALLY)
        val expected = Actor.DeathSaves(0, 3)

        // When
        val actual = dead.afterAll(DndEvent.ApartChanged(ALLY, apart = false)).actors.getValue(ALLY).deathSaves

        // Then
        assertEquals(expected, actual)
    }
}
