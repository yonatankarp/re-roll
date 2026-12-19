package com.yonatankarp.reroll.dnd.system

import kotlin.test.Test
import kotlin.test.assertEquals

// The shipped fights each replay plays begin weighed at a share of the party's damage: the cleric's at the share its
// replay was recorded at, the fighter's at a sixth more (47 in 40), as its Savage Attacker now weighs its threat at the
// higher of two rolls; the replays play on from the share recorded. The fighter's and the cleric's runs on the roadside
// and at the rearguard, at each difficulty, all of them lowered.

private val REPLAYS = listOf(
    ROADSIDE_ON_NORMAL, REARGUARD_ON_NORMAL, ROADSIDE_ON_STORY, REARGUARD_ON_HARD,
    FIGHTER_ROADSIDE_ON_NORMAL, FIGHTER_REARGUARD_ON_NORMAL, FIGHTER_ROADSIDE_ON_STORY, FIGHTER_REARGUARD_ON_HARD,
    FIGHTER_REARGUARD_BY_POLICY_ON_NORMAL, CLERIC_REARGUARD_BY_POLICY_ON_HARD, FIGHTER_REARGUARD_BY_POLICY_ON_STORY,
    FIGHTER_ROADSIDE_BY_POLICY_ON_NORMAL, CLERIC_ROADSIDE_BY_POLICY_ON_STORY, FIGHTER_ROADSIDE_BY_POLICY_ON_HARD,
)

class ReplayShareTest {
    @Test
    fun `each shipped fight begins at the share its replay was recorded at, the fighter's weighed with savage attacker`() {
        // Given
        val expected = listOf(
            0.6222222222222223, 0.49777777777777776, 0.15555555555555556, 0.6222222222222221, 0.705, 0.5640000000000001,
            0.17625, 0.705, 0.5640000000000001, 0.6222222222222221, 0.14100000000000001, 0.705, 0.15555555555555556, 0.88125,
        )

        // When
        val actual = REPLAYS.map { aFightBegun(it).combat?.partyShare?.fraction }

        // Then
        assertEquals(expected, actual)
    }
}
