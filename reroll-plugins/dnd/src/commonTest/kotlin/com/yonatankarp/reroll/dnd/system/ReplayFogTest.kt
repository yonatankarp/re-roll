package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.ROAD_PICTURE
import kotlin.test.Test
import kotlin.test.assertEquals

// The shipped fights played to their end with everyone on the rules' policy, as PartyFightReplayTest plays them: how
// many cells of the road's picture the party has seen once the play stops. The fog changes no choice in them.

/** How many cells of the road the party saw in [replay], played with everyone on the policy. */
private fun cellsSeenIn(replay: Replay): Int =
    replayedRun(replay, Playing.EveryoneByPolicy).second.revealed[ROAD_PICTURE.id].orEmpty().size

class ReplayFogTest {
    @Test
    fun `the roadside fight on normal sees 169 cells of the road`() {
        // Given
        val expected = 169

        // When
        val actual = cellsSeenIn(FIGHTER_ROADSIDE_ALL_BY_POLICY_ON_NORMAL)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the roadside fight on hard sees 169 cells of the road`() {
        // Given
        val expected = 169

        // When
        val actual = cellsSeenIn(FIGHTER_ROADSIDE_ALL_BY_POLICY_ON_HARD)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the roadside fight on story sees 169 cells of the road`() {
        // Given
        val expected = 169

        // When
        val actual = cellsSeenIn(FIGHTER_ROADSIDE_ALL_BY_POLICY_ON_STORY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rearguard fight on normal sees 170 cells of the road`() {
        // Given
        val expected = 170

        // When
        val actual = cellsSeenIn(FIGHTER_REARGUARD_ALL_BY_POLICY_ON_NORMAL)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rearguard fight on story sees 170 cells of the road`() {
        // Given
        val expected = 170

        // When
        val actual = cellsSeenIn(FIGHTER_REARGUARD_ALL_BY_POLICY_ON_STORY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rearguard fight on hard sees 170 cells of the road`() {
        // Given
        val expected = 170

        // When
        val actual = cellsSeenIn(FIGHTER_REARGUARD_ALL_BY_POLICY_ON_HARD)

        // Then
        assertEquals(expected, actual)
    }
}
