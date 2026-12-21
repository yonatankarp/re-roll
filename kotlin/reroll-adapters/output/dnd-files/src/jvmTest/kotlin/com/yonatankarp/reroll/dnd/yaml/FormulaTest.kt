package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// An amount and the formula of its bonus are read term by term, worked out here for ACreature: Dexterity 16 (+3),
// Proficiency Bonus 3, spell save DC 15, seven levels in each class, and 4 for every scaling number. A healing amount
// is compared as its doubled average: twice its bonus, and each die its sides plus one.
class FormulaTest {
    private val file = "equipment/e.yaml"

    private fun healing(amount: String): Int? =
        readOf<EquipmentEntry>(file, "a:item/x", "{ id: 'a:item/x', name: X, type: gear, healing: $amount }")
            .item.healing?.doubledAverage(ACreature)

    private fun notPlayedOf(amount: String): List<NotPlayedYet> =
        readOf<EquipmentEntry>(file, "a:item/x", "{ id: 'a:item/x', name: X, type: gear, healing: $amount }").notPlayed

    @Test
    fun `each term the rules play adds its number to the base`() {
        // Given
        val expected = listOf(8, 8, 16, 10, 26, 10, 32)

        // When
        val actual = listOf(
            "{ kind: abilityMod, ability: dex }",
            "{ kind: proficiency }",
            "{ kind: classLevel, class: 'srd52:class/cleric' }",
            "{ kind: classLevel, class: 'srd52:class/cleric', half: true, roundUp: true }",
            "{ kind: classLevel, class: 'srd52:class/cleric', half: true, roundUp: true, times: 3 }",
            "{ kind: scaling, key: rages }",
            "{ kind: spellSaveDc }",
        ).map { term -> healing("{ bonus: { base: 1, add: [$term] } }") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus is never less than its least`() {
        // Given
        val expected = 10

        // When
        val actual = healing("{ bonus: { base: -2, min: 5 } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice as many as a scaling number says roll that many`() {
        // Given
        val expected = 28

        // When
        val actual = healing("{ dice: 1d6, diceCount: sneakAttackD6 }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a term the rules do not play is told and left out of the sum`() {
        // Given
        val expected = listOf(NotPlayedYet("healing.bonus.add.0", "maxHp")) to 8

        // When
        val amount = "{ bonus: { base: 1, add: [{ kind: maxHp }, { kind: proficiency }] } }"
        val actual = notPlayedOf(amount) to healing(amount)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `half a class's levels rounded down and the save DC of a named ability are not played yet`() {
        // Given
        val expected = listOf(
            NotPlayedYet("healing.bonus.add.0.half", "half"),
            NotPlayedYet("healing.bonus.add.1.ability", "ability"),
        ) to 2

        // When
        val amount = "{ bonus: { base: 1, add: [{ kind: classLevel, class: 'srd52:class/cleric', half: true }, " +
            "{ kind: spellSaveDc, ability: int }] } }"
        val actual = notPlayedOf(amount) to healing(amount)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `as many dice as an ability's modifier is told`() {
        // Given
        val expected = listOf(NotPlayedYet("healing.diceCount", "diceCount"))

        // When
        val actual = notPlayedOf("{ dice: 1d6, diceCount: 'mod:wis' }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing of dice as many as an ability's modifier is left off, its bonus too`() {
        // Given
        val expected = listOf(null, null)

        // When
        val actual = listOf(
            healing("{ dice: 1d6, diceCount: 'mod:wis' }"),
            healing("{ dice: 1d6, diceCount: 'mod:wis', bonus: { base: 2 } }"),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `as many dice as the modifier of no ability is refused`() {
        // Given
        val expected = listOf("0.healing.diceCount: not written in any way allowed here")

        // When
        val actual = toldOf(file, "{ id: 'a:item/x', name: X, type: gear, healing: { dice: 1d6, diceCount: 'mod:luck' } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ways of rolling dice the rules do not play are told`() {
        // Given
        val expected = listOf("dieSize", "reroll", "times").map { NotPlayedYet("healing.$it", it) }

        // When
        val actual = notPlayedOf("{ times: 2, dice: 1d6, reroll: 2, dieSize: martialArtsDie }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a term of no kind the content knows and dice counted by a scaling number with no dice are refused`() {
        // Given
        val expected = listOf(
            "0.healing.bonus.add.0.kind: must be one of \"abilityMod\", \"proficiency\", \"classLevel\", " +
                "\"scaling\", \"spellSaveDc\", \"level\", \"bestAbilityMod\", \"spellMod\", \"abilityScore\", \"maxHp\", \"dealt\", \"slotLevel\"",
            "1.healing.diceCount: not written in any way allowed here",
        )

        // When
        val actual = toldOf(
            file,
            "{ id: 'a:item/x', name: X, type: gear, healing: { bonus: { add: [{ kind: luck }] } } }",
            "{ id: 'a:item/y', name: Y, type: gear, healing: { diceCount: rages, bonus: { base: 1 } } }",
        )

        // Then
        assertEquals(expected, actual)
    }
}
