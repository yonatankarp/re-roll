package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.formula.FakeNumbers
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A +N weapon's bonuses to attack and damage, and +N armour's or a shield's to Armor Class, play where the item needs
// no attunement and carries no curse; otherwise they are told and left off. The plain chain mail gives 16, the plain
// shield 2.
private const val FILE = "equipment/e.yaml"
private const val LONGSWORD = "id: 'a:item/humming-blade', name: Humming Blade, type: weapon, category: martial, mastery: sap, damage: { dice: 1d8, type: slashing }"
private const val CHAIN_MAIL = "id: 'a:item/humming-mail', name: Humming Mail, type: armor, armorType: heavy, base: 16, addDex: false"
private const val SHIELD = "id: 'a:item/humming-shield', name: Humming Shield, type: shield, bonus: 2"

private fun aWeapon(more: String) = readOf<EquipmentEntry>(FILE, "a:item/humming-blade", "{ $LONGSWORD$more }")

private fun anArmour(more: String) = readOf<EquipmentEntry>(FILE, "a:item/humming-mail", "{ $CHAIN_MAIL$more }")

private fun aShield(more: String) = readOf<EquipmentEntry>(FILE, "a:item/humming-shield", "{ $SHIELD$more }")

// The weapon's bonus to its attack roll and the flat part of its damage, swung with every ability 10.
private fun EquipmentEntry.Gear?.plusSwung(): Pair<Int?, Int?> =
    wielded()?.attack(abilityScores(), proficient = false, twoHanded = false).let { it?.plus to it?.damage?.amount?.bonusFor(FakeNumbers()) }

class MagicGearBonusReadTest {
    @Test
    fun `a plus two weapons bonuses to attack and damage play and nothing is told`() {
        // Given
        val expected = Pair(2 to 2, emptyList<NotPlayedYet>())

        // When
        val actual = aWeapon(", bonuses: [{ to: attack, amount: 2 }, { to: damage, amount: 2 }]").let { it.gear.plusSwung() to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapons bonuses to the same roll written twice are added together`() {
        // Given
        val expected = 3 to 0

        // When
        val actual = aWeapon(", bonuses: [{ to: attack, amount: 1 }, { to: attack, amount: 2 }]").gear.plusSwung()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapons bonus to armor class is told at its place and its bonus to attack still plays`() {
        // Given
        val expected = Pair(1 to 0, listOf(NotPlayedYet("bonuses.1.to", "ac")))

        // When
        val actual = aWeapon(", bonuses: [{ to: attack, amount: 1 }, { to: ac, amount: 1 }]").let { it.gear.plusSwung() to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon that needs attunement swings plus one attuned and plain unattuned, and tells nothing`() {
        // Given
        val expected = listOf((1 to 1) to true, (0 to 0) to false, true to emptyList<NotPlayedYet>())

        // When
        val read = aWeapon(", attunement: true, bonuses: [{ to: attack, amount: 1 }, { to: damage, amount: 1 }]")
        val weapon = read.gear.wielded()
        val actual = listOf(
            read.gear.plusSwung() to weapon?.magical,
            EquipmentEntry.Gear.Wielded(checkNotNull(weapon).unattuned()).plusSwung() to weapon.unattuned().magical,
            read.item.attunement to read.notPlayed,
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon only some may attune to is plain, needs no attunement, and keeps its bonuses told`() {
        // Given
        val expected = Triple(0 to 0, false to false, listOf(NotPlayedYet("bonuses", "bonuses"), NotPlayedYet("attuneBy", "attuneBy")))

        // When
        val read = aWeapon(", attunement: true, attuneBy: { classes: [Cleric] }, bonuses: [{ to: attack, amount: 1 }]")
        val actual = Triple(read.gear.plusSwung(), read.gear.wielded()?.magical to read.item.attunement, read.notPlayed)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cursed weapon keeps its bonuses told and left off`() {
        // Given
        val expected = Pair(0 to 0, listOf(NotPlayedYet("bonuses", "bonuses"), NotPlayedYet("curse", "curse")))

        // When
        val actual = aWeapon(", curse: { text: Clings. }, bonuses: [{ to: attack, amount: 1 }]").let { it.gear.plusSwung() to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `plus one chain mail gives an armor class of 17 and tells nothing`() {
        // Given
        val expected = Pair(17, emptyList<NotPlayedYet>())

        // When
        val actual = anArmour(", bonuses: [{ to: ac, amount: 1 }]").let { it.gear.worn()?.armorClass(0) to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `chain mail that needs attunement gives 17 attuned and 16 unattuned, and tells nothing`() {
        // Given
        val expected = Triple(17 to 16, true, emptyList<NotPlayedYet>())

        // When
        val actual = anArmour(", attunement: true, bonuses: [{ to: ac, amount: 1 }]")
            .let { Triple(it.gear.worn()?.let { armor -> armor.armorClass(0) to armor.unattuned().armorClass(0) }, it.item.attunement, it.notPlayed) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `chain mail only some may attune to gives its plain 16, needs no attunement, and keeps its bonus told`() {
        // Given
        val expected = Triple(16, false, listOf(NotPlayedYet("bonuses", "bonuses"), NotPlayedYet("attuneBy", "attuneBy")))

        // When
        val actual = anArmour(", attunement: true, attuneBy: { classes: [Cleric] }, bonuses: [{ to: ac, amount: 1 }]")
            .let { Triple(it.gear.worn()?.armorClass(0), it.item.attunement, it.notPlayed) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plus two shield that needs attunement adds 4 attuned and 2 unattuned`() {
        // Given
        val expected = Pair(4 to 2, true)

        // When
        val actual = aShield(", attunement: true, bonuses: [{ to: ac, amount: 2 }]")
            .let { it.gear.held()?.let { shield -> shield.bonus to shield.unattuned().bonus } to it.item.attunement }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `armours bonus to saving throws is told and its bonus to armor class still plays`() {
        // Given
        val expected = Pair(18, listOf(NotPlayedYet("bonuses.0.to", "savingThrows")))

        // When
        val actual = anArmour(", bonuses: [{ to: savingThrows, amount: 1 }, { to: ac, amount: 2 }]")
            .let { it.gear.worn()?.armorClass(0) to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plus one shield adds 3 to armor class`() {
        // Given
        val expected = 3

        // When
        val actual = aShield(", bonuses: [{ to: ac, amount: 1 }]").gear.held()?.bonus

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cursed shield adds its plain 2 and keeps its bonus told`() {
        // Given
        val expected = Pair(2, listOf(NotPlayedYet("bonuses", "bonuses"), NotPlayedYet("curse", "curse")))

        // When
        val actual = aShield(", curse: { text: Clings. }, bonuses: [{ to: ac, amount: 1 }]").let { it.gear.held()?.bonus to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }
}
