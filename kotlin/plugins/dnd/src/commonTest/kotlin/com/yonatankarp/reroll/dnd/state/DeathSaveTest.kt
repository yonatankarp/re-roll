package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.dice.face
import kotlin.test.Test
import kotlin.test.assertEquals

class DeathSaveTest {
    @Test
    fun `a death save totalling 10 succeeds`() {
        // Given
        val creature = aDyingHero()
        val expected = aDyingHero(successes = 1)

        // When
        val actual = creature.after(DndEvent.DeathSaveRolled(HERO, face(10), 10))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death save counts its total with what is added`() {
        // Given
        val creature = aDyingHero()
        val expected = aDyingHero(successes = 1)

        // When
        val actual = creature.after(DndEvent.DeathSaveRolled(HERO, face(2), 12))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death save whose total falls short fails whatever the roll`() {
        // Given
        val creature = aDyingHero()
        val expected = aDyingHero(failures = 1)

        // When
        val actual = creature.after(DndEvent.DeathSaveRolled(HERO, face(12), 9))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a third success makes a dying creature stable`() {
        // Given
        val creature = aDyingHero(successes = 2, failures = 1)
        val expected = aStableHero(failures = 1)

        // When
        val actual = creature.after(DndEvent.DeathSaveRolled(HERO, face(15), 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll of 1 fails twice whatever the total`() {
        // Given
        val creature = aDyingHero(successes = 1)
        val expected = aDyingHero(successes = 1, failures = 2)

        // When
        val actual = creature.after(DndEvent.DeathSaveRolled(HERO, face(1), 25))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `failures from death saves stop at three`() {
        // Given
        val creature = aDyingHero(failures = 2)
        val expected = aHeroDeadOfFailures()

        // When
        val actual = creature.after(DndEvent.DeathSaveRolled(HERO, face(1), 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `successes stop at three`() {
        // Given
        val creature = aStableHero()
        val expected = aStableHero()

        // When
        val actual = creature.after(DndEvent.DeathSaveRolled(HERO, face(15), 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll of 20 brings a dying creature back at 1 hit point and clears its death saves`() {
        // Given
        val creature = aDyingHero(successes = 2, failures = 2)
        val expected = hero(hp = 1)

        // When
        val actual = creature.after(DndEvent.DeathSaveRolled(HERO, face(20), 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll of 20 above 0 hit points sets them to 1`() {
        // Given
        val creature = hero(hp = 5)
        val expected = hero(hp = 1)

        // When
        val actual = creature.after(DndEvent.DeathSaveRolled(HERO, face(20), 20))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll of 20 brings back a creature dead of three failures`() {
        // Given
        val creature = aHeroDeadOfFailures(successes = 1)
        val expected = hero(hp = 1)

        // When
        val actual = creature.after(DndEvent.DeathSaveRolled(HERO, face(20), 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death save still counts for a dying enemy`() {
        // Given
        val creature = foe(hp = 0)
        val expected = foe(hp = 0, successes = 1)

        // When
        val actual = creature.after(DndEvent.DeathSaveRolled(FOE, face(15), 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll of 20 brings an enemy at 0 back`() {
        // Given
        val creature = foe(hp = 0)
        val expected = foe(hp = 1)

        // When
        val actual = creature.after(DndEvent.DeathSaveRolled(FOE, face(20), 20))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stable creature's failed death save still counts and leaves it stable`() {
        // Given
        val creature = aStableHero()
        val expected = aStableHero(failures = 1)

        // When
        val actual = creature.after(DndEvent.DeathSaveRolled(HERO, face(12), 9))

        // Then
        assertEquals(expected, actual)
    }
}
