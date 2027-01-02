package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.damage.DamageTaken
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's passives play where they give it damage defences, Bonus Action tactics or dice with Advantage; any
// other passive, and one with a piece the rules do not play, is told and gives nothing.
class MonsterPassivesTest {
    // What 10 damage of each of [types] comes to for the stat block.
    private fun MonsterEntry.tenOf(vararg types: DamageType) =
        types.associateWith { type -> monster.damageResponse.taken(10, type) }

    @Test
    fun `resistance vulnerability immunity and absorbing each change the damage of their type`() {
        // Given
        val expected = mapOf(
            DamageType.Fire to DamageTaken.Hurt(5),
            DamageType.Cold to DamageTaken.Hurt(20),
            DamageType.Poison to DamageTaken.Hurt(0),
            DamageType.Lightning to DamageTaken.Healed(10),
            DamageType.Acid to DamageTaken.Hurt(10),
        )

        // When
        val actual = aMonsterWith(
            "passives: [{ kind: modifier, modifier: { kind: resistance, damage: fire } }, " +
                "{ kind: modifier, modifier: { kind: vulnerability, damage: cold } }, " +
                "{ kind: modifier, modifier: { kind: immunity, damage: poison } }, { kind: absorb, damage: [lightning] }]",
        ).tenOf(DamageType.Fire, DamageType.Cold, DamageType.Poison, DamageType.Lightning, DamageType.Acid)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a resistance only while bloodied is told and resists nothing`() {
        // Given
        val expected = listOf(NotPlayedYet("passives.0.bloodied", "bloodied")) to mapOf(DamageType.Fire to DamageTaken.Hurt(10))

        // When
        val read = aMonsterWith("passives: [{ kind: modifier, modifier: { kind: resistance, damage: fire }, bloodied: true }]")
        val actual = read.notPlayed to read.tenOf(DamageType.Fire)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a resistance and an immunity only against nonmagical attacks play against a nonmagical attack untold`() {
        // Given
        val expected = Pair(
            emptyList<NotPlayedYet>(),
            mapOf(DamageType.Slashing to DamageTaken.Hurt(5), DamageType.Piercing to DamageTaken.Hurt(0)),
        )

        // When
        val read = aMonsterWith(NONMAGICAL_DEFENCES)
        val actual = Pair(
            read.notPlayed,
            listOf(DamageType.Slashing, DamageType.Piercing).associateWith { read.monster.damageResponse.taken(10, it, nonmagicalAttack = true) },
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a resistance and an immunity only against nonmagical attacks leave damage from anything else whole`() {
        // Given
        val expected = mapOf(DamageType.Slashing to DamageTaken.Hurt(10), DamageType.Piercing to DamageTaken.Hurt(10))

        // When
        val actual = aMonsterWith(NONMAGICAL_DEFENCES).tenOf(DamageType.Slashing, DamageType.Piercing)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a resistance written as not only against nonmagical attacks resists every attack`() {
        // Given
        val expected = mapOf(DamageType.Slashing to DamageTaken.Hurt(5))

        // When
        val actual = aMonsterWith("passives: [{ kind: modifier, modifier: { kind: resistance, damage: slashing, nonmagical: false } }]")
            .tenOf(DamageType.Slashing)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each passive of a monster the rules do not play is told by its kind`() {
        // Given
        val rows = mapOf(
            "a modifier other than a damage defence is told by its kind" to ("passives: [{ kind: modifier, modifier: { kind: advantage, on: checks } }]" to listOf(NotPlayedYet("passives.0.modifier", "advantage"))),
            "severed limbs are told by their kind" to ("passives: [{ kind: severedLimbs, monster: 'a:monster/y' }]" to listOf(NotPlayedYet("passives.0", "severedLimbs"))),
            "extra dice on another occasion are told by it" to ("passives: [{ kind: extraDamage, dice: 1d4, when: always }]" to listOf(NotPlayedYet("passives.0.when", "always"))),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.eachRead { row -> aMonsterWith(row.first).notPlayed }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `bonus action tactics are those of every such passive`() {
        // Given
        val expected = setOf(Tactic.Disengage, Tactic.Hide, Tactic.Dash)

        // When
        val actual = aMonsterWith(
            "passives: [{ kind: bonusTactics, tactics: [disengage, hide] }, { kind: bonusTactics, tactics: [dash] }]",
        ).monster.bonusTactics

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus action tactic at half speed is told and gives no tactic`() {
        // Given
        val expected = listOf(NotPlayedYet("passives.0.half", "half")) to emptySet<Tactic>()

        // When
        val read = aMonsterWith("passives: [{ kind: bonusTactics, tactics: [dash], half: true }]")
        val actual = read.notPlayed to read.monster.bonusTactics

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `extra dice on a hit with advantage are dealt besides`() {
        // Given
        val expected = DiceExpression.of("2d4")

        // When
        val actual = aMonsterWith("passives: [{ kind: extraDamage, dice: 2d4, when: advantage }]").monster.advantageDamage

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `extra dice once a turn are told and dealt nowhere`() {
        // Given
        val expected = listOf(NotPlayedYet("passives.0.oncePerTurn", "oncePerTurn")) to null

        // When
        val read = aMonsterWith("passives: [{ kind: extraDamage, dice: 1d4, when: advantage, oncePerTurn: true }]")
        val actual = read.notPlayed to read.monster.advantageDamage

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second extra dice with advantage is told and the first dealt`() {
        // Given
        val expected = listOf(NotPlayedYet("passives", "extraDamage")) to DiceExpression.of("1d4")

        // When
        val read = aMonsterWith(
            "passives: [{ kind: extraDamage, dice: 1d4, when: advantage }, { kind: extraDamage, dice: 1d6, when: advantage }]",
        )
        val actual = read.notPlayed to read.monster.advantageDamage

        // Then
        assertEquals(expected, actual)
    }
}

private const val NONMAGICAL_DEFENCES = "passives: [{ kind: modifier, modifier: { kind: resistance, damage: slashing, nonmagical: true } }, " +
    "{ kind: modifier, modifier: { kind: immunity, damage: piercing, nonmagical: true } }]"
