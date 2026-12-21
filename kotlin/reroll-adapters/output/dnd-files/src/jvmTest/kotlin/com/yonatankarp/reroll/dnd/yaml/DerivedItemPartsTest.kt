package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.content.Content
import kotlin.test.Test
import kotlin.test.assertEquals

/** A magic item's fields every item of this file shares, after its id and name. */
private const val MAGIC = "type: magicItem, text: T, automation: full"

/**
 * The adventure a beside the SRD and the rules plugin zz, which ranks before the SRD by the adventure's precedence and
 * holds a longsword of its own; a's [items] are its own, and its encounter's loot names [named].
 */
private fun aShelfWithZz(items: List<String>, vararg named: String) = aShelf(
    mapOf(
        "plugin.yaml" to "id: a\nkind: adventure\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\nrequires:\n" +
            "  - { plugin: srd52, version: ^1 }\n  - { plugin: zz, version: ^1 }\nprecedence: [zz]\ndistribution: shipped\n",
        "../../rules/zz/plugin.yaml" to "id: zz\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\n" +
            "requires:\n  - { plugin: srd52, version: ^1 }\ndistribution: private\n",
        "../../rules/zz/equipment/z.yaml" to "- { id: 'zz:item/longsword', name: Zed Longsword, costCp: 1000, weightLb: 3, " +
            "type: weapon, category: martial, damage: { dice: 1d10, type: slashing }, properties: [], mastery: sap }\n",
        "equipment/m.yaml" to items.joinToString("") { "- $it\n" },
        "encounters.yaml" to "- { id: e, monsters: [{ monster: 'srd52:monster/goblin-warrior' }], " +
            "loot: { items: [${named.joinToString { "'$it'" }}] } }\n",
    ),
)

// The parts of an item a version takes, each where the item or the version writes it, and the plain item and the
// item it is made from, as the content ranks and replaces them. Each expected item is the version written out in full.
class DerivedItemPartsTest {
    @Test
    fun `the plain item made is the one of the plugin ranking first, though its id sorts last`() {
        // Given
        val blade = "{ id: 'a:item/plain-blade', name: Plain Blade, $MAGIC, category: weapon, rarity: rare, " +
            "bonuses: [{ to: attack, amount: 1 }] }"
        val expected = writtenOut(
            "a:item/plain-blade--1--longsword",
            "{ id: 'a:item/plain-blade--1--longsword', name: Plain Blade (Zed Longsword), weightLb: 3, type: weapon, " +
                "category: martial, damage: { dice: 1d10, type: slashing }, properties: [], mastery: sap, " +
                "baseWeapon: 'zz:item/longsword', bonuses: [{ to: attack, amount: 1 }] }",
        ).seen

        // When
        val read = aShelfWithZz(listOf(blade), "a:item/plain-blade--1--longsword").content()
        val actual = when (read) {
            is Content.Read -> listOfNotNull(read.library.entry(requireNotNull(ContentId.parse("a:item/plain-blade--1--longsword"))))
                .filterIsInstance<EquipmentEntry>().single().seen
            is Content.Refused -> error("Refused: ${read.issues}")
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a version is made from the item replacing the one its id names`() {
        // Given
        val errata = "{ id: 'a:item/venom-blade-errata', replaces: 'a:item/venom-blade', name: Venom Blade Errata, $MAGIC, " +
            "category: weapon, rarity: rare, bonuses: [{ to: attack, amount: 3 }, { to: damage, amount: 3 }] }"
        val expected = writtenOut(
            "a:item/venom-blade--1--dagger",
            "{ id: 'a:item/venom-blade--1--dagger', name: Venom Blade Errata (Dagger), weightLb: 1, type: weapon, " +
                "category: simple, damage: { dice: 1d4, type: piercing }, properties: [finesse, light, thrown], mastery: nick, " +
                "range: { normal: 20, long: 60 }, baseWeapon: 'srd52:item/dagger', " +
                "bonuses: [{ to: attack, amount: 3 }, { to: damage, amount: 3 }] }",
        ).seen

        // When
        val actual = derived("a:item/venom-blade--1--dagger", more = listOf(errata)).seen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item another plugin's id is declared under makes no version`() {
        // Given
        val borrowed = "{ id: 'srd52:item/borrowed-blade', name: Borrowed Blade, $MAGIC, category: weapon, rarity: rare }"
        val expected = listOf("unknown reference \"srd52:item/borrowed-blade--1--dagger\"")

        // When
        val actual = aShelfNaming("srd52:item/borrowed-blade--1--dagger", more = listOf(borrowed)).told()
            .filter { it.startsWith("unknown reference") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a version's own curse is the version's`() {
        // Given
        val charm = "{ id: 'a:item/cursed-charm', name: Cursed Charm, $MAGIC, category: wondrousItem, rarity: varies, " +
            "variants: [{ rarity: rare, curse: { bound: true } }] }"
        val expected = writtenOut(
            "a:item/cursed-charm--1",
            "{ id: 'a:item/cursed-charm--1', name: Cursed Charm (Rare), $MAGIC, category: wondrousItem, rarity: rare, " +
                "attunement: false, curse: { bound: true } }",
        ).seen

        // When
        val actual = derived("a:item/cursed-charm--1", more = listOf(charm)).seen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a version with no bonuses of its own has the item's`() {
        // Given
        val coat = "{ id: 'a:item/warded-coat', name: Warded Coat, $MAGIC, category: armor, rarity: varies, " +
            "bonuses: [{ to: ac, amount: 1 }], variants: [{ name: Warded Coat (plain), rarity: uncommon }] }"
        val expected = writtenOut(
            "a:item/warded-coat--1--chain-mail",
            "{ id: 'a:item/warded-coat--1--chain-mail', name: 'Warded Coat (plain, Chain Mail)', weightLb: 55, type: armor, " +
                "armorType: heavy, base: 16, addDex: false, strength: 13, stealthDisadvantage: true, " +
                "bonuses: [{ to: ac, amount: 1 }] }",
        ).seen

        // When
        val actual = derived("a:item/warded-coat--1--chain-mail", more = listOf(coat)).seen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a version with a rarity of its own adds its magic to the item's`() {
        // Given
        val charm = "{ id: 'a:item/spark-charm', name: Spark Charm, $MAGIC, category: wondrousItem, rarity: varies, " +
            "variants: [{ rarity: rare, resources: [{ id: spark, max: { base: 1 }, recharge: [{ on: dawn, amount: all }] }] }] }"
        val expected = writtenOut(
            "a:item/spark-charm--1",
            "{ id: 'a:item/spark-charm--1', name: Spark Charm (Rare), $MAGIC, category: wondrousItem, rarity: rare, " +
                "attunement: false, resources: [{ id: spark, max: { base: 1 }, recharge: [{ on: dawn, amount: all }] }] }",
        ).seen

        // When
        val actual = derived("a:item/spark-charm--1", more = listOf(charm)).seen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic weapon that returns makes a version that returns`() {
        // Given
        val blade = "{ id: 'a:item/homing-blade', name: Homing Blade, $MAGIC, category: weapon, rarity: rare, returning: true, " +
            "bonuses: [{ to: attack, amount: 1 }] }"
        val expected = writtenOut(
            "a:item/homing-blade--1--dagger",
            "{ id: 'a:item/homing-blade--1--dagger', name: Homing Blade (Dagger), weightLb: 1, type: weapon, category: simple, " +
                "damage: { dice: 1d4, type: piercing }, properties: [finesse, light, thrown], mastery: nick, " +
                "range: { normal: 20, long: 60 }, baseWeapon: 'srd52:item/dagger', bonuses: [{ to: attack, amount: 1 }], " +
                "returning: true }",
        ).seen

        // When
        val actual = derived("a:item/homing-blade--1--dagger", more = listOf(blade)).seen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a version dealing damage of its own makes no version yet`() {
        // Given
        val blade = "{ id: 'a:item/biting-blade', name: Biting Blade, $MAGIC, category: weapon, rarity: varies, " +
            "variants: [{ rarity: rare, hitDamage: [{ amount: { dice: 1d6 }, type: acid }] }] }"
        val expected = listOf("unknown reference \"a:item/biting-blade--1\"")

        // When
        val actual = aShelfNaming("a:item/biting-blade--1", more = listOf(blade)).told()

        // Then
        assertEquals(expected, actual)
    }
}
