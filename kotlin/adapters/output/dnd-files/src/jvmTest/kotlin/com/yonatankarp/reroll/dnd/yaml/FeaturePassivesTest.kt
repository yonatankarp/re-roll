package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A passive plays as the rules' own where its shape is one they play, and each other shape is told and left out whole.
class FeaturePassivesTest {
    @Test
    fun `a bonus to armour class while wearing armour plays as that bonus`() {
        // Given
        val expected = listOf<Passive>(Passive.ArmorClassInArmor(2))

        // When
        val actual = aFeatureWithPassives("{ kind: modifier, modifier: { kind: bonus, to: ac, amount: { bonus: { base: 2 } }, armor: any } }").passives

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus to armour class without armour is told by what it is added to and left out`() {
        // Given
        val expected = emptyList<Passive>() to listOf(NotPlayedYet("passives.0.modifier.to", "ac"))

        // When
        val read = aFeatureWithPassives("{ kind: modifier, modifier: { kind: bonus, to: ac, amount: { bonus: { base: 2 } } } }")
        val actual = read.passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the proficiency bonus added to initiative plays as alert's`() {
        // Given
        val expected = listOf<Passive>(Passive.ProficiencyToInitiative)

        // When
        val actual = aFeatureWithPassives(
            "{ kind: modifier, modifier: { kind: bonus, to: initiative, amount: { bonus: { add: [{ kind: proficiency }] } } } }",
        ).passives

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus to initiative of anything but the proficiency bonus alone is told`() {
        // Given
        val expected = List(3) { listOf(NotPlayedYet("passives.0.modifier.amount", "amount")) }

        // When
        val actual = listOf(
            "{ bonus: { base: 1, add: [{ kind: proficiency }] } }",
            "{ bonus: { add: [{ kind: proficiency }, { kind: proficiency }] } }",
            "{ dice: 1d4, bonus: { add: [{ kind: proficiency }] } }",
        ).map { amount -> aFeatureWithPassives("{ kind: modifier, modifier: { kind: bonus, to: initiative, amount: $amount } }").notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a flat bonus to speed plays as more feet`() {
        // Given
        val expected = listOf<Passive>(Passive.SpeedBonus(10))

        // When
        val actual = aFeatureWithPassives("{ kind: modifier, modifier: { kind: bonus, to: speed, amount: { bonus: { base: 10 } } } }").passives

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus to speed that adds a number worked out is told by its amount`() {
        // Given
        val expected = emptyList<Passive>() to listOf(NotPlayedYet("passives.0.modifier.amount", "amount"))

        // When
        val read = aFeatureWithPassives(
            "{ kind: modifier, modifier: { kind: bonus, to: speed, amount: { bonus: { base: 10, add: [{ kind: proficiency }] } } } }",
        )
        val actual = read.passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the character level added to the hit point maximum plays as dwarven toughness`() {
        // Given
        val expected = listOf<Passive>(Passive.HitPointPerLevel) to emptyList<NotPlayedYet>()

        // When
        val read = aFeatureWithPassives("{ kind: modifier, modifier: { kind: bonus, to: maxHp, amount: { bonus: { add: [{ kind: level }] } } } }")
        val actual = read.passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus to checks with a skill is worked out from the creature`() {
        // Given
        val expected = listOf<Any>(Skill.Arcana to 4)

        // When
        val actual = aFeatureWithPassives(
            "{ kind: modifier, modifier: { kind: bonus, to: checks, skill: arcana, amount: { bonus: { add: [{ kind: abilityMod, ability: wis }], min: 1 } } } }",
        ).passives.map(::seen)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus to every check with no skill named is told by what it is added to`() {
        // Given
        val expected = listOf(NotPlayedYet("passives.0.modifier.to", "checks"))

        // When
        val actual = aFeatureWithPassives("{ kind: modifier, modifier: { kind: bonus, to: checks, amount: { bonus: { base: 1 } } } }").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus to saves is told by what it is added to`() {
        // Given
        val expected = listOf(NotPlayedYet("passives.0.modifier.to", "saves"))

        // When
        val actual = aFeatureWithPassives("{ kind: modifier, modifier: { kind: bonus, to: saves, amount: { bonus: { base: 1 } } } }").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage on checks with two skills plays as one passive for each in the order written`() {
        // Given
        val expected = listOf<Passive>(Passive.AdvantageOnChecks(Skill.Stealth), Passive.AdvantageOnChecks(Skill.Athletics))

        // When
        val actual = aFeatureWithPassives("{ kind: modifier, modifier: { kind: advantage, on: checks, skills: [stealth, athletics] } }").passives

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage on every check with no skill named is told`() {
        // Given
        val expected = listOf(NotPlayedYet("passives.0.modifier", "advantage"))

        // When
        val actual = aFeatureWithPassives("{ kind: modifier, modifier: { kind: advantage, on: checks } }").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `resistance to a damage type plays as that resistance`() {
        // Given
        val expected = listOf<Passive>(Passive.Resistance(DamageType.Necrotic))

        // When
        val actual = aFeatureWithPassives("{ kind: modifier, modifier: { kind: resistance, damage: necrotic } }").passives

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a climb speed plays as one`() {
        // Given
        val expected = listOf<Passive>(Passive.ClimbSpeed)

        // When
        val actual = aFeatureWithPassives("{ kind: modifier, modifier: { kind: movementMode, mode: climb } }").passives

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fly speed is told by its mode`() {
        // Given
        val expected = listOf(NotPlayedYet("passives.0.modifier.mode", "fly"))

        // When
        val actual = aFeatureWithPassives("{ kind: modifier, modifier: { kind: movementMode, mode: fly } }").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a modifier only while bloodied is told and left out whole`() {
        // Given
        val expected = emptyList<Passive>() to listOf(NotPlayedYet("passives.0.bloodied", "bloodied"))

        // When
        val read = aFeatureWithPassives("{ kind: modifier, modifier: { kind: resistance, damage: fire }, bloodied: true }")
        val actual = read.passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `inspiration after each rest written plays once for each`() {
        // Given
        val expected = listOf<Passive>(Passive.InspirationAfterRest(Rest.Short), Passive.InspirationAfterRest(Rest.Long))

        // When
        val actual = aFeatureWithPassives("{ kind: restInspiration, rests: [short, long], allies: false }").passives

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `inspiration given to allies too is told`() {
        // Given
        val expected = emptyList<Passive>() to listOf(NotPlayedYet("passives.0.allies", "allies"))

        // When
        val read = aFeatureWithPassives("{ kind: restInspiration, rests: [long], allies: true }")
        val actual = read.passives to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }
}
