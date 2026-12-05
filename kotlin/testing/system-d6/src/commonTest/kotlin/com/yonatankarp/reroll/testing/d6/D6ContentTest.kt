package com.yonatankarp.reroll.testing.d6

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.system.Encounter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private fun id(text: String) = requireNotNull(ContentId.parse(text))

class D6ContentTest {
    // EncounterSchema in tests/fixtures/system-d6/index.ts: foes is min(1).
    @Test
    fun anEncounterNeedsAFoe() {
        assertFailsWith<IllegalArgumentException> { D6Encounter(Encounter.Id("roadside"), emptyList()) }
    }

    @Test
    fun anEncounterKeepsItsFoesWhenTheCallersListChanges() {
        val foes = mutableListOf(id("a:foe/x"))
        val encounter = D6Encounter(Encounter.Id("roadside"), foes)
        foes.clear()
        assertEquals(listOf(id("a:foe/x")), encounter.foes)
    }

    // The fixture's schemas: gainLuck's amount and hasLuck's atLeast are both min(1).
    @Test
    fun luckIsCountedFromOne() {
        for (amount in listOf(0, -1)) {
            assertFailsWith<IllegalArgumentException>("gain $amount") { GainLuck(amount) }
            assertFailsWith<IllegalArgumentException>("at least $amount") { HasLuck(amount) }
        }
    }
}
