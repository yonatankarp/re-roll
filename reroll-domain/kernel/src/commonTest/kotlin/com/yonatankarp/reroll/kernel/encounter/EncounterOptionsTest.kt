package com.yonatankarp.reroll.kernel.encounter

import kotlin.test.Test
import kotlin.test.assertEquals

class EncounterOptionsTest {
    // A stand-off is only ever won where the party can flee, whatever a defeat does: six of the eight ways to fill
    // the three in. The other two can't be built. Null is one that can.
    @Test
    fun `a stand off is only won where there is a way out`() {
        // Given
        val refused = "A stand-off can only be won where there is a way out"
        val expected = mapOf(
            Triple(false, false, false) to null,
            Triple(false, false, true) to null,
            Triple(false, true, false) to refused,
            Triple(false, true, true) to refused,
            Triple(true, false, false) to null,
            Triple(true, false, true) to null,
            Triple(true, true, false) to null,
            Triple(true, true, true) to null,
        )

        // When
        val actual = expected.keys.associateWith { (canFlee, standOffWins, defeatContinues) ->
            try {
                Encounter.Options(canFlee, standOffWins, defeatContinues)
                null
            } catch (refusal: IllegalArgumentException) {
                refusal.message
            }
        }

        // Then
        assertEquals(expected, actual)
    }
}
