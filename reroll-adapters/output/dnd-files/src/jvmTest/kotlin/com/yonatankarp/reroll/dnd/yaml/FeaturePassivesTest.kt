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
    fun `each passive the rules play is read as it is written`() {
        // Given
        val rows = mapOf(
            "a bonus to armour class while wearing armour plays as that bonus" to ("{ kind: modifier, modifier: { kind: bonus, to: ac, amount: { bonus: { base: 2 } }, armor: any } }" to listOf<Passive>(Passive.ArmorClassInArmor(2))),
            "a flat bonus to speed plays as more feet" to ("{ kind: modifier, modifier: { kind: bonus, to: speed, amount: { bonus: { base: 10 } } } }" to listOf<Passive>(Passive.SpeedBonus(10))),
            "advantage on checks with two skills plays as one passive for each in the order written" to ("{ kind: modifier, modifier: { kind: advantage, on: checks, skills: [stealth, athletics] } }" to listOf<Passive>(Passive.AdvantageOnChecks(Skill.Stealth), Passive.AdvantageOnChecks(Skill.Athletics))),
            "resistance to a damage type plays as that resistance" to ("{ kind: modifier, modifier: { kind: resistance, damage: necrotic } }" to listOf<Passive>(Passive.Resistance(DamageType.Necrotic))),
            "a climb speed plays as one" to ("{ kind: modifier, modifier: { kind: movementMode, mode: climb } }" to listOf<Passive>(Passive.ClimbSpeed)),
            "a swim speed plays as one" to ("{ kind: modifier, modifier: { kind: movementMode, mode: swim } }" to listOf<Passive>(Passive.SwimSpeed)),
            "breathing underwater plays as it" to ("{ kind: modifier, modifier: { kind: waterBreathing } }" to listOf<Passive>(Passive.WaterBreathing)),
            "attacks made magical with weapons play as that scope" to ("{ kind: modifier, modifier: { kind: magicalAttacks, with: weapons } }" to listOf<Passive>(Passive.MagicalAttacks(Passive.MagicalAttacks.Scope.Weapons))),
            "attacks made magical with unarmedStrike play as that scope" to ("{ kind: modifier, modifier: { kind: magicalAttacks, with: unarmedStrike } }" to listOf<Passive>(Passive.MagicalAttacks(Passive.MagicalAttacks.Scope.UnarmedStrike))),
            "attacks made magical with naturalWeapons play as that scope" to ("{ kind: modifier, modifier: { kind: magicalAttacks, with: naturalWeapons } }" to listOf<Passive>(Passive.MagicalAttacks(Passive.MagicalAttacks.Scope.NaturalWeapons))),
            "attacks made magical with ammunition play as that scope" to ("{ kind: modifier, modifier: { kind: magicalAttacks, with: ammunition } }" to listOf<Passive>(Passive.MagicalAttacks(Passive.MagicalAttacks.Scope.Ammunition))),
            "attacks made magical with bowArrows play as that scope" to ("{ kind: modifier, modifier: { kind: magicalAttacks, with: bowArrows } }" to listOf<Passive>(Passive.MagicalAttacks(Passive.MagicalAttacks.Scope.BowArrows))),
            "inspiration after each rest written plays once for each" to ("{ kind: restInspiration, rests: [short, long], allies: false }" to listOf<Passive>(Passive.InspirationAfterRest(Rest.Short), Passive.InspirationAfterRest(Rest.Long))),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.eachRead { row -> aFeatureWithPassives(row.first).passives }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `attacks made magical with a scope the rules do not know are told by their scope and left out`() {
        // Given
        val scopes = listOf("kenseiWeapons", "formOfTheBeast", "anythingElse")
        val expected = scopes.associateWith { emptyList<Passive>() to listOf(NotPlayedYet("passives.0.modifier.with", it)) }

        // When
        val actual = scopes.associateWith { scope ->
            val read = aFeatureWithPassives("{ kind: modifier, modifier: { kind: magicalAttacks, with: $scope } }")
            read.passives to read.notPlayed
        }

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
    fun `each passive the rules do not play is told by what it is`() {
        // Given
        val rows = mapOf(
            "a bonus to every check with no skill named is told by what it is added to" to ("{ kind: modifier, modifier: { kind: bonus, to: checks, amount: { bonus: { base: 1 } } } }" to listOf(NotPlayedYet("passives.0.modifier.to", "checks"))),
            "a bonus to saves is told by what it is added to" to ("{ kind: modifier, modifier: { kind: bonus, to: saves, amount: { bonus: { base: 1 } } } }" to listOf(NotPlayedYet("passives.0.modifier.to", "saves"))),
            "advantage on every check with no skill named is told" to ("{ kind: modifier, modifier: { kind: advantage, on: checks } }" to listOf(NotPlayedYet("passives.0.modifier", "advantage"))),
            "a fly speed is told by its mode" to ("{ kind: modifier, modifier: { kind: movementMode, mode: fly } }" to listOf(NotPlayedYet("passives.0.modifier.mode", "fly"))),
            "a die added to checks with a skill, with no bonus, is told by its dice" to ("{ kind: modifier, modifier: { kind: bonus, to: checks, skill: insight, amount: { dice: 1d4 } } }" to listOf(NotPlayedYet("passives.0.modifier.amount.dice", "dice"))),
            "a die of a scaling size added to checks is told by its dice and its size" to ("{ kind: modifier, modifier: { kind: bonus, to: checks, skill: insight, amount: { dice: 1d4, dieSize: intuitionDie } } }" to listOf(NotPlayedYet("passives.0.modifier.amount.dice", "dice"), NotPlayedYet("passives.0.modifier.amount.dieSize", "dieSize"))),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.eachRead { row -> aFeatureWithPassives(row.first).notPlayed }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `a die added to checks with a skill is left out`() {
        // Given
        val expected = emptyList<Any>()

        // When
        val actual = aFeatureWithPassives(
            "{ kind: modifier, modifier: { kind: bonus, to: checks, skill: insight, amount: { dice: 1d4 } } }",
        ).passives.map(::seen)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a die added to checks beside a bonus is left out`() {
        // Given
        val expected = emptyList<Any>()

        // When
        val actual = aFeatureWithPassives(
            "{ kind: modifier, modifier: { kind: bonus, to: checks, skill: insight, amount: { dice: 1d4, bonus: { base: 1 } } } }",
        ).passives.map(::seen)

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
