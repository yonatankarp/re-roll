package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.play.Session
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// The live game's sheets and turn order are both shown from one state, so the bar, which reads the hero's sheet, and
// the turn order tell the same hit points however hurt the party is.
class FightHitPointsTest {
    /** Each ally's hit points as its sheet shows them, by name, and as the turn order does, written the sheet's way. */
    private fun Session.bothWays(): Pair<Map<String, String>, Map<String, String>> {
        val fight = requireNotNull(combat)
        val turnOrder = fight.fighters.mapNotNull { fighter ->
            fighter.details.firstNotNullOfOrNull { HP_OF.matchEntire(it) }?.let { fighter.name to "${it.groupValues[1]}/${it.groupValues[2]}" }
        }.toMap()
        val sheets = party.filter { it.title in turnOrder }.associate { sheet -> sheet.title to sheet.summary.first { it.label == "HP" }.value }
        return sheets to turnOrder.filterKeys { name -> party.any { it.title == name } }
    }

    @Test
    fun `every sheet in a fight tells the hit points the turn order tells, hurt or not`() {
        // Given
        val inAFight = (bot6.sessions + u8a.sessions).filter { it.combat != null }

        // When
        val told = inAFight.map { it.bothWays() }

        // Then
        assertTrue(told.any { (_, turnOrder) -> turnOrder.values.any { it.substringBefore('/') != it.substringAfter('/') } }, "No ally is ever hurt")
        told.forEach { (sheets, turnOrder) -> assertEquals(turnOrder, sheets) }
    }

    private companion object {
        val HP_OF = Regex("HP (\\d+) of (\\d+)")
    }
}
