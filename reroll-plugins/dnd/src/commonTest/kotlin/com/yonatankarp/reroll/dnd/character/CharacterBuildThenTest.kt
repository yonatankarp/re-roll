package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.SpellSlots
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// A build going up a level: the same build with one more level taken, refused as a build of that many levels is.
class CharacterBuildThenTest {
    @Test
    fun `a level taken then is the build with that level`() {
        // Given
        val expected = fighterPregen(3).built().derived()

        // When
        val actual = fighterPregen(2).built().then(level(FIGHTER, subclass(CHAMPION))).built().derived()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the level taken then answers what it was answered`() {
        // Given
        val expected = fighterPregen(3).built().features.map { it.id }

        // When
        val actual = fighterPregen(2).built().then(level(FIGHTER, subclass(CHAMPION))).built().features.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level past a class's data is refused`() {
        // Given
        val twoLevels = characterClass("test:class/two-levels", levels = mapOf(Level.of(1) to SpellSlots.None, Level.of(2) to SpellSlots.None))
        val expected = listOf(CharacterBuild.Finding.NoLevelData(twoLevels.id, Level.of(3)))

        // When
        val actual = buildOf(levels = levels(twoLevels, 2)).built().then(level(twoLevels)).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a twenty-first level is refused`() {
        // Given
        val expected = listOf(CharacterBuild.Finding.TooManyLevels(21))

        // When
        val actual = buildOf(levels = levels(FIGHTER, 20)).built().then(level(FIGHTER)).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the same level taken twice gives the same build`() {
        // Given
        val second = fighterPregen(2).built()
        val expected = second.then(level(FIGHTER, subclass(CHAMPION))).built()
        val expectedHash = expected.hashCode()

        // When
        val actual = second.then(level(FIGHTER, subclass(CHAMPION))).built()
        val actualHash = actual.hashCode()

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedHash, actualHash)
    }

    @Test
    fun `a level taken with another answer gives another build`() {
        // Given
        val second = fighterPregen(2).built()
        val expected = second.then(level(FIGHTER, subclass(CHAMPION))).built()

        // When
        val actual = second.then(level(FIGHTER, subclass(A_KEEN_SUBCLASS))).built()

        // Then
        assertNotEquals(expected, actual)
    }
}
