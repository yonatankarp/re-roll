package com.yonatankarp.reroll.dnd.system

import kotlin.test.Test
import kotlin.test.assertEquals

// The shipped fights each replay plays begin weighed at the share of the party's damage the replay was recorded at: the
// fighter's and the cleric's runs on the roadside and at the rearguard, at each difficulty, all of them lowered.

private val REPLAYS = listOf(
    ROADSIDE_ON_NORMAL, REARGUARD_ON_NORMAL, ROADSIDE_ON_STORY, REARGUARD_ON_HARD,
    FIGHTER_ROADSIDE_ON_NORMAL, FIGHTER_REARGUARD_ON_NORMAL, FIGHTER_ROADSIDE_ON_STORY, FIGHTER_REARGUARD_ON_HARD,
    FIGHTER_REARGUARD_BY_POLICY_ON_NORMAL, CLERIC_REARGUARD_BY_POLICY_ON_HARD, FIGHTER_REARGUARD_BY_POLICY_ON_STORY,
    FIGHTER_ROADSIDE_BY_POLICY_ON_NORMAL, CLERIC_ROADSIDE_BY_POLICY_ON_STORY, FIGHTER_ROADSIDE_BY_POLICY_ON_HARD,
)

class ReplayShareTest {
    @Test
    fun `each shipped fight begins at the share its replay was recorded at`() {
        // Given
        val expected = REPLAYS.map { it.share }

        // When
        val actual = REPLAYS.map { aFightBegun(it).combat?.partyShare?.fraction }

        // Then
        assertEquals(expected, actual)
    }
}
