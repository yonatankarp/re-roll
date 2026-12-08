package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// Each thing wrong with a class is told at its place in its file, in the order read.
class ClassesFlawsTest {
    private val file = "classes/c.yaml"

    private fun aClass(rest: String, hitDie: String = "d8") =
        "{ id: 'a:class/c', name: C, hitDie: $hitDie, primaryAbilities: [str], savingThrows: [], weapons: [], armor: [], $rest }"

    @Test
    fun `a class with no levels is told it needs one`() {
        // Given
        val expected = listOf("0.levels: Too small: expected array to have >=1 items")

        // When
        val actual = toldOf(file, aClass("levels: []"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit die the rules do not roll for hit points is refused`() {
        // Given
        val expected = listOf("0.hitDie: Invalid option: expected one of \"d6\"|\"d8\"|\"d10\"|\"d12\"")

        // When
        val actual = toldOf(file, aClass("levels: [{ level: 1 }]", hitDie = "d20"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level past the twentieth and one before the first are refused`() {
        // Given
        val expected = listOf(
            "0.levels.0.level: Too small: expected number to be >=1",
            "0.levels.1.level: Too big: expected number to be <=20",
        )

        // When
        val actual = toldOf(file, aClass("levels: [{ level: 0 }, { level: 21 }]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `slots for more than nine spell levels are refused`() {
        // Given
        val expected = listOf("0.levels.0.slots: Invalid input")

        // When
        val actual = toldOf(file, aClass("levels: [{ level: 1, slots: [1, 1, 1, 1, 1, 1, 1, 1, 1, 1] }]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scaling number under no scaling key or that is not whole is refused`() {
        // Given
        val expected = listOf(
            "0.levels.0.scaling.2x: Invalid key in record",
            "0.levels.0.scaling.rages: Invalid input: expected int, received number",
        )

        // When
        val actual = toldOf(file, aClass("levels: [{ level: 1, scaling: { 2x: 1, rages: 1.5, secondWind: 2 } }]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `scaling numbers that are no map are refused`() {
        // Given
        val expected = listOf("0.levels.0.scaling: Invalid input: expected record, received array")

        // When
        val actual = toldOf(file, aClass("levels: [{ level: 1, scaling: [] }]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice of no kind the content knows is refused`() {
        // Given
        val expected = listOf(
            "0.levels.0.choices.0.kind: Invalid discriminator value. Expected 'skills' | 'weaponMastery' | 'subclass' | 'feat' | " +
                "'weapons' | 'tools' | 'spells' | 'spellAbility' | 'option' | 'variant'",
        )

        // When
        val actual = toldOf(file, aClass("levels: [{ level: 1, choices: [{ kind: dance, id: d }] }]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `armour training of no kind of armour or shields is refused`() {
        // Given
        val expected = listOf("0.armor.1: Invalid option: expected one of \"light\"|\"medium\"|\"heavy\"|\"shield\"")

        // When
        val actual = toldOf(file, aClass("levels: [{ level: 1 }]").replace("armor: []", "armor: [light, robes]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a granted feature that is no content id is told wherever it is in the list`() {
        // Given
        val expected = listOf(
            "0.levels.0.grants.0: must look like plugin:kind/name",
            "1.levels.0.grants.1: must look like plugin:kind/name",
            "2.levels.0.grants.2: must look like plugin:kind/name",
        )

        // When
        val feature = "'srd52:feature/spellcasting'"
        val actual = toldOf(
            file,
            aClass("levels: [{ level: 1, grants: [bad, $feature, $feature] }]"),
            aClass("levels: [{ level: 1, grants: [$feature, bad, $feature] }]").replace("class/c", "class/d"),
            aClass("levels: [{ level: 1, grants: [$feature, $feature, bad] }]").replace("class/c", "class/e"),
        )

        // Then
        assertEquals(expected, actual)
    }
}
