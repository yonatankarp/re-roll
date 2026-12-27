package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ResourcesTest {
    @Test
    fun `spending a resource for the first time counts it`() {
        // Given
        val creature = hero()
        val expected = spent(FIRST_LEVEL_SLOT to 1)

        // When
        val actual = creature.after(DndEvent.ResourceSpent(HERO, FIRST_LEVEL_SLOT, 1)).spent

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spending more of a resource adds to what was spent`() {
        // Given
        val creature = hero(spent = spent(FIRST_LEVEL_SLOT to 1))
        val expected = spent(FIRST_LEVEL_SLOT to 3)

        // When
        val actual = creature.after(DndEvent.ResourceSpent(HERO, FIRST_LEVEL_SLOT, 2)).spent

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spending one resource leaves the others`() {
        // Given
        val creature = hero(spent = spent(FIRST_LEVEL_SLOT to 3))
        val expected = spent(FIRST_LEVEL_SLOT to 3, HIT_DICE to 3, SECOND_WIND to 1)

        // When
        val actual = creature.after(
            DndEvent.ResourceSpent(HERO, HIT_DICE, 3),
            DndEvent.ResourceSpent(HERO, SECOND_WIND, 1),
        ).spent

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `restoring some uses takes them off what was spent`() {
        // Given
        val creature = hero(spent = spent(FIRST_LEVEL_SLOT to 3, HIT_DICE to 2))
        val expected = spent(FIRST_LEVEL_SLOT to 2, HIT_DICE to 2)

        // When
        val actual = creature.after(
            DndEvent.ResourceRestored(HERO, FIRST_LEVEL_SLOT, DndEvent.ResourceRestored.Restoring.Uses(1)),
        ).spent

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `restoring more uses than were spent leaves none spent`() {
        // Given
        val creature = hero(spent = spent(FIRST_LEVEL_SLOT to 2, HIT_DICE to 2))
        val expected = spent(HIT_DICE to 2)

        // When
        val actual = creature.after(
            DndEvent.ResourceRestored(HERO, FIRST_LEVEL_SLOT, DndEvent.ResourceRestored.Restoring.Uses(5)),
        ).spent

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `restoring exactly what was spent leaves none spent`() {
        // Given
        val creature = hero(spent = spent(SECOND_WIND to 1))
        val expected = Actor.Spent.Nothing

        // When
        val actual = creature.after(
            DndEvent.ResourceRestored(HERO, SECOND_WIND, DndEvent.ResourceRestored.Restoring.Uses(1)),
        ).spent

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `restoring all of a resource leaves none of it spent`() {
        // Given
        val creature = hero(spent = spent(HIT_DICE to 2, SECOND_WIND to 1))
        val expected = 0

        // When
        val actual = creature.after(
            DndEvent.ResourceRestored(HERO, HIT_DICE, DndEvent.ResourceRestored.Restoring.All),
        ).spent[HIT_DICE]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `restoring all of a resource leaves the others as they were`() {
        // Given
        val creature = hero(spent = spent(HIT_DICE to 2, SECOND_WIND to 1))
        val expected = 1

        // When
        val actual = creature.after(
            DndEvent.ResourceRestored(HERO, HIT_DICE, DndEvent.ResourceRestored.Restoring.All),
        ).spent[SECOND_WIND]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a resource not spent counts as none`() {
        // Given
        val creature = hero(spent = spent(SECOND_WIND to 1))
        val expected = 0

        // When
        val actual = creature.spent[HIT_DICE]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a resource is spent at least once`() {
        // Given
        val expected = "A resource is spent at least once, not 0 times"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DndEvent.ResourceSpent(HERO, HIT_DICE, 0) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a resource comes back at least once`() {
        // Given
        val expected = "A resource comes back at least once, not 0 times"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DndEvent.ResourceRestored.Restoring.Uses(0) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a resource listed as spent is spent more than none`() {
        // Given
        val expected = "A resource listed as spent is spent at least once"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { spent(HIT_DICE to 2, SECOND_WIND to 0) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spending past the largest count fails`() {
        // Given
        val creature = hero(spent = spent(HIT_DICE to Int.MAX_VALUE))
        val expected = "Can't spend past ${Int.MAX_VALUE} of hitDice"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            creature.after(
                DndEvent.ResourceSpent(HERO, HIT_DICE, 1),
            )
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spending up to the largest count is kept`() {
        // Given
        val creature = hero(spent = spent(HIT_DICE to Int.MAX_VALUE - 1))
        val expected = spent(HIT_DICE to Int.MAX_VALUE)

        // When
        val actual = creature.after(DndEvent.ResourceSpent(HERO, HIT_DICE, 1)).spent

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a resource is any name that is not blank`() {
        // Given
        val names = listOf("slot:1", "", " ")
        val expected = listOf("slot:1", null, null)

        // When
        val actual = names.map { Actor.Resource.parse(it)?.toString() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asking outright for a blank resource fails`() {
        // Given
        val expected = "A resource has a name"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Actor.Resource.of("") }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `restoring all of a resource that was not spent changes nothing`() {
        // Given
        val creature = hero(spent = spent(SECOND_WIND to 1))
        val expected = spent(SECOND_WIND to 1)

        // When
        val actual = creature.after(
            DndEvent.ResourceRestored(HERO, FIRST_LEVEL_SLOT, DndEvent.ResourceRestored.Restoring.All),
        ).spent

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `restoring some uses of a resource that was not spent changes nothing`() {
        // Given
        val creature = hero(spent = spent(SECOND_WIND to 1))
        val expected = spent(SECOND_WIND to 1)

        // When
        val actual = creature.after(
            DndEvent.ResourceRestored(HERO, HIT_DICE, DndEvent.ResourceRestored.Restoring.Uses(1)),
        ).spent

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what was spent is kept as it was given`() {
        // Given
        val counts = mutableMapOf(HIT_DICE to 2)
        val spentSoFar = Actor.Spent(counts)
        val expected = 2

        // When
        val actual = spentSoFar.also { counts[HIT_DICE] = 5 }[HIT_DICE]

        // Then
        assertEquals(expected, actual)
    }
}
