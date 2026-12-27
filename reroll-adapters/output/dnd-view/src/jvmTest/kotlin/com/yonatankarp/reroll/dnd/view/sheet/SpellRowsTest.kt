package com.yonatankarp.reroll.dnd.view.sheet

import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.choice.corinAtTheRoadside
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The wizard's spells on its sheet, each in a line: Magic Missile's darts by the damage each deals, and Shield,
// which raises its caster's Armor Class and rolls nothing, by nothing. Corin Vale at the roadside.

/** What the row of the spell named [spell] says in a line on the hero's sheet's Spells. */
private fun spellLine(spell: String): String = THE_VIEW.party(corinAtTheRoadside())
    .first { it.actor == ActorId.PLAYER }.sections.first { it.title == "Spells" }.rows.first { it.label.startsWith(spell) }.value

class SpellRowsTest {
    @Test
    fun `magic missile's row gives a dart's damage`() {
        // Given
        val expected = "1d4+1 force"

        // When
        val actual = spellLine("Magic Missile")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shield's row gives nothing, as it rolls nothing`() {
        // Given
        val expected = ""

        // When
        val actual = spellLine("Shield")

        // Then
        assertEquals(expected, actual)
    }
}
