package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// An item named and declared nowhere may be one version of a magic item: its nth version (`<item>--<n>`), or that
// version made as a plain weapon, armour or shield (`<item>--<n>--<plain>`), an item with no versions being its own
// first. Each expected item is the one the version is, written out in full.
class DerivedItemsTest {
    @Test
    fun `each version of an item by its number is that version, with its own name, rarity and healing`() {
        // Given
        val expected = listOf(
            "{ id: 'a:item/healing-draughts--1', name: Healing Draught, type: magicItem, category: potion, rarity: common, " +
                "attunement: false, text: T, automation: full, healing: { dice: 2d4, bonus: { base: 2 } } }",
            "{ id: 'a:item/healing-draughts--2', name: Healing Draught (greater), type: magicItem, category: potion, " +
                "rarity: uncommon, attunement: false, text: T, automation: full, healing: { dice: 4d4, bonus: { base: 4 } } }",
        ).mapIndexed { place, written -> writtenOut("a:item/healing-draughts--${place + 1}", written).seen }

        // When
        val actual = listOf(1, 2).map { derived("a:item/healing-draughts--$it").seen }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a version of an item whose name prints its bonus is named for the version's bonus`() {
        // Given
        val expected = writtenOut(
            "a:item/blade-plus--2",
            "{ id: 'a:item/blade-plus--2', name: 'Blade, +2', type: magicItem, category: weapon, rarity: rare, text: T, " +
                "bonuses: [{ to: attack, amount: 2 }, { to: damage, amount: 2 }] }",
        ).seen

        // When
        val actual = derived("a:item/blade-plus--2").seen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a version made as a plain weapon is that weapon at no price, named for its bonus`() {
        // Given
        val expected = writtenOut(
            "a:item/blade-plus--2--longsword",
            "{ id: 'a:item/blade-plus--2--longsword', name: +2 Longsword, weightLb: 3, type: weapon, category: martial, " +
                "damage: { dice: 1d8, type: slashing }, properties: [versatile], mastery: sap, " +
                "baseWeapon: 'srd52:item/longsword', bonuses: [{ to: attack, amount: 2 }, { to: damage, amount: 2 }] }",
        ).seen

        // When
        val actual = derived("a:item/blade-plus--2--longsword").seen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the plain item made is the one of the plugin that leads`() {
        // Given
        val longsword = "{ id: 'a:item/longsword', name: Old Longsword, costCp: 1000, weightLb: 3, type: weapon, " +
            "category: martial, damage: { dice: 1d10, type: slashing }, properties: [], mastery: sap }"
        val expected = writtenOut(
            "a:item/blade-plus--2--longsword",
            "{ id: 'a:item/blade-plus--2--longsword', name: +2 Old Longsword, weightLb: 3, type: weapon, category: martial, " +
                "damage: { dice: 1d10, type: slashing }, properties: [], mastery: sap, baseWeapon: 'a:item/longsword', " +
                "bonuses: [{ to: attack, amount: 2 }, { to: damage, amount: 2 }] }",
        ).seen

        // When
        val actual = derived("a:item/blade-plus--2--longsword", more = listOf(longsword)).seen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item with no versions is its own first, made as a plain weapon and named for it`() {
        // Given
        val expected = writtenOut(
            "a:item/venom-blade--1--dagger",
            "{ id: 'a:item/venom-blade--1--dagger', name: Venom Blade (Dagger), weightLb: 1, type: weapon, category: simple, " +
                "damage: { dice: 1d4, type: piercing }, properties: [finesse, light, thrown], mastery: nick, " +
                "range: { normal: 20, long: 60 }, baseWeapon: 'srd52:item/dagger', " +
                "bonuses: [{ to: attack, amount: 1 }, { to: damage, amount: 1 }] }",
        ).seen

        // When
        val actual = derived("a:item/venom-blade--1--dagger").seen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `magic armour is made as armour or as a shield, its bonus to armor class and attunement kept`() {
        // Given
        val expected = listOf(
            "a:item/ward-mail--1--chain-mail" to "{ id: 'a:item/ward-mail--1--chain-mail', name: Ward Mail (Chain Mail), " +
                "weightLb: 55, type: armor, armorType: heavy, base: 16, addDex: false, strength: 13, stealthDisadvantage: true, " +
                "bonuses: [{ to: ac, amount: 1 }], attunement: true }",
            "a:item/ward-mail--1--shield" to "{ id: 'a:item/ward-mail--1--shield', name: Ward Mail (Shield), weightLb: 6, " +
                "type: shield, bonus: 2, bonuses: [{ to: ac, amount: 1 }], attunement: true }",
        ).map { (id, written) -> writtenOut(id, written).seen }

        // When
        val actual = listOf("a:item/ward-mail--1--chain-mail", "a:item/ward-mail--1--shield").map { derived(it).seen }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a version with a name of its own in brackets takes the plain item inside them`() {
        // Given
        val expected = writtenOut(
            "a:item/ward-coat--1--chain-mail",
            "{ id: 'a:item/ward-coat--1--chain-mail', name: 'Ward Coat (light, Chain Mail)', weightLb: 55, type: armor, " +
                "armorType: heavy, base: 16, addDex: false, strength: 13, stealthDisadvantage: true, " +
                "bonuses: [{ to: ac, amount: 1 }] }",
        ).seen

        // When
        val actual = derived("a:item/ward-coat--1--chain-mail").seen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a version with no name of its own is named for its rarity`() {
        // Given
        val expected = writtenOut(
            "a:item/plain-charm--1",
            "{ id: 'a:item/plain-charm--1', name: Plain Charm (Uncommon), type: magicItem, category: wondrousItem, " +
                "rarity: uncommon, text: T, bonuses: [{ to: savingThrows, amount: 1 }] }",
        ).seen

        // When
        val actual = derived("a:item/plain-charm--1").seen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic staff is made as a plain weapon`() {
        // Given
        val expected = writtenOut(
            "a:item/striking-staff--1--quarterstaff",
            "{ id: 'a:item/striking-staff--1--quarterstaff', name: Striking Staff (Quarterstaff), weightLb: 4, type: weapon, " +
                "category: simple, damage: { dice: 1d6, type: bludgeoning }, properties: [versatile], mastery: topple, " +
                "baseWeapon: 'srd52:item/quarterstaff', bonuses: [{ to: attack, amount: 2 }], attunement: true }",
        ).seen

        // When
        val actual = derived("a:item/striking-staff--1--quarterstaff").seen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an id naming no version stays unknown`() {
        // Given
        val ids = listOf(
            "a:item/healing-draughts--3", "a:item/healing-draughts--0", "a:item/healing-draughts--02",
            "a:item/healing-draughts--x", "a:item/healing-draughts--2--longsword", "a:item/nothing--1",
            "srd52:item/longsword--1--dagger", "a:item/blade-plus--2--longsword--x", "a:item/blade-plus--2--chain-mail",
            "a:item/blade-plus--2--nothing", "a:item/venom-blade--2--dagger", "a:item/venom-blade--1",
            "a:item/ward-mail--1--longsword", "a:item/plain-charm--1--shield",
        )
        val expected = ids.map { "unknown reference \"$it\"" }

        // When
        val actual = aShelfNaming(*ids.toTypedArray()).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell bound into an item and an item's own damage type make no version yet`() {
        // Given
        val ids = listOf("a:item/spell-staff--fireball", "a:item/spell-staff--1--quarterstaff", "a:item/storm-blade--1--longsword")
        val expected = ids.map { "unknown reference \"$it\"" }

        // When
        val actual = aShelfNaming(*ids.toTypedArray()).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a version named twice is made once`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = aShelfNaming("a:item/blade-plus--2--longsword", "a:item/blade-plus--2--longsword").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what the rules do not play of a version is told after its item's own, at the item's place`() {
        // Given
        // A version's bonus to spell attacks, which a weapon does not play, is its own to tell.
        val spellBlade = "{ id: 'a:item/spell-blade', name: 'Spell Blade, +1', type: magicItem, category: weapon, rarity: varies, text: T, " +
            "variants: [{ rarity: rare, bonuses: [{ to: attack, amount: 1 }, { to: spellAttack, amount: 1 }] }] }"
        val place = "equipment/m.yaml ${MAGIC_ITEMS.size}."
        val expected = listOf(
            "${place}variants: variants",
            "${place}bonuses.1.to: spellAttack",
        )

        // When
        val actual = aShelfNaming("a:item/spell-blade--1--longsword", more = listOf(spellBlade)).toldNotPlayed()
            .filter { it.startsWith(place) }

        // Then
        assertEquals(expected, actual)
    }
}
