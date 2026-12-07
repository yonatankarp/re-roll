package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.system.ROADSIDE_FIGHT
import com.yonatankarp.reroll.dnd.system.SRD_WIZARD
import com.yonatankarp.reroll.dnd.system.aRunAs
import kotlin.test.Test
import kotlin.test.assertEquals

// Aiming an area: Corin Vale casting Sleep at the roadside. Whom each square catches is told as the rules word it, by
// the creatures' ids, until the rules hold whom it catches.

class AreaChoicesTest {
    @Test
    fun `each square is named as on the map before whom the area catches there and turning back comes last`() {
        // Given
        val (playing, turn) = atThePlayersFirstTurn(aRunAs(SRD_WIZARD), ROADSIDE_FIGHT, "replay-0")
        val expected = listOf(
            "8,5" to "I6: catches roadside:goblin-warrior-1 and roadside:goblin-warrior-2",
            "back" to "Choose something else",
        )

        // When
        val actual = playing.after(turn, "spell:srd52:spell/sleep|aim").second.labels().let { listOf(it.first(), it.last()) }

        // Then
        assertEquals(expected, actual)
    }
}
