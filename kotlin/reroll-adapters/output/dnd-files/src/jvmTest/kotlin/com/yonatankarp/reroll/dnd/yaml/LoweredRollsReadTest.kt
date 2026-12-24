package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A failed save that takes dice off the creature's attack rolls or saves while its caster concentrates, as Bane's,
// plays on the foes its caster chooses; dice it adds, dice off any other roll, beside anything else a failure does, or
// for longer than Concentration holds, are told and the spell does not play.

private fun offRolls(to: String, more: String = "", lasts: String = "{ concentration: true, minutes: 1 }") =
    "{ kind: modifier, modifier: { kind: bonus, to: $to, amount: { dice: 1d4 }$more }, duration: $lasts }"

private val OFF_ATTACKS = offRolls("attacks", ", subtract: true")

private val OFF_SAVES = offRolls("saves", ", subtract: true")

/** A level 1 spell held a minute whose Charisma save, made by [targeting], fails as [onFail] says, with [more] keys. */
private fun aBaningSpell(onFail: String, targeting: String = "{ creatures: 3, range: 30, side: enemy }", more: String = "") =
    aSpellWith(
        "level: 1, duration: { concentration: true, minutes: 1 }, activation: { cost: [action, slot], targeting: $targeting, " +
            "resolution: { kind: save, ability: cha, dc: { add: [{ kind: spellSaveDc }] }, onFail: [$onFail]$more } }",
    )

class LoweredRollsReadTest {
    @Test
    fun `a d4 off attack rolls and one off saves play as one failure modifying both`() {
        // Given
        val expected = Spell.Resolution.Save.OnFail.Modifies(
            listOf(
                RollBonus(RollBonus.Roll.AttackRolls, DiceExpression.of("1d4"), subtracts = true),
                RollBonus(RollBonus.Roll.SavingThrows, DiceExpression.of("1d4"), subtracts = true),
            ),
        )

        // When
        val actual = (aBaningSpell("$OFF_ATTACKS, $OFF_SAVES").spell?.resolves as? Spell.Resolution.Save)?.onFail

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the foes it names are chosen apart, none kept near another, and a higher slot adds none unwritten`() {
        // Given
        val expected = Triple<Int?, Spell.Resolution.Save.Together?, Int?>(3, null, 0)

        // When
        val save = aBaningSpell(OFF_ATTACKS).spell?.resolves as? Spell.Resolution.Save
        val actual = Triple(save?.targets, save?.together, save?.moreTargets)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each failure taking dice off rolls the rules do not play is told and the spell does not play`() {
        // Given
        val rows = mapOf(
            "dice added to the foe's attack rolls are told whole" to
                (aBaningSpell(offRolls("attacks")) to listOf(NotPlayedYet("activation.resolution.onFail.0.modifier", "bonus"))),
            "dice off ability checks are told at what they come off" to
                (aBaningSpell(offRolls("checks", ", subtract: true")) to listOf(NotPlayedYet("activation.resolution.onFail.0.modifier.to", "checks"))),
            "dice off rolls for minutes whatever the caster does are told at their duration" to
                (aBaningSpell(offRolls("attacks", ", subtract: true", "{ minutes: 1 }")) to listOf(NotPlayedYet("activation.resolution.onFail.0.duration", "duration"))),
            "dice off rolls beside a condition are told at the failure" to
                (aBaningSpell("$OFF_ATTACKS, { kind: applyCondition, condition: paralyzed, duration: { concentration: true, minutes: 1 }, repeatSave: true }") to listOf(NotPlayedYet("activation.resolution.onFail", "onFail"))),
            "two dice off the same kind of roll are told at the failure" to
                (aBaningSpell("$OFF_ATTACKS, $OFF_ATTACKS") to listOf(NotPlayedYet("activation.resolution.onFail", "onFail"))),
            "foes of some peoples spared the save are told at the edges" to
                (aBaningSpell(OFF_ATTACKS, more = ", edges: [{ creatureTypes: [elf], roll: succeed }]") to listOf(NotPlayedYet("activation.resolution.edges", "edges"))),
            "dice off the rolls of allies are told at the targeting" to
                (aBaningSpell(OFF_ATTACKS, "{ creatures: 3, range: 30, side: ally }") to listOf(NotPlayedYet("activation.targeting", "targeting"))),
        )
        val expected = rows.mapValues { (_, row) -> row.second to null }

        // When
        val actual = rows.mapValues { (_, row) -> row.first.notPlayed.drop(1) to row.first.spell }

        // Then
        assertEquals(expected, actual)
    }
}
