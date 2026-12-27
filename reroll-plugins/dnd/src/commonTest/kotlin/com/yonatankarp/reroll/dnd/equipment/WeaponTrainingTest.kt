package com.yonatankarp.reroll.dnd.equipment

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class WeaponTrainingTest {
    private val fighter = SrdTraining.fighterWeapons
    private val rogue = SrdTraining.rogueWeapons
    private val cleric = SrdTraining.clericWeapons
    private val wizard = SrdTraining.wizardWeapons

    private class Trained(val training: WeaponTraining, val weapons: List<String>)

    @Test
    fun `each class is proficient with the weapons its training covers`() {
        // Given: for each class, the SRD weapons it is proficient with, in the content's order of names
        val table = listOf(
            Trained(
                fighter,
                listOf(
                    "battleaxe", "blowgun", "club", "dagger", "dart", "flail", "glaive", "greataxe", "greatclub",
                    "greatsword", "halberd", "hand-crossbow", "handaxe", "heavy-crossbow", "javelin", "lance",
                    "light-crossbow", "light-hammer", "longbow", "longsword", "mace", "maul", "morningstar", "musket",
                    "pike", "pistol", "quarterstaff", "rapier", "scimitar", "shortbow", "shortsword", "sickle", "sling",
                    "spear", "trident", "war-pick", "warhammer", "whip",
                ),
            ),
            Trained(
                rogue,
                listOf(
                    "club", "dagger", "dart", "greatclub", "hand-crossbow", "handaxe", "javelin", "light-crossbow",
                    "light-hammer", "mace", "quarterstaff", "rapier", "scimitar", "shortbow", "shortsword", "sickle",
                    "sling", "spear", "whip",
                ),
            ),
            Trained(
                cleric,
                listOf(
                    "club", "dagger", "dart", "greatclub", "handaxe", "javelin", "light-crossbow", "light-hammer", "mace",
                    "quarterstaff", "shortbow", "sickle", "sling", "spear",
                ),
            ),
            Trained(
                wizard,
                listOf(
                    "club", "dagger", "dart", "greatclub", "handaxe", "javelin", "light-crossbow", "light-hammer", "mace",
                    "quarterstaff", "shortbow", "sickle", "sling", "spear",
                ),
            ),
        )
        val expected = table.map { it.weapons }

        // When
        val actual = table.map { row ->
            SrdEquipment.weapons.filterValues(row.training::covers).keys.sorted()
        }

        // Then
        assertEquals(expected, actual)
    }

    // A limit on martial weapons means nothing to a made-up class trained in none.
    @Test
    fun `a limit on martial weapons gives none without the category`() {
        // Given
        val training = WeaponTraining(setOf(Weapon.Category.Simple), setOf(Weapon.Property.Finesse))
        val table = listOf(
            SrdEquipment.rapier to false,
            SrdEquipment.shortsword to false,
            SrdEquipment.dagger to true,
            SrdEquipment.club to true,
        )
        val expected = table.map { (_, covered) -> covered }

        // When
        val actual = table.map { (weapon, _) -> training.covers(weapon) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no training covers no weapon`() {
        // Given
        val training = WeaponTraining(emptySet(), null)
        val expected = emptyList<String>()

        // When
        val actual = SrdEquipment.weapons.filterValues(training::covers).keys.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the training keeps what it was given`() {
        // Given: a Rogue's training, its sets changed after it is made
        val categories = mutableSetOf(Weapon.Category.Simple, Weapon.Category.Martial)
        val properties = mutableSetOf(Weapon.Property.Finesse)
        val training = WeaponTraining(categories, properties)
        categories.remove(Weapon.Category.Martial)
        properties.add(Weapon.Property.Versatile)
        val expected = listOf(true, false)

        // When
        val actual = listOf(training.covers(SrdEquipment.rapier), training.covers(SrdEquipment.longsword))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an empty limit on martial weapons cannot be built`() {
        // Given
        val expected = "A limit on martial weapons names at least one property"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            WeaponTraining(setOf(Weapon.Category.Simple, Weapon.Category.Martial), emptySet())
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
