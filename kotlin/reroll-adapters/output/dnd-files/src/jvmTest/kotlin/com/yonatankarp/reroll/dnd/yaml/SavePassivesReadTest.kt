package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// The passives that change a hero's saving throws, as srd52 writes them: Danger Sense's saveAdvantage, Evasion and Aura
// of Protection's aura of a bonus to saves. Each plays as written; any piece the rules do not play leaves it out, told.

private const val AURA_AREA = "area: { side: ally, self: true, awake: true, " +
    "grants: [{ kind: bonus, to: saves, amount: { bonus: { add: [{ kind: abilityMod, ability: cha }], min: 1 } } }] }"

private fun anAura(keys: String = "", area: String = AURA_AREA) = "{ kind: aura, name: A, radius: 10, $keys$area }"

class SavePassivesReadTest {
    @Test
    fun `advantage on saves of some abilities plays, never while incapacitated where written`() {
        // Given
        val expected = listOf(setOf(Ability.Dexterity) to true, setOf(Ability.Intelligence, Ability.Wisdom) to false)

        // When
        val actual = aFeatureWithPassives(
            "{ kind: saveAdvantage, abilities: [dex], notWhile: incapacitated }", "{ kind: saveAdvantage, abilities: [int, wis] }",
        ).passives.map { (it as Passive.SaveAdvantage).abilities to it.unlessIncapacitated }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage on saves against conditions, from a source, or naming no ability is told and left out`() {
        // Given
        val expected = emptyList<Passive>() to listOf(
            NotPlayedYet("passives.0.conditions", "conditions"),
            NotPlayedYet("passives.1.from", "from"),
            NotPlayedYet("passives.2", "saveAdvantage"),
            NotPlayedYet("passives.3.notWhile", "frightened"),
        )

        // When
        val read = aFeatureWithPassives(
            "{ kind: saveAdvantage, abilities: [dex], conditions: [poisoned] }",
            "{ kind: saveAdvantage, abilities: [dex], from: { creatureTypes: [fiend] } }",
            "{ kind: saveAdvantage }",
            "{ kind: saveAdvantage, abilities: [dex], notWhile: frightened }",
        )
        val actual = read.passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `evasion plays, and evasion on any save is told and left out`() {
        // Given
        val expected = listOf<Passive>(Passive.Evasion, Passive.Evasion) to listOf(NotPlayedYet("passives.2.anySave", "anySave"))

        // When
        val read = aFeatureWithPassives("{ kind: evasion }", "{ kind: evasion, anySave: false }", "{ kind: evasion, anySave: true }")
        val actual = read.passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an aura of a bonus to saves plays with its feet and its widening`() {
        // Given
        val expected = listOf(10, "paladin", 18, 30)

        // When
        val aura = aFeatureWithPassives(anAura("wider: { class: paladin, level: 18, radius: 30 }, ")).passives.single() as Passive.SaveAura
        val actual = listOf(aura.feet, aura.wider?.characterClass, aura.wider?.level, aura.wider?.feet)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save aura only while something else holds, or of light, is told by that key and left out`() {
        // Given
        val expected = emptyList<Passive>() to listOf(NotPlayedYet("passives.0.whileAspect", "whileAspect"), NotPlayedYet("passives.1.dim", "dim"))

        // When
        val read = aFeatureWithPassives(anAura("whileAspect: radiant, "), anAura("dim: 10, "))
        val actual = read.passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `any other aura is told whole as before`() {
        // Given
        val expected = emptyList<Passive>() to listOf(NotPlayedYet("passives.0", "aura"), NotPlayedYet("passives.1", "aura"))

        // When
        val read = aFeatureWithPassives(
            anAura(area = "area: { side: ally, self: true, awake: true, grants: [{ kind: conditionImmunity, conditions: [frightened] }] }"),
            anAura(area = "area: { side: enemy, self: true, awake: true, grants: [{ kind: bonus, to: saves, amount: { bonus: { base: 1 } } }] }"),
        )
        val actual = read.passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }
}
