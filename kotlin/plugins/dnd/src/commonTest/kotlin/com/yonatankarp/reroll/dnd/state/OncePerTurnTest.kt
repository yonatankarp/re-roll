package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class OncePerTurnTest {
    @Test
    fun `doing something once a turn marks it`() {
        // Given
        val creature = hero()
        val expected = listOf(mark("attack"))

        // When
        val actual = creature.after(DndEvent.OncePerTurnUsed(HERO, mark("attack"))).usedThisTurn

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second once-a-turn thing joins the first`() {
        // Given
        val creature = hero(usedThisTurn = listOf(mark("attack")))
        val expected = listOf(mark("attack"), mark("once:sneak-attack"))

        // When
        val actual = creature.after(DndEvent.OncePerTurnUsed(HERO, mark("once:sneak-attack"))).usedThisTurn

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `marking the same thing again marks it again after the others`() {
        // Given
        val creature = hero(usedThisTurn = listOf(mark("attack"), mark("once:sneak-attack")))
        val expected = listOf(mark("attack"), mark("once:sneak-attack"), mark("attack"))

        // When
        val actual = creature.after(DndEvent.OncePerTurnUsed(HERO, mark("attack"))).usedThisTurn

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a turn mark is any name that is not blank`() {
        // Given
        val names = listOf("attack", "x", "", " ")
        val expected = listOf("attack", "x", null, null)

        // When
        val actual = names.map { Actor.TurnMark.parse(it)?.toString() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asking outright for a blank turn mark fails`() {
        // Given
        val expected = "A turn mark has a name"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Actor.TurnMark.of(" ") }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature keeps its marks as they were given`() {
        // Given
        val marks = mutableListOf(mark("attack"))
        val creature = hero(usedThisTurn = marks)
        val expected = listOf(mark("attack"))

        // When
        val actual = creature.usedThisTurn.also { marks += mark("magic") }

        // Then
        assertEquals(expected, actual)
    }
}
