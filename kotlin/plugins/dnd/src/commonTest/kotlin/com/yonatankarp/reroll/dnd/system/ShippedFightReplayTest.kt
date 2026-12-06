package com.yonatankarp.reroll.dnd.system

import kotlin.test.Test
import kotlin.test.assertEquals

// The shipped fights played to their end by the script of ShippedFightReplays, with the cleric, the fighter and the
// rogue pregens.

/** [replay] played with everyone answering by the script, and what happened written as the log writes it. */
private fun played(replay: Replay): List<String> = replayed(replay, monstersByPolicy = false)

class ShippedFightReplayTest {
    @Test
    fun `the roadside fight on normal plays as it always has until the cleric is downed`() {
        // Given
        val expected = ROADSIDE_ON_NORMAL.log.toList()

        // When
        val actual = played(ROADSIDE_ON_NORMAL)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rearguard on normal plays as it always has until the cleric wins`() {
        // Given
        val expected = REARGUARD_ON_NORMAL.log.toList()

        // When
        val actual = played(REARGUARD_ON_NORMAL)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the roadside fight on story plays as it always has`() {
        // Given
        val expected = ROADSIDE_ON_STORY.log.toList()

        // When
        val actual = played(ROADSIDE_ON_STORY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rearguard on hard plays as it always has`() {
        // Given
        val expected = REARGUARD_ON_HARD.log.toList()

        // When
        val actual = played(REARGUARD_ON_HARD)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the roadside fight on normal plays as it always has with the fighter`() {
        // Given
        val expected = FIGHTER_ROADSIDE_ON_NORMAL.log.toList()

        // When
        val actual = played(FIGHTER_ROADSIDE_ON_NORMAL)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rearguard on normal plays as it always has with the fighter`() {
        // Given
        val expected = FIGHTER_REARGUARD_ON_NORMAL.log.toList()

        // When
        val actual = played(FIGHTER_REARGUARD_ON_NORMAL)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the roadside fight on story plays as it always has with the fighter`() {
        // Given
        val expected = FIGHTER_ROADSIDE_ON_STORY.log.toList()

        // When
        val actual = played(FIGHTER_ROADSIDE_ON_STORY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rearguard on hard plays as it always has with the fighter`() {
        // Given
        val expected = FIGHTER_REARGUARD_ON_HARD.log.toList()

        // When
        val actual = played(FIGHTER_REARGUARD_ON_HARD)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the roadside fight on normal plays as it always has with the rogue`() {
        // Given
        val expected = ROGUE_ROADSIDE_ON_NORMAL.log.toList()

        // When
        val actual = played(ROGUE_ROADSIDE_ON_NORMAL)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rearguard on normal plays as it always has with the rogue`() {
        // Given
        val expected = ROGUE_REARGUARD_ON_NORMAL.log.toList()

        // When
        val actual = played(ROGUE_REARGUARD_ON_NORMAL)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the roadside fight on story plays as it always has with the rogue`() {
        // Given
        val expected = ROGUE_ROADSIDE_ON_STORY.log.toList()

        // When
        val actual = played(ROGUE_ROADSIDE_ON_STORY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rearguard on hard plays as it always has with the rogue`() {
        // Given
        val expected = ROGUE_REARGUARD_ON_HARD.log.toList()

        // When
        val actual = played(ROGUE_REARGUARD_ON_HARD)

        // Then
        assertEquals(expected, actual)
    }
}
