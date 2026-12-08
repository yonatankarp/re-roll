package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.system.A_SKILLED_ACOLYTE
import com.yonatankarp.reroll.dnd.system.HALFLING
import com.yonatankarp.reroll.dnd.system.ORC
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// When two builds are the same: alike in the scores they began with, species, background, its increase and each level,
// all of which a build gives back, so it can be made again from what it gives.

private val THE_CLERIC = clericPregen(1).built()

/** The first-level cleric pregen made again, with what the test changes. */
private fun theClericMadeAgain(
    species: Species = THE_CLERIC.species,
    background: Background = THE_CLERIC.background,
    backgroundIncrease: Map<Ability, Int> = THE_CLERIC.backgroundIncrease,
) = CharacterBuild.of(THE_CLERIC.base, species, background, backgroundIncrease, THE_CLERIC.levels).built()

class BuildSamenessTest {
    @Test
    fun `a build made again from what it gives back is the same build`() {
        // Given
        val expected = clericPregen(3, domain = LIFE_DOMAIN).built()

        // When
        val actual = CharacterBuild.of(
            expected.base, expected.species, expected.background, expected.backgroundIncrease, expected.levels,
        ).built()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric pregen made twice is the same build`() {
        // Given
        val expected = clericPregen(2).built()

        // When
        val actual = clericPregen(2).built()

        // Then
        assertEquals(expected, actual)
        assertEquals(expected.hashCode(), actual.hashCode())
    }

    @Test
    fun `clerics apart only in their base wisdom are not the same`() {
        // Given
        val expected = clericPregen(1, wisdom = 15).built()

        // When
        val actual = clericPregen(1, wisdom = 14).built()

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `clerics apart only in their levels are not the same`() {
        // Given
        val expected = clericPregen(1).built()

        // When
        val actual = clericPregen(2).built()

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `clerics apart only in a spell answered are not the same`() {
        // Given
        val expected = clericPregen(1).built()

        // When
        val actual = clericPregen(1, cantrips = emptyList()).built()

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `builds apart only in their background are not the same`() {
        // Given
        val expected = theClericMadeAgain()

        // When
        val actual = theClericMadeAgain(background = A_SKILLED_ACOLYTE)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `builds apart only in the background's increase are not the same`() {
        // Given
        val expected = theClericMadeAgain()

        // When
        val actual = theClericMadeAgain(backgroundIncrease = emptyMap())

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `builds apart only in their species are not the same`() {
        // Given
        val expected = theClericMadeAgain(species = HALFLING)

        // When
        val actual = theClericMadeAgain(species = ORC)

        // Then
        assertNotEquals(expected, actual)
    }
}
