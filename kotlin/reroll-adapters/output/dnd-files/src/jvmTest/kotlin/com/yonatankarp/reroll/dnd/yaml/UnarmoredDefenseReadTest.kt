package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A base Armor Class without armour, as Unarmored Defense's, plays as one where it holds only without armour and adds
// only ability modifiers; any other shape is told and left out.
class UnarmoredDefenseReadTest {
    @Test
    fun `the shipped unarmored defenses play as the barbarians with a shield and the monks without`() {
        // Given
        val expected = listOf(
            listOf<Passive>(Passive.UnarmoredDefense(10, listOf(Ability.Dexterity, Ability.Constitution), withShield = true)),
            listOf<Passive>(Passive.UnarmoredDefense(10, listOf(Ability.Dexterity, Ability.Wisdom), withShield = false)),
        )

        // When
        val actual = listOf("srd52:feature/unarmored-defense", "srd52:feature/monk-unarmored-defense")
            .map { shipped<FeatureEntry>(it).passives }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a base armor class that holds in armour too is told whole and left out`() {
        // Given
        val expected = emptyList<Passive>() to listOf(NotPlayedYet("passives.0.modifier", "acFormula"))

        // When
        val read = aFeatureWithPassives(
            "{ kind: modifier, modifier: { kind: acFormula, formula: { base: 13, add: [{ kind: abilityMod, ability: dex }] } } }",
        )
        val actual = read.passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a base armor class adding anything but an ability modifier is told by it and left out`() {
        // Given
        val expected = emptyList<Passive>() to listOf(NotPlayedYet("passives.0.modifier.formula.add.1", "proficiency"))

        // When
        val read = aFeatureWithPassives(
            "{ kind: modifier, modifier: { kind: acFormula, unarmored: true, formula: { base: 10, add: [{ kind: abilityMod, ability: dex }, { kind: proficiency }] } } }",
        )
        val actual = read.passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a base armor class with a least is told by it and left out`() {
        // Given
        val expected = emptyList<Passive>() to listOf(NotPlayedYet("passives.0.modifier.formula.min", "min"))

        // When
        val read = aFeatureWithPassives(
            "{ kind: modifier, modifier: { kind: acFormula, unarmored: true, formula: { base: 10, add: [{ kind: abilityMod, ability: dex }], min: 12 } } }",
        )
        val actual = read.passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }
}
