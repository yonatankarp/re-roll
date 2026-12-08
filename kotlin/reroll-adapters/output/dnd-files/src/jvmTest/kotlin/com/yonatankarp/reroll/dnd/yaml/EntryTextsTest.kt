package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// What an entry says of itself is the rules text its file prints under `text`: a spell's, a feature's, and that of gear,
// a tool or a magic item. Armour, a shield and a weapon print none, nor does gear left without one or with an empty one.
class EntryTextsTest {
    private val file = "equipment/e.yaml"

    @Test
    fun `a spell says what its file prints of it`() {
        // Given
        val spell: DndEntry = shipped<SpellEntry>("srd52:spell/bless")
        val expected = "You bless up to three creatures within range. Whenever a target makes an attack roll or a " +
            "saving throw before the spell ends, the target adds 1d4 to the attack roll or save. Using a " +
            "Higher-Level Spell Slot. You can target one additional creature for each spell slot level " +
            "above 1."

        // When
        val actual = spell.text

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature says what its file prints of it`() {
        // Given
        val feature: DndEntry = shipped<FeatureEntry>("srd52:feature/second-wind")
        val expected = "As a Bonus Action, regain Hit Points equal to 1d10 plus your Fighter level. You regain one " +
            "use on a Short Rest, and all on a Long Rest."

        // When
        val actual = feature.text

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell's text keeps its curly apostrophes`() {
        // Given
        val spell: DndEntry = shipped<SpellEntry>("srd52:spell/mage-armor")
        val expected = "You touch a willing creature who isn’t wearing armor. Until the spell ends, the target’s base " +
            "AC becomes 13 plus its Dexterity modifier. The spell ends early if the target dons armor."

        // When
        val actual = spell.text

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature's text written over several lines keeps its paragraphs and no last line break`() {
        // Given
        val feature: DndEntry = shipped<FeatureEntry>("srd52:feature/warlock-mask-of-many-faces")
        val expected = "Prerequisite: Level 2+ Warlock\n\nYou can cast Disguise Self without expending a spell slot."

        // When
        val actual = feature.text

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a potion says what its file prints of it`() {
        // Given
        val potion: DndEntry = shipped<EquipmentEntry>("srd52:item/potion-of-healing")
        val expected = "A vial of red liquid. Drinking it takes a Bonus Action and heals 2d4 + 2 Hit Points."

        // When
        val actual = potion.text

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gear says what its file prints of it`() {
        // Given
        val acid: DndEntry = shipped<EquipmentEntry>("srd52:item/acid")
        val expected = "When you take the Attack action, you can replace one of your attacks with throwing a vial of " +
            "Acid. Target one creature or object you can see within 20 feet of yourself. The target must " +
            "succeed on a Dexterity saving throw (DC 8 plus your Dexterity modifier and Proficiency " +
            "Bonus) or take 2d6 Acid damage."

        // When
        val actual = acid.text

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tool says what its file prints of it`() {
        // Given
        val tools: DndEntry = shipped<EquipmentEntry>("srd52:item/thieves-tools")
        val expected = "Used to pick a lock or disarm a trap."

        // When
        val actual = tools.text

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gear its file prints nothing of says nothing`() {
        // Given
        val airship: DndEntry = shipped<EquipmentEntry>("srd52:item/airship")

        // When
        val actual = airship.text

        // Then
        assertNull(actual)
    }

    @Test
    fun `gear whose text is empty says nothing`() {
        // Given
        val gear: DndEntry = readOf<EquipmentEntry>(file, "a:item/x", "{ id: 'a:item/x', name: X, type: gear, text: '' }")

        // When
        val actual = gear.text

        // Then
        assertNull(actual)
    }

    @Test
    fun `gear whose text is a space says that space`() {
        // Given
        val gear: DndEntry = readOf<EquipmentEntry>(file, "a:item/x", "{ id: 'a:item/x', name: X, type: gear, text: ' ' }")
        val expected = " "

        // When
        val actual = gear.text

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `armour a shield and a weapon say nothing`() {
        // Given
        val gear = listOf<DndEntry>(
            shipped<EquipmentEntry>("srd52:item/chain-mail"),
            shipped<EquipmentEntry>("srd52:item/shield"),
            shipped<EquipmentEntry>("srd52:item/longsword"),
        )
        val expected = listOf<String?>(null, null, null)

        // When
        val actual = gear.map { it.text }

        // Then
        assertEquals(expected, actual)
    }
}
