package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.spellcasting.CantripTier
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
    fun `hideous laughter leaves a foe failing its wisdom save prone and incapacitated while held, saving again on damage`() {
        // Given
        val expected = seen(
            Spell(
                spellId("hideous-laughter"), Spell.Level.of(1), 30,
                Spell.Resolution.Save(
                    Ability.Wisdom,
                    Spell.Resolution.Save.OnFail.Afflicts(listOf(Condition.Prone, Condition.Incapacitated), savesOnDamage = true),
                ),
                concentration = 1,
            ),
        )

        // When
        val actual = seen(shipped<SpellEntry>("srd52:spell/hideous-laughter"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hideous laughter's added target for each higher slot is told`() {
        // Given
        val expected = listOf(NotPlayedYet("upcast.perSlotLevel", "addTargets"))

        // When
        val actual = shipped<SpellEntry>("srd52:spell/hideous-laughter").notPlayed.drop(2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `chill touch is a cantrip's melee spell attack of a d10 of necrotic that holds the target from healing`() {
        // Given
        val expected = seen(
            Spell(
                spellId("chill-touch"), Spell.Level.of(0), 5,
                Spell.Resolution.Attack(
                    DiceExpression.of("1d10"), DamageType.Necrotic, DiceExpression.of("1d10"),
                    onHit = Spell.Resolution.Attack.OnHit.NoHealing,
                ),
            ),
        )

        // When
        val actual = seen(shipped<SpellEntry>("srd52:spell/chill-touch"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shocking grasp is a cantrip's melee spell attack of a d8 of lightning that bars the target's opportunity attacks`() {
        // Given
        val expected = seen(
            Spell(
                spellId("shocking-grasp"), Spell.Level.of(0), 5,
                Spell.Resolution.Attack(
                    DiceExpression.of("1d8"), DamageType.Lightning, DiceExpression.of("1d8"),
                    onHit = Spell.Resolution.Attack.OnHit.NoOpportunityAttacks,
                ),
            ),
        )

        // When
        val actual = seen(shipped<SpellEntry>("srd52:spell/shocking-grasp"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `eldritch blast is a cantrip's spell attack of a d10 of force from 120 feet, one beam more at each tier`() {
        // Given
        val expected = listOf(1, 2, 3, 4) to seen(
            Spell(
                spellId("eldritch-blast"), Spell.Level.of(0), 120,
                Spell.Resolution.Attack(DiceExpression.of("1d10"), DamageType.Force, null, beams = 1, moreBeams = 1),
            ),
        )

        // When
        val blast = shipped<SpellEntry>("srd52:spell/eldritch-blast")
        val actual = CantripTier.entries.map { tier -> blast.spell?.beamsAt(tier) } to seen(blast)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `eldritch blast tells nothing but its school and components`() {
        // Given
        val expected = emptyList<NotPlayedYet>()

        // When
        val actual = shipped<SpellEntry>("srd52:spell/eldritch-blast").notPlayed.drop(2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `chill touch and shocking grasp tell nothing but their school and components`() {
        // Given
        val expected = listOf(emptyList<NotPlayedYet>(), emptyList())

        // When
        val actual = listOf("chill-touch", "shocking-grasp").map { shipped<SpellEntry>("srd52:spell/$it").notPlayed.drop(2) }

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
