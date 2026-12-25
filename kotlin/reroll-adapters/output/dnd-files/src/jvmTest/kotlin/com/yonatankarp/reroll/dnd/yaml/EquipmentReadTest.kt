package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment
import com.yonatankarp.reroll.dnd.system.SrdItems
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// The SRD's items as the rules are tested on them, compared with what is read of its files, and a bow that prints no
// range.
class EquipmentReadTest {
    @Test
    fun `every weapon the srd ships is the weapon the rules are tested with`() {
        // Given
        val expected = SrdEquipment.weapons.mapValues { (_, weapon) -> weapon.seen() }

        // When
        val actual = expected.keys.associateWith { name ->
            shipped<EquipmentEntry>("srd52:item/$name").gear.wielded()?.seen()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon that fires ammunition and prints no range fires 80 feet with no long range`() {
        // Given
        val expected = 80 to null

        // When
        val bow = readOf<EquipmentEntry>(
            "equipment/e.yaml", "a:item/x",
            "{ id: 'a:item/x', name: X, type: weapon, category: martial, mastery: slow, damage: { dice: 1d8, type: piercing }, properties: [ammunition, heavy, twoHanded] }",
        ).gear.wielded()?.seen()?.oneHanded
        val actual = bow?.range to bow?.normalRange

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every armour the srd ships is the armour the rules are tested with`() {
        // Given
        val expected = mapOf(
            "chain-mail" to SrdEquipment.chainMail, "leather-armor" to SrdEquipment.leatherArmor,
            "scale-mail" to SrdEquipment.scaleMail, "breastplate" to SrdEquipment.breastplate,
            "chain-shirt" to SrdEquipment.chainShirt, "half-plate-armor" to SrdEquipment.halfPlateArmor,
            "hide-armor" to SrdEquipment.hideArmor, "padded-armor" to SrdEquipment.paddedArmor,
            "plate-armor" to SrdEquipment.plateArmor, "ring-mail" to SrdEquipment.ringMail,
            "splint-armor" to SrdEquipment.splintArmor, "studded-leather-armor" to SrdEquipment.studdedLeatherArmor,
        ).mapValues { (_, armor) -> armor.seen() }

        // When
        val actual = expected.keys.associateWith { name -> shipped<EquipmentEntry>("srd52:item/$name").gear.worn()?.seen() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shield adds the bonus the rules are tested with`() {
        // Given
        val expected = SrdEquipment.shield.bonus

        // When
        val actual = shipped<EquipmentEntry>("srd52:item/shield").gear.held()?.bonus

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every item a merchant sees in the rules tests has the name and cost the srd ships`() {
        // Given
        val expected = SrdItems.catalogue.map { (id, item) -> Triple(id, item.name, item.cost) }

        // When
        val actual = SrdItems.catalogue.keys.map { id ->
            val item = shipped<EquipmentEntry>(id.toString()).item
            Triple(id, item.name, item.cost)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a potion of healing heals as the rules are tested with`() {
        // Given
        val expected = SrdItems.potionHealing.doubledAverage(ACreature)

        // When
        val actual = shipped<EquipmentEntry>("srd52:item/potion-of-healing").item.healing?.doubledAverage(ACreature)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item without a price has no cost`() {
        // Given
        val expected: Coins? = null

        // When
        val actual = shipped<EquipmentEntry>("srd52:item/ring-of-protection").item.cost

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ring of protection needs attunement and adds one to armor class and saves`() {
        // Given
        val expected = Pair(true, listOf(Item.Bonus(Item.Bonus.To.ArmorClass, 1), Item.Bonus(Item.Bonus.To.SavingThrows, 1)))

        // When
        val actual = shipped<EquipmentEntry>("srd52:item/ring-of-protection").item.let { it.attunement to it.bonuses }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic item with no attunement key needs none, and one that says it does needs it`() {
        // Given
        val expected = listOf(false, true)

        // When
        val actual = listOf("", ", attunement: true").map { attunement ->
            readOf<EquipmentEntry>(
                "equipment/e.yaml", "a:item/x", "{ id: 'a:item/x', name: X, type: magicItem, category: ring, rarity: rare, text: Shines.$attunement }",
            ).item.attunement
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item that says it needs no attunement needs none and adds nothing`() {
        // Given
        val expected = Pair(false, emptyList<Item.Bonus>())

        // When
        val actual = shipped<EquipmentEntry>("srd52:item/potion-of-healing").item.let { it.attunement to it.bonuses }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gear that is no armour weapon or shield is not worn or wielded`() {
        // Given
        val expected: EquipmentEntry.Gear? = null

        // When
        val actual = shipped<EquipmentEntry>("srd52:item/thieves-tools").gear

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon made from a plain one or giving bonuses is a magic weapon, its plain one untold, and a plain weapon is not`() {
        // Given
        val longsword = "type: weapon, category: martial, mastery: sap, damage: { dice: 1d8, type: slashing }"
        val rows = mapOf(
            "a plain weapon" to ("" to Pair(false, emptyList<NotPlayedYet>())),
            "one made from a plain one" to (", baseWeapon: 'a:item/longsword'" to Pair(true, emptyList())),
            "one giving bonuses" to (", bonuses: [{ to: attack, amount: 1 }]" to Pair(true, listOf(NotPlayedYet("bonuses", "bonuses")))),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.mapValues { (_, row) ->
            val read = readOf<EquipmentEntry>("equipment/e.yaml", "a:item/x", "{ id: 'a:item/x', name: X, $longsword${row.first} }")
            Pair(read.gear.wielded()?.magical, read.notPlayed)
        }

        // Then
        assertEquals(expected, actual)
    }
}
