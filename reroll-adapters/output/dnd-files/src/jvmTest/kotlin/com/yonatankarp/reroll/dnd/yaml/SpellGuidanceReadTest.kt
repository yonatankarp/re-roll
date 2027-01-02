package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell adding dice to checks with a skill its caster picks plays as a gift of its own, held with Concentration. One
// with no pick, a pick of anything else, or a pick beside another modifier is told and does not play.

private const val GUIDING = "level: 0, duration: { concentration: true, minutes: 1 }, activation: { cost: [action], targeting: { creatures: 1, range: touch, side: ally }, resolution: { kind: automatic, damage: [], effects: [{ kind: modifier, modifier: { kind: bonus, to: checks, amount: { dice: 1d4 } }, duration: { concentration: true, minutes: 1 }, pick: [stealth, perception] }] } }"
private const val THE_EFFECT = "activation.resolution.effects.0"

class SpellGuidanceReadTest {
    @Test
    fun `the shipped guidance adds a d4 to an ally's checks with one of the eighteen skills`() {
        // Given: the skills in the order the SRD's entry lists them
        val expected = listOf(
            "gives", Spell.Side.Allies,
            DiceExpression.of("1d4") to listOf(
                Skill.Athletics, Skill.Acrobatics, Skill.Stealth, Skill.Perception, Skill.Medicine, Skill.Arcana, Skill.History,
                Skill.Investigation, Skill.Nature, Skill.Religion, Skill.AnimalHandling, Skill.Insight, Skill.Survival,
                Skill.Deception, Skill.Intimidation, Skill.Performance, Skill.Persuasion, Skill.SleightOfHand,
            ),
        )

        // When
        val actual = shipped<SpellEntry>("srd52:spell/guidance").spell?.let { seen(it).resolves }?.let { listOf(it[0], it[1], it[3]) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing of the shipped guidance is told`() {
        // Given
        val expected = emptyList<NotPlayedYet>()

        // When
        val actual = shipped<SpellEntry>("srd52:spell/guidance").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each bonus to checks the rules do not play is told where it is written and its spell does not play`() {
        // Given
        val rows = mapOf(
            "a bonus to every check is told at its modifier" to
                (GUIDING.replace(", pick: [stealth, perception]", "") to listOf(NotPlayedYet("$THE_EFFECT.modifier", "modifier"))),
            "a skill listed twice is told at its pick" to
                (GUIDING.replace("[stealth, perception]", "[stealth, stealth]") to listOf(NotPlayedYet("$THE_EFFECT.pick", "pick"))),
            "a pick beside a bonus to saves is told at its pick" to
                (GUIDING.replace("to: checks", "to: saves") to listOf(NotPlayedYet("$THE_EFFECT.pick", "pick"))),
            "one under an option is told at its option" to
                (GUIDING.replace(", pick:", ", option: guided, pick:") to listOf(NotPlayedYet("$THE_EFFECT.option", "option"))),
            "one lasting with no concentration is told at its effects" to
                (GUIDING.replace("duration: { concentration: true, minutes: 1 }", "duration: { minutes: 1 }") to listOf(NotPlayedYet("activation.resolution.effects", "effects"))),
        )
        val expected = rows.mapValues { (_, row) -> row.second to false }

        // When
        val actual = rows.eachRead { row -> aSpellWith(row.first).let { it.notPlayed to (it.spell != null) } }

        // Then
        assertRows(expected, actual)
    }
}
