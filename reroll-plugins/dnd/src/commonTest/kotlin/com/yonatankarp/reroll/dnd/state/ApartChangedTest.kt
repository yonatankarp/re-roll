package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

// The members of the party the story set apart from the rest, kept until each rejoins it, whatever befalls them apart.

private val SCOUT = ActorId("scout")

/** The hero and the scout who travels with it, each at 10 Hit Points. */
private fun theHeroAndTheScout() = DndState(listOf(hero(), actor(SCOUT)))

class ApartChangedTest {
    @Test
    fun `a member set apart is kept apart`() {
        // Given
        val expected = setOf(SCOUT)

        // When
        val actual = theHeroAndTheScout().apply(DndEvent.ApartChanged(SCOUT, apart = true)).apart

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a member brought back is apart no more`() {
        // Given
        val expected = emptySet<ActorId>()

        // When
        val actual = theHeroAndTheScout().apply(DndEvent.ApartChanged(SCOUT, apart = true))
            .apply(DndEvent.ApartChanged(SCOUT, apart = false)).apart

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `members set apart one after another are kept in the order set apart`() {
        // Given
        val expected = listOf(SCOUT, HERO)

        // When
        val actual = theHeroAndTheScout().apply(DndEvent.ApartChanged(SCOUT, apart = true))
            .apply(DndEvent.ApartChanged(HERO, apart = true)).apart.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a member who dies apart stays apart`() {
        // Given
        val expected = Pair(setOf(SCOUT), true)

        // When
        val dead = theHeroAndTheScout().apply(DndEvent.ApartChanged(SCOUT, apart = true)).apply(DndEvent.ExhaustedToDeath(SCOUT))
        val actual = Pair(dead.apart, dead.actors.getValue(SCOUT).isDead)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a foe is never set apart from the party`() {
        // Given
        val run = DndState(listOf(hero(), foe()))
        val expected = "Only a member of the party is set apart from it"

        // When
        val actual = assertFailsWith<Refusal> { run.apply(DndEvent.ApartChanged(FOE, apart = true)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no one outside the run is set apart`() {
        // Given
        val expected = "Unknown actor scout"

        // When
        val actual = assertFailsWith<Refusal> { DndState(listOf(hero())).apply(DndEvent.ApartChanged(SCOUT, apart = true)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run with a member set apart differs from the same run with none`() {
        // Given
        val expected = theHeroAndTheScout()

        // When
        val actual = expected.apply(DndEvent.ApartChanged(SCOUT, apart = true))

        // Then
        assertNotEquals(expected, actual)
    }
}
