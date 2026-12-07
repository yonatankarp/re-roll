package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A shipped spell no rule is tested with plays as the SRD writes it when it is of a shape the rules play, and is told when not.
class ShippedSpellsTest {
    @Test
    fun `mass healing word heals six allies by two d4 and one more a slot`() {
        // Given
        val expected = seen(
            Spell(
                spellId("mass-healing-word"), Spell.Level.of(3), 60,
                Spell.Resolution.Automatic(
                    Spell.Side.Allies, Spell.Targets.Creatures(6), null, emptyList(),
                    healing = Spell.Resolution.Automatic.Healing(DiceExpression.of("2d4"), DiceExpression.of("1d4")),
                ),
                Spell.CastingTime.BonusAction,
            ),
        )

        // When
        val actual = seen(shipped<SpellEntry>("srd52:spell/mass-healing-word"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `chill touch, a melee spell attack, is told and does not play`() {
        // Given
        val expected = listOf(
            NotPlayedYet("activation.resolution.onHit.0.modifier", "noHealing"),
            NotPlayedYet("activation.targeting.range", "touch"),
            NotPlayedYet("cantrip.perTier", "addDice"),
        ) to null

        // When
        val actual = shipped<SpellEntry>("srd52:spell/chill-touch").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shocking grasp, a melee spell attack, is told and does not play`() {
        // Given
        val expected = listOf(
            NotPlayedYet("activation.resolution.onHit.0.modifier", "actionLimit"),
            NotPlayedYet("activation.targeting.range", "touch"),
            NotPlayedYet("cantrip.perTier", "addDice"),
        ) to null

        // When
        val actual = shipped<SpellEntry>("srd52:spell/shocking-grasp").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `poison spray is a cantrip attack of a d12 of poison from thirty feet`() {
        // Given
        val expected = seen(
            Spell(
                spellId("poison-spray"), Spell.Level.of(0), 30,
                Spell.Resolution.Attack(DiceExpression.of("1d12"), DamageType.Poison, DiceExpression.of("1d12")),
            ),
        )

        // When
        val actual = seen(shipped<SpellEntry>("srd52:spell/poison-spray"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `vicious mockery is a wisdom save against a d6 of psychic, its disadvantage left off`() {
        // Given
        val expected = seen(
            Spell(
                spellId("vicious-mockery"), Spell.Level.of(0), 60,
                Spell.Resolution.Save(
                    Ability.Wisdom,
                    Spell.Resolution.Save.OnFail.Damages(DiceExpression.of("1d6"), DamageType.Psychic, DiceExpression.of("1d6")),
                ),
            ),
        )

        // When
        val actual = seen(shipped<SpellEntry>("srd52:spell/vicious-mockery"))

        // Then
        assertEquals(expected, actual)
    }
}
