package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

/** A magic item's fields every item of this file shares, after its id and name. */
private const val MAGIC = "type: magicItem, text: T, automation: full"

/** Chain Mail as the SRD writes it, after its id and name and without its price. */
private const val CHAIN_MAIL = "weightLb: 55, type: armor, armorType: heavy, base: 16, addDex: false, strength: 13, " +
    "stealthDisadvantage: true"

/** A save of 13 against 2d6 Acid on one foe within 20 feet, as its file writes it. */
private const val ACID = "{ cost: [action], targeting: { creatures: 1, range: 20, side: enemy }, resolution: { kind: save, " +
    "ability: dex, dc: { base: 13 }, damage: [{ amount: { dice: 2d6 }, type: acid }], onFail: [], onSuccess: [] } }"

/** The same save, written out in full. */
private const val ACID_IN_FULL = "{ cost: [action], targeting: { creatures: 1, range: 20, side: enemy }, resolution: { kind: save, " +
    "ability: dex, dc: { base: 13, add: [] }, damage: [{ amount: { dice: 2d6 }, type: acid }], onSuccessDamage: none, " +
    "onFail: [], onSuccess: [] } }"

/** A Constitution save of 15 a hit asks for, as its file writes it. */
private const val STUN = "{ ability: con, dc: { base: 15 }, onFail: [], onSuccess: [] }"

/** The same save, written out in full. */
private const val STUN_IN_FULL = "{ ability: con, dc: { base: 15, add: [] }, damage: [], onSuccessDamage: none, onFail: [], onSuccess: [] }"

// What of a magic item's magic a version takes, each where the item or the version writes it: its charges' end, who
// may attune to it, its activations, the armour training it spares and the save its hits ask for. Each expected item
// is the version written out in full.
class DerivedItemMagicTest {
    @Test
    fun `armour made from magic armour ends with its last charge as the item does`() {
        // Given
        val mail = "{ id: 'a:item/spent-mail', name: Spent Mail, $MAGIC, category: armor, rarity: rare, lastCharge: destroyed }"
        val expected = writtenOut(
            "a:item/spent-mail--1--chain-mail",
            "{ id: 'a:item/spent-mail--1--chain-mail', name: Spent Mail (Chain Mail), $CHAIN_MAIL, lastCharge: destroyed }",
        ).seen

        // When
        val actual = derived("a:item/spent-mail--1--chain-mail", more = listOf(mail)).seen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `armour made from magic armour is attuned to by those the item names`() {
        // Given
        val mail = "{ id: 'a:item/holy-mail', name: Holy Mail, $MAGIC, category: armor, rarity: rare, attuneBy: { classes: [cleric] } }"
        val expected = writtenOut(
            "a:item/holy-mail--1--chain-mail",
            "{ id: 'a:item/holy-mail--1--chain-mail', name: Holy Mail (Chain Mail), $CHAIN_MAIL, attuneBy: { classes: [cleric] } }",
        ).seen

        // When
        val actual = derived("a:item/holy-mail--1--chain-mail", more = listOf(mail)).seen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `armour made from magic armour worn untrained is worn untrained`() {
        // Given
        val mail = "{ id: 'a:item/elf-mail', name: Elf Mail, $MAGIC, category: armor, rarity: rare, anyTraining: true }"
        val expected = writtenOut(
            "a:item/elf-mail--1--chain-mail",
            "{ id: 'a:item/elf-mail--1--chain-mail', name: Elf Mail (Chain Mail), $CHAIN_MAIL, anyTraining: true }",
        ).seen

        // When
        val actual = derived("a:item/elf-mail--1--chain-mail", more = listOf(mail)).seen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a version with a rarity of its own adds its activations to the item's`() {
        // Given
        val charm = "{ id: 'a:item/flash-charm', name: Flash Charm, $MAGIC, category: wondrousItem, rarity: varies, " +
            "variants: [{ rarity: rare, activations: [{ name: Flash, activation: $ACID }] }] }"
        val expected = writtenOut(
            "a:item/flash-charm--1",
            "{ id: 'a:item/flash-charm--1', name: Flash Charm (Rare), type: magicItem, category: wondrousItem, rarity: rare, " +
                "attunement: false, text: T, automation: full, activations: [{ name: Flash, activation: $ACID_IN_FULL }] }",
        ).seen

        // When
        val actual = derived("a:item/flash-charm--1", more = listOf(charm)).seen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a version's own activation is the version's`() {
        // Given
        val draught = "{ id: 'a:item/acid-draught', name: Acid Draught, $MAGIC, category: potion, rarity: varies, " +
            "variants: [{ rarity: uncommon, activation: $ACID }] }"
        val expected = writtenOut(
            "a:item/acid-draught--1",
            "{ id: 'a:item/acid-draught--1', name: Acid Draught (Uncommon), type: magicItem, category: potion, rarity: uncommon, " +
                "attunement: false, text: T, automation: full, activation: $ACID_IN_FULL }",
        ).seen

        // When
        val actual = derived("a:item/acid-draught--1", more = listOf(draught)).seen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a version's own save on a hit is the version's`() {
        // Given
        val blade = "{ id: 'a:item/felling-blade', name: Felling Blade, $MAGIC, category: weapon, rarity: varies, " +
            "variants: [{ rarity: rare, hitSave: $STUN }] }"
        val expected = writtenOut(
            "a:item/felling-blade--1",
            "{ id: 'a:item/felling-blade--1', name: Felling Blade (Rare), type: magicItem, category: weapon, rarity: rare, " +
                "attunement: false, text: T, automation: full, hitSave: $STUN_IN_FULL }",
        ).seen

        // When
        val actual = derived("a:item/felling-blade--1", more = listOf(blade)).seen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon made from a magic weapon asks for the item's save on a hit`() {
        // Given
        val blade = "{ id: 'a:item/stunning-blade', name: Stunning Blade, $MAGIC, category: weapon, rarity: rare, hitSave: $STUN }"
        val expected = writtenOut(
            "a:item/stunning-blade--1--dagger",
            "{ id: 'a:item/stunning-blade--1--dagger', name: Stunning Blade (Dagger), weightLb: 1, type: weapon, category: simple, " +
                "damage: { dice: 1d4, type: piercing }, properties: [finesse, light, thrown], mastery: nick, " +
                "range: { normal: 20, long: 60 }, baseWeapon: 'srd52:item/dagger', hitSave: $STUN_IN_FULL }",
        ).seen

        // When
        val actual = derived("a:item/stunning-blade--1--dagger", more = listOf(blade)).seen

        // Then
        assertEquals(expected, actual)
    }
}
