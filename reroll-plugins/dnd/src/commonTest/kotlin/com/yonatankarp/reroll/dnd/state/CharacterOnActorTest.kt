package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.roguePregen
import com.yonatankarp.reroll.dnd.difficulty.Difficulty
import com.yonatankarp.reroll.dnd.treasure.Coins
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// The character a creature plays, its Heroic Inspiration and the run's difficulty, as sameness and events see them.

class CharacterOnActorTest {
    @Test
    fun `creatures differing only in the character they play are not the same`() {
        // Given
        val expected = hero()

        // When
        val actual = hero().copy(build = roguePregen(1).built())

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `creatures differing only in heroic inspiration are not the same`() {
        // Given
        val expected = hero()

        // When
        val actual = hero().copy(heroicInspiration = true)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `creatures playing the same character are the same and hash alike`() {
        // Given
        val build = roguePregen(1).built()
        val expected = hero().copy(build = build, heroicInspiration = true).let { it to it.hashCode() }

        // When
        val actual = hero().copy(build = build, heroicInspiration = true).let { it to it.hashCode() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage leaves the character played and heroic inspiration`() {
        // Given
        val build = roguePregen(1).built()
        val expected = hero(hp = 7).copy(build = build, heroicInspiration = true)

        // When
        val actual = hero().copy(build = build, heroicInspiration = true).after(damaged(HERO, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `states differing only in difficulty are not the same`() {
        // Given
        val expected = DndState(listOf(hero()), difficulty = Difficulty.Normal)

        // When
        val actual = DndState(listOf(hero()), difficulty = Difficulty.Hard)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `an event about a creature keeps the difficulty`() {
        // Given
        val expected = Difficulty.Story

        // When
        val actual = DndState(listOf(hero()), difficulty = Difficulty.Story).after(damaged(HERO, 3)).difficulty

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `paying gold keeps the difficulty`() {
        // Given
        val expected = Difficulty.Hard

        // When
        val actual =
            DndState(listOf(hero()), Coins.of(500), Difficulty.Hard).after(DndEvent.GoldSpent(Coins.of(100))).difficulty

        // Then
        assertEquals(expected, actual)
    }
}
