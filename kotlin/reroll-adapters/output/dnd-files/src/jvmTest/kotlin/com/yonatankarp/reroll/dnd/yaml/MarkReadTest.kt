package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A mark read from a spell: dice of one type the caster's hits on a foe deal more while it concentrates, as Hunter's
// Mark leaves, moving with the Bonus Action as the spell's lasting action says. Dealt by the bearer's side, by the
// bearer on every hit, only on some hits, or lasting without Concentration, it is told and the spell does not play.

private fun aMarkWith(modifier: String, duration: String = "{ concentration: true, minutes: 60 }") =
    aSpellWith(
        "level: 1, duration: { concentration: true, minutes: 60 }, activation: { cost: [bonusAction, slot], " +
            "targeting: { creatures: 1, range: 90, side: enemy }, resolution: { kind: automatic, damage: [], effects: [" +
            "{ kind: modifier, duration: $duration, modifier: { kind: hitDamage, $modifier } }] } }",
    )

private const val THE_CASTERS = "dealtBy: caster, damage: { amount: { dice: 1d6 }, type: force }"

class MarkReadTest {
    @Test
    fun `hunter's mark marks one foe within ninety feet with 1d6 force for an hour of concentration`() {
        // Given
        val expected = seen(
            Spell(
                spellId("hunter-s-mark"), Spell.Level.of(1), 90,
                Spell.Resolution.Automatic.Gives(
                    Spell.Side.Foes, Spell.Targets.Creatures(1),
                    Spell.Resolution.Automatic.Mark(DiceExpression.of("1d6"), DamageType.Force, moves = true),
                ),
                Spell.CastingTime.BonusAction,
                concentration = 60,
                seen = true,
            ),
        )

        // When
        val actual = seen(shipped<SpellEntry>("srd52:spell/hunter-s-mark"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mark of the caster's hits plays`() {
        // Given
        val expected = Spell.Resolution.Automatic.Mark(DiceExpression.of("1d6"), DamageType.Force)

        // When
        val actual = aMarkWith(THE_CASTERS).spell?.let { seen(it).resolves.last() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mark the bearer's side deals is told at who deals it`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects.0.modifier.dealtBy", "side")) to null

        // When
        val actual = aMarkWith("dealtBy: side, damage: { amount: { dice: 1d6 }, type: force }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mark on weapon hits alone is told`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects.0.modifier.weaponOnly", "weaponOnly")) to null

        // When
        val actual = aMarkWith("$THE_CASTERS, weaponOnly: true").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mark lasting minutes without concentration is told at the effects`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects", "effects")) to null

        // When
        val actual = aMarkWith(THE_CASTERS, "{ minutes: 60 }").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hunter's mark tells its longer hours from higher slots`() {
        // Given
        val expected = listOf(NotPlayedYet("upcast.perSlotLevel.durations", "durations"))

        // When
        val actual = shipped<SpellEntry>("srd52:spell/hunter-s-mark").notPlayed.drop(2)

        // Then
        assertEquals(expected, actual)
    }
}
