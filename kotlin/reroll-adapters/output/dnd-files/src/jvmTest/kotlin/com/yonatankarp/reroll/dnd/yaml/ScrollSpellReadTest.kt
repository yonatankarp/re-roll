package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A Spell Scroll's spell is read as what reading it casts, and told as not played all the same, since what the rules
// read of it (a spell that makes darts, in a fight) depends on the spell; on a magic item whose spell something else
// casts, a bound spell, its own activation or a potion's healing, the spell is told and not read.
class ScrollSpellReadTest {
    private val file = "equipment/e.yaml"

    private fun aMagicItem(keys: String) =
        "{ id: 'a:item/x', name: X, type: magicItem, category: scroll, rarity: common, text: Crumbles., $keys }"

    @Test
    fun `the shipped scroll of magic missile holds magic missile and tells its spell`() {
        // Given
        val expected = ContentId.parse("srd52:spell/magic-missile") to listOf(NotPlayedYet("spell", "spell"))

        // When
        val actual = shipped<EquipmentEntry>("srd52:item/spell-scroll-magic-missile").let { it.spell to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic item with no spell holds none`() {
        // Given
        val expected: ContentId? = null

        // When
        val actual = shipped<EquipmentEntry>("srd52:item/ring-of-protection").spell

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell bound to the item is told as not played, and the item holds no spell`() {
        // Given
        val expected = null to listOf(NotPlayedYet("boundSpell", "boundSpell"), NotPlayedYet("spell", "spell"))

        // When
        val actual = readOf<EquipmentEntry>(file, "a:item/x", aMagicItem("spell: 'a:spell/y', boundSpell: { as: tattoo }"))
            .let { it.spell to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell beside the item's own activation is told as not played`() {
        // Given
        val expected = null to listOf(NotPlayedYet("activation", "activation"), NotPlayedYet("spell", "spell"))

        // When
        val actual = readOf<EquipmentEntry>(file, "a:item/x", aMagicItem("spell: 'a:spell/y', activation: { cost: [action] }"))
            .let { it.spell to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell beside a potion's healing is told as not played`() {
        // Given
        val expected = null to listOf(NotPlayedYet("spell", "spell"))

        // When
        val actual = readOf<EquipmentEntry>(file, "a:item/x", aMagicItem("spell: 'a:spell/y', healing: { dice: 2d4 }"))
            .let { it.spell to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }
}
