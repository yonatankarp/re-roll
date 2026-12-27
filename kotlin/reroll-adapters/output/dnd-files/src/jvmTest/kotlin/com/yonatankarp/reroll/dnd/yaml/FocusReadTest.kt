package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// What stands in for a spell's Material components that have no cost: an item that is a Spellcasting Focus of a kind,
// gear or a tool, and gear that is a Component Pouch; and the kind of focus a casting class casts with.
class FocusReadTest {
    @Test
    fun `the srd's holy symbol, crystal, sprig of mistletoe and musical instrument are each a focus of their kind`() {
        // Given
        val rows = listOf("holy-symbol", "crystal", "sprig-of-mistletoe", "musical-instrument", "rope")
        val expected = listOf(Item.Focus.Holy, Item.Focus.Arcane, Item.Focus.Druidic, Item.Focus.Instrument, null)

        // When
        val actual = rows.map { shipped<EquipmentEntry>("srd52:item/$it").item.focus }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd's component pouch is one and its plain pouch is not, neither told`() {
        // Given
        val expected = listOf(true to emptyList<NotPlayedYet>(), false to emptyList())

        // When
        val actual = listOf("component-pouch", "pouch").map { shipped<EquipmentEntry>("srd52:item/$it") }
            .map { it.item.componentPouch to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric casts with a holy symbol, the wizard with an arcane focus, the fighter with none`() {
        // Given
        val expected = listOf(CLERIC.focus, WIZARD.focus, FIGHTER.focus)

        // When
        val actual = listOf("cleric", "wizard", "fighter").map { shipped<ClassEntry>("srd52:class/$it").focus }

        // Then
        assertEquals(expected, actual)
    }
}
