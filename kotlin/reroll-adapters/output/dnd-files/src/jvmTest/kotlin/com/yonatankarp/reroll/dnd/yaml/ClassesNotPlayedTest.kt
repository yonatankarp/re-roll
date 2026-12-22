package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// What a class asks or gives that the rules do not play yet is told at its place, and the rest of the class plays.
class ClassesNotPlayedTest {
    private val file = "classes/c.yaml"

    private fun aClass(rest: String) =
        "{ id: 'a:class/c', name: C, hitDie: d8, primaryAbilities: [str], savingThrows: [], weapons: [simple, martial], armor: [], $rest }"

    @Test
    fun `when a class's picks can be changed is not played yet`() {
        // Given
        val expected = NotPlayedYet("swaps", "swaps")

        // When
        val actual = shipped<ClassEntry>("srd52:class/wizard").notPlayed.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice of masteries of melee weapons only asks for melee ones and tells nothing`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to CharacterClass.Choice.WeaponMastery(2, melee = true)

        // When
        val barbarian = shipped<ClassEntry>("srd52:class/barbarian")
        val actual = barbarian.notPlayed.filter { it.at.startsWith("levels.0.") } to barbarian.levels.first().choices.last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice of options is not played yet`() {
        // Given
        val expected = listOf(NotPlayedYet("levels.1.choices.0", "option"))

        // When
        val actual = shipped<ClassEntry>("srd52:class/sorcerer").notPlayed.filter { it.at.startsWith("levels.1.") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice of weapon masteries asks for them`() {
        // Given
        val expected = listOf(CharacterClass.Choice.WeaponMastery(2))

        // When
        val actual = readOf<ClassEntry>(file, "a:class/c", aClass("levels: [{ level: 1, choices: [{ kind: weaponMastery, id: m, count: 2 }] }]"))
            .levels.single().choices

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `expertise in any skill a pick of either and picks changed after a rest are not played yet`() {
        // Given
        val expected = listOf(
            NotPlayedYet("levels.0.choices.0.expertise", "any"),
            NotPlayedYet("levels.0.choices.1.orExpertise", "orExpertise"),
            NotPlayedYet("levels.0.choices.2.swap", "swap"),
            NotPlayedYet("levels.0.choices.3.bonus", "bonus"),
        ) to emptyList<CharacterClass.Choice>()

        // When
        val read = readOf<ClassEntry>(
            file, "a:class/c",
            aClass(
                "levels: [{ level: 1, choices: [" +
                    "{ kind: skills, id: a, count: 1, from: [arcana], expertise: any }, " +
                    "{ kind: skills, id: b, count: 1, from: [arcana], orExpertise: true }, " +
                    "{ kind: skills, id: c, count: 1, from: [arcana], swap: longRest }, " +
                    "{ kind: skills, id: d, count: 1, from: [arcana], bonus: { base: 1 } }] }]",
            ),
        )
        val actual = read.notPlayed to read.levels.single().choices

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class whose slots come from a level granting pact magic plays them as pact magic`() {
        // Given
        val expected = listOf(false, true)

        // When
        val actual = listOf("srd52:feature/spellcasting", "srd52:feature/pact-magic").map { feature ->
            readOf<ClassEntry>(file, "a:class/c", aClass("levels: [{ level: 1 }, { level: 2, grants: ['$feature'] }]")).pactMagic
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a limit on martial weapons by properties none of which is played limits nothing`() {
        // Given
        val expected = true to listOf(NotPlayedYet("martialWeaponProperties.0", "loading"))

        // When
        val read = readOf<ClassEntry>(file, "a:class/c", aClass("martialWeaponProperties: [loading], levels: [{ level: 1 }]"))
        val actual = read.weaponTraining.covers(SrdEquipment.longsword) to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a limit on martial weapons by a property keeps only the martial weapons that have it`() {
        // Given
        val weapons = listOf(SrdEquipment.glaive, SrdEquipment.longsword, SrdEquipment.halberd, SrdEquipment.dagger)
        val expected = listOf(true, false, true, true)

        // When
        val read = readOf<ClassEntry>(file, "a:class/c", aClass("martialWeaponProperties: [reach], levels: [{ level: 1 }]"))
        val actual = weapons.map(read.weaponTraining::covers)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pact magic granted first in the middle or last of a level or at the first level plays as pact magic`() {
        // Given
        val pact = "'srd52:feature/pact-magic'"
        val other = "'srd52:feature/spellcasting'"
        val levels = listOf(
            "[{ level: 1, grants: [$pact, $other, $other] }]",
            "[{ level: 1, grants: [$other, $pact, $other] }]",
            "[{ level: 1, grants: [$other, $other, $pact] }]",
            "[{ level: 1, grants: [$pact] }, { level: 2, grants: [$other] }]",
        )
        val expected = listOf(true, true, true, true)

        // When
        val actual = levels.map { readOf<ClassEntry>(file, "a:class/c", aClass("levels: $it")).pactMagic }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shields written first in the middle or last of a class's armour train with shields and with the armour`() {
        // Given
        val armour = listOf("[shield, light, heavy]", "[light, shield, heavy]", "[light, heavy, shield]")
        val expected = List(3) { listOf(true, true, false, true) }

        // When
        val actual = armour.map { written ->
            val training = readOf<ClassEntry>(file, "a:class/c", aClass("levels: [{ level: 1 }]").replace("armor: []", "armor: $written"))
                .armorTraining
            listOf(SrdEquipment.leatherArmor, SrdEquipment.plateArmor, SrdEquipment.scaleMail).map(training::covers) + training.shields
        }

        // Then
        assertEquals(expected, actual)
    }
}
