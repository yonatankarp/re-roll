package com.yonatankarp.reroll.dnd.system

import kotlin.test.Test
import kotlin.test.assertEquals

// The shipped fights played to their end by the script for the player and the rules' policy for every monster, as
// PolicyRoadsideReplays and PolicyRearguardReplays log them: the answers and what came of them.

/** [replay] played with the monsters on the rules' policy, its answers and moves written into the log. */
private fun played(replay: Replay): List<String> = replayed(replay, Playing.MonstersByPolicy)

class PolicyFightReplayTest {
    @Test
    fun `the goblins of the roadside fight on normal shoot the fighter until they fall`() {
        // Given
        val expected = FIGHTER_ROADSIDE_BY_POLICY_ON_NORMAL.log.toList()

        // When
        val actual = played(FIGHTER_ROADSIDE_BY_POLICY_ON_NORMAL)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the roadside fight on hard plays by the policy`() {
        // Given
        val expected = FIGHTER_ROADSIDE_BY_POLICY_ON_HARD.log.toList()

        // When
        val actual = played(FIGHTER_ROADSIDE_BY_POLICY_ON_HARD)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the roadside fight on story with the cleric plays by the policy`() {
        // Given
        val expected = CLERIC_ROADSIDE_BY_POLICY_ON_STORY.log.toList()

        // When
        val actual = played(CLERIC_ROADSIDE_BY_POLICY_ON_STORY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rearguard's chief walks up to the fighter on normal and slashes at it`() {
        // Given
        val expected = FIGHTER_REARGUARD_BY_POLICY_ON_NORMAL.log.toList()

        // When
        val actual = played(FIGHTER_REARGUARD_BY_POLICY_ON_NORMAL)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rearguard fight on story with the fighter plays by the policy`() {
        // Given
        val expected = FIGHTER_REARGUARD_BY_POLICY_ON_STORY.log.toList()

        // When
        val actual = played(FIGHTER_REARGUARD_BY_POLICY_ON_STORY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rearguard fight on hard with the cleric plays by the policy`() {
        // Given
        val expected = CLERIC_REARGUARD_BY_POLICY_ON_HARD.log.toList()

        // When
        val actual = played(CLERIC_REARGUARD_BY_POLICY_ON_HARD)

        // Then
        assertEquals(expected, actual)
    }
}
