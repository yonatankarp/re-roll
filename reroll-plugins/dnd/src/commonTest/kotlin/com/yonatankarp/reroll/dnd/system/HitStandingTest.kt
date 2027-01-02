package com.yonatankarp.reroll.dnd.system

import kotlin.test.Test
import kotlin.test.assertEquals

// What a saved log may have stacked of a goliath's hit (HitRiderFixture): the hit ridden only by features its attacker
// uses on a hit, so a saved log naming one the goliath does not have is refused as it is taken up.

class HitStandingTest {
    @Test
    fun `a hit ridden by fire's burn stands for a goliath with it`() {
        // Given
        val fight = theGoliathBeside(aGoliath(FIRE))
        val expected = true

        // When
        val actual = RIDER_RULES.stands(aLongswordHit(riding = listOf(FIRES_BURN)), fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit ridden by frost's chill does not stand for a goliath with fire's burn alone`() {
        // Given
        val fight = theGoliathBeside(aGoliath(FIRE))
        val expected = false

        // When
        val actual = RIDER_RULES.stands(aLongswordHit(riding = listOf(FIRES_BURN, FROSTS_CHILL)), fight)

        // Then
        assertEquals(expected, actual)
    }
}
