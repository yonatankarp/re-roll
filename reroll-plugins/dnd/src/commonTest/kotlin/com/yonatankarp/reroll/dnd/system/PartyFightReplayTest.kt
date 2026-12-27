package com.yonatankarp.reroll.dnd.system

import kotlin.test.Test
import kotlin.test.assertEquals

// The shipped fights played to their end with everyone on the rules' policy, the fighter player too, as a bot plays it,
// as PartyRoadsideReplays and PartyRearguardReplays log them: the answers and what came of them.

/** [replay] played with everyone on the rules' policy, its answers and moves written into the log. */
private fun played(replay: Replay): List<String> = replayed(replay, Playing.EveryoneByPolicy)

class PartyFightReplayTest {
    @Test
    fun `the fighter closes in on the roadside goblins on normal and cuts them down`() {
        // Given
        val expected = FIGHTER_ROADSIDE_ALL_BY_POLICY_ON_NORMAL.log.toList()

        // When
        val actual = played(FIGHTER_ROADSIDE_ALL_BY_POLICY_ON_NORMAL)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the roadside fight on hard plays with everyone on the policy`() {
        // Given
        val expected = FIGHTER_ROADSIDE_ALL_BY_POLICY_ON_HARD.log.toList()

        // When
        val actual = played(FIGHTER_ROADSIDE_ALL_BY_POLICY_ON_HARD)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the roadside fight on story plays with everyone on the policy`() {
        // Given
        val expected = FIGHTER_ROADSIDE_ALL_BY_POLICY_ON_STORY.log.toList()

        // When
        val actual = played(FIGHTER_ROADSIDE_ALL_BY_POLICY_ON_STORY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rearguard fight on normal plays with everyone on the policy`() {
        // Given
        val expected = FIGHTER_REARGUARD_ALL_BY_POLICY_ON_NORMAL.log.toList()

        // When
        val actual = played(FIGHTER_REARGUARD_ALL_BY_POLICY_ON_NORMAL)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rearguard fight on story plays with everyone on the policy`() {
        // Given
        val expected = FIGHTER_REARGUARD_ALL_BY_POLICY_ON_STORY.log.toList()

        // When
        val actual = played(FIGHTER_REARGUARD_ALL_BY_POLICY_ON_STORY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rearguard fight on hard plays with everyone on the policy`() {
        // Given
        val expected = FIGHTER_REARGUARD_ALL_BY_POLICY_ON_HARD.log.toList()

        // When
        val actual = played(FIGHTER_REARGUARD_ALL_BY_POLICY_ON_HARD)

        // Then
        assertEquals(expected, actual)
    }
}
