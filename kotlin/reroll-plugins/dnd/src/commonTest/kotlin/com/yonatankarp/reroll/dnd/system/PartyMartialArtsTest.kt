package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import kotlin.test.Test
import kotlin.test.assertEquals

// A monk companion's Bonus Unarmed Strike, its action spent: taken at the goblin beside it while nothing bars it, and
// never while armour bars it, whatever else is left. The monk companion on 5,5 with a goblin on 5,4.

/** The monk companion carrying the SRD items [carrying], its action spent, beside a goblin. */
private fun aMonkCompanionWith(vararg carrying: String) =
    theCompanionAmong(aCompanion(pregen = SRD_MONK, carrying = items(*carrying), budget = ACTION_SPENT), aGoblin() to Square(5, 4))

class PartyMartialArtsTest {
    @Test
    fun `the monk companion makes its bonus unarmed strike at the goblin`() {
        // Given
        val expected = bonusStrikeAt()

        // When
        val actual = aMonkCompanionWith("dagger").partyAnswer().value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the monk companion in armour never makes the strike`() {
        // Given
        val expected = false

        // When
        val actual = aMonkCompanionWith("dagger", "leather-armor").partyAnswer().value.startsWith("feature:")

        // Then
        assertEquals(expected, actual)
    }
}
