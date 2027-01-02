package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A charged magic item as read, a wand made up as the SRD's Wand of Magic Missiles is written: seven charges regaining
// 1d6 + 1 at dawn, a level 1 Magic Missile cast for one, up to three, and its last charge destroying it. Its spell is
// told as a scroll's is. Anything else about charges is told, and the item plays with none.

private const val FILE = "equipment/e.yaml"

private const val SEVEN_CHARGES = "resources: [{ id: charges, max: 7, recharge: [{ on: dawn, amount: 1, roll: 1d6 }] }]"

private const val ITS_MISSILE = "casts: [{ spell: 'srd52:spell/magic-missile', charges: 1, level: 1, upTo: 3 }]"

private fun aWandWith(keys: String) =
    "{ id: 'a:item/humming-wand', name: Humming Wand, type: magicItem, category: wand, rarity: uncommon, text: Hums., $keys }"

private fun aWand(keys: String): EquipmentEntry = readOf(FILE, "a:item/humming-wand", aWandWith(keys))

private val THE_SPELL_TOLD = NotPlayedYet("casts.0.spell", "spell")

class ChargedItemReadTest {
    @Test
    fun `the wand holds seven charges and magic missile, its spell told as a scroll's`() {
        // Given
        val expected = Triple(7, ContentId.parse("srd52:spell/magic-missile"), listOf(THE_SPELL_TOLD))

        // When
        val wand = aWand("$SEVEN_CHARGES, $ITS_MISSILE, lastCharge: destroyed")
        val actual = Triple(wand.item.charges?.most, wand.spell, wand.notPlayed)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its last charge destroying it is read, and none written does nothing`() {
        // Given
        val expected = listOf("Destroys", "Nothing")

        // When
        val actual = listOf("$SEVEN_CHARGES, $ITS_MISSILE, lastCharge: destroyed", "$SEVEN_CHARGES, $ITS_MISSILE")
            .map { aWand(it).item.charges?.lastCharge?.name }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what the wand regains at dawn rolls its die and adds its amount`() {
        // Given
        val expected = 9

        // When
        val actual = aWand("$SEVEN_CHARGES, $ITS_MISSILE").item.charges?.regained?.doubledAverage(ACreature)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `charges a potion holds beside its healing are told, and it holds none`() {
        // Given
        val expected = null to listOf(NotPlayedYet("resources", "resources"), NotPlayedYet("casts", "casts"))

        // When
        val potion = aWand("$SEVEN_CHARGES, $ITS_MISSILE, healing: { dice: 2d4 }")
        val actual = potion.item.charges to potion.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `charges that cast nothing are told, and it holds none`() {
        // Given
        val expected = null to listOf(NotPlayedYet("resources", "resources"))

        // When
        val wand = aWand(SEVEN_CHARGES)
        val actual = wand.item.charges to wand.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `charges of another kind are each told, and the wand holds none`() {
        // Given
        val written = listOf(
            "$SEVEN_CHARGES, $ITS_MISSILE, lastCharge: vanishes",
            "$SEVEN_CHARGES, $ITS_MISSILE, lastCharge: { becomes: 'a:item/stick' }",
            "$SEVEN_CHARGES, $ITS_MISSILE, lastChargeTwenty: true",
            "resources: [{ id: charges, max: 7, recharge: [{ on: longRest, amount: 1, roll: 1d6 }] }], $ITS_MISSILE",
            "resources: [{ id: charges, max: 7, recharge: [{ on: dawn, amount: all }] }], $ITS_MISSILE",
            "resources: [{ id: charges, max: { base: 3 }, recharge: [{ on: dawn, amount: 1 }] }], $ITS_MISSILE",
            "resources: [{ id: charges, max: 7, rolled: 1d4, recharge: [{ on: dawn, amount: 1 }] }], $ITS_MISSILE",
            "$SEVEN_CHARGES, casts: [{ spell: 'srd52:spell/magic-missile', charges: 2 }]",
            "$SEVEN_CHARGES, casts: [{ spell: 'srd52:spell/magic-missile', level: 2 }]",
            "$SEVEN_CHARGES, casts: [{ spell: 'srd52:spell/magic-missile', dc: 13 }]",
            "$SEVEN_CHARGES, $ITS_MISSILE, granted: [{ spell: 'srd52:spell/light' }]",
        )
        val expected = written.map { null to true }

        // When
        val actual = written.map { keys -> aWand(keys).let { it.item.charges to it.notPlayed.isNotEmpty() } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `charges written in a shape the wand does not read are told, and it still loads holding none`() {
        // Given
        val written = listOf(
            "$SEVEN_CHARGES, casts: [{ spell: Humming Bolt }]",
            "$SEVEN_CHARGES, casts: [{ spell: 'srd52:spell/magic-missile', edges: 2 }]",
            "resources: [{ id: charges, max: 7, recharge: [] }], $ITS_MISSILE",
            "resources: [{ id: charges, max: 7, recharge: [{ on: dawn, amount: 1, roll: a handful }] }], $ITS_MISSILE",
        )
        val expected = listOf(
            NotPlayedYet("casts.0.spell", "spell"),
            NotPlayedYet("casts.0.edges", "edges"),
            NotPlayedYet("resources.0.recharge", "recharge"),
            NotPlayedYet("resources.0.recharge.0.roll", "roll"),
        ).map { null to listOf(it) }

        // When
        val actual = written.map { keys -> aWand(keys).let { it.item.charges to it.notPlayed } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `charges written wrong are refused with the wand`() {
        // Given
        val written = listOf(
            "resources: [{ id: charges, max: -1, recharge: [{ on: dawn, amount: 1 }] }], $ITS_MISSILE" to "resources.0.max",
            "resources: { id: charges, max: 7, recharge: [{ on: dawn, amount: 1 }] }, $ITS_MISSILE" to "resources",
            "resources: [charges], $ITS_MISSILE" to "resources.0",
            "resources: [{ id: charges, maxx: 7, recharge: [{ on: dawn, amount: 1 }] }], $ITS_MISSILE" to "resources.0",
            "$SEVEN_CHARGES, casts: [{ spell: 3 }]" to "casts.0.spell",
            "$SEVEN_CHARGES, casts: [{ spell: 'srd52:spell/magic-missile', chargez: 1 }]" to "casts.0",
            "resources: [{ id: charges, max: 7, recharge: [{ on: dawn, amount: 1, roll: 6 }] }], $ITS_MISSILE" to "resources.0.recharge.0.roll",
        )
        val expected = written.map { true }

        // When
        val actual = written.map { (keys, place) -> toldOf(FILE, aWandWith(keys)).any { "$place:" in it } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a flaw outside the charges still refuses a wand whose charges are told`() {
        // Given
        val expected = true

        // When
        val actual = toldOf(FILE, aWandWith("$SEVEN_CHARGES, casts: [{ spell: Humming Bolt }], attunement: perhaps")).any { "attunement:" in it }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wand of two pools is told, and holds none`() {
        // Given
        val expected = null to listOf(NotPlayedYet("resources", "resources"))

        // When
        val wand = aWand(
            "resources: [{ id: a, max: 7, recharge: [{ on: dawn, amount: 1 }] }, { id: b, max: 3, recharge: [{ on: dawn, amount: 1 }] }], " +
                ITS_MISSILE,
        )
        val actual = wand.item.charges to wand.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wand regaining no charges at dawn is told, and holds none`() {
        // Given
        val expected = null to true

        // When
        val wand = aWand("resources: [{ id: charges, max: 7, recharge: [{ on: dawn, amount: 0 }] }], $ITS_MISSILE")
        val actual = wand.item.charges to wand.notPlayed.isNotEmpty()

        // Then
        assertEquals(expected, actual)
    }
}
