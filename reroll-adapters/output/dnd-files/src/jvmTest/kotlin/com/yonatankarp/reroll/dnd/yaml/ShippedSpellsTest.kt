package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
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
    fun `each of these shipped spells plays as the rules read it`() {
        // Given
        val rows = mapOf(
            "mass healing word heals six allies by two d4 and one more a slot" to (
                "srd52:spell/mass-healing-word" to (
                    seen(
                        Spell(
                            spellId("mass-healing-word"), Spell.Level.of(3), 60,
                            Spell.Resolution.Automatic.Gives(
                                Spell.Side.Allies, Spell.Targets.Creatures(6),
                                Spell.Resolution.Automatic.Healing(DiceExpression.of("2d4"), DiceExpression.of("1d4")),
                            ),
                            Spell.CastingTime.BonusAction,
                            seen = true,
                        ),
                    )
                    )
                ),
            "hideous laughter leaves a foe failing its wisdom save prone and incapacitated while held, saving again on damage" to (
                "srd52:spell/hideous-laughter" to (
                    seen(
                        Spell(
                            spellId("hideous-laughter"), Spell.Level.of(1), 30,
                            Spell.Resolution.Save(
                                Ability.Wisdom,
                                Spell.Resolution.Save.OnFail.Afflicts(listOf(Condition.Prone, Condition.Incapacitated), savesOnDamage = true),
                                moreTargets = 1,
                            ),
                            concentration = 1,
                            seen = true,
                        ),
                    )
                    )
                ),
            "chill touch is a cantrip's melee spell attack of a d10 of necrotic that holds the target from healing" to (
                "srd52:spell/chill-touch" to (
                    seen(
                        Spell(
                            spellId("chill-touch"), Spell.Level.of(0), 5,
                            Spell.Resolution.Attack(
                                DiceExpression.of("1d10"), DamageType.Necrotic, DiceExpression.of("1d10"),
                                onHit = Spell.Resolution.Attack.OnHit.NoHealing,
                            ),
                        ),
                    )
                    )
                ),
            "shocking grasp is a cantrip's melee spell attack of a d8 of lightning that bars the target's opportunity attacks" to (
                "srd52:spell/shocking-grasp" to (
                    seen(
                        Spell(
                            spellId("shocking-grasp"), Spell.Level.of(0), 5,
                            Spell.Resolution.Attack(
                                DiceExpression.of("1d8"), DamageType.Lightning, DiceExpression.of("1d8"),
                                onHit = Spell.Resolution.Attack.OnHit.NoOpportunityAttacks,
                            ),
                        ),
                    )
                    )
                ),
            "chromatic orb is an attack of 3d8 of a type picked, a d8 more a slot, leaping 30 feet on matching dice" to (
                "srd52:spell/chromatic-orb" to (
                    seen(
                        Spell(
                            spellId("chromatic-orb"), Spell.Level.of(1), 90,
                            Spell.Resolution.Attack(
                                DiceExpression.of("3d8"), DamageType.Acid, null, DiceExpression.of("1d8"),
                                types = listOf(DamageType.Acid, DamageType.Cold, DamageType.Fire, DamageType.Lightning, DamageType.Poison, DamageType.Thunder),
                                leap = Spell.Resolution.Attack.Leap(30),
                            ),
                        ),
                    )
                    )
                ),
            "poison spray is a cantrip attack of a d12 of poison from thirty feet" to (
                "srd52:spell/poison-spray" to (
                    seen(
                        Spell(
                            spellId("poison-spray"), Spell.Level.of(0), 30,
                            Spell.Resolution.Attack(DiceExpression.of("1d12"), DamageType.Poison, DiceExpression.of("1d12")),
                        ),
                    )
                    )
                ),
            "ray of sickness is an attack of 2d8 poison that leaves the target poisoned" to (
                "srd52:spell/ray-of-sickness" to (
                    seen(
                        Spell(
                            spellId("ray-of-sickness"), Spell.Level.of(1), 60,
                            Spell.Resolution.Attack(
                                DiceExpression.of("2d8"), DamageType.Poison, null, DiceExpression.of("1d8"),
                                onHit = Spell.Resolution.Attack.OnHit.Afflicts(Condition.Poisoned),
                            ),
                        ),
                    )
                    )
                ),
            "entangle is a strength save in a cube of rough ground round a point within 90 feet, restraining until broken free with athletics, held a minute" to (
                "srd52:spell/entangle" to (
                    seen(
                        Spell(
                            spellId("entangle"), Spell.Level.of(1), 90,
                            Spell.Resolution.Save(
                                Ability.Strength,
                                Spell.Resolution.Save.OnFail.Afflicts(listOf(Condition.Restrained), breaksFree = Skill.Athletics),
                                Spell.Resolution.Save.RoughCube(20),
                            ),
                            concentration = 1,
                        ),
                    )
                    )
                ),
            "thunderwave is a constitution save in a cube from its caster against 2d8 thunder, halved on a success, pushing 10 feet on a failure, a d8 more a slot" to (
                "srd52:spell/thunderwave" to (
                    seen(
                        Spell(
                            spellId("thunderwave"), Spell.Level.of(1), 15,
                            Spell.Resolution.Save(
                                Ability.Constitution,
                                Spell.Resolution.Save.OnFail.Damages(
                                    DiceExpression.of("2d8"), DamageType.Thunder, null, Spell.Resolution.Save.OnFail.Damages.Rider.PushedAway(10),
                                    DiceExpression.of("1d8"), halved = true,
                                ),
                                Spell.Resolution.Save.Cube(15),
                            ),
                        ),
                    )
                    )
                ),
            "burning hands is a dexterity save in a 15 foot cone from its caster against 3d6 fire, halved on a success, a d6 more a slot" to (
                "srd52:spell/burning-hands" to (
                    seen(
                        Spell(
                            spellId("burning-hands"), Spell.Level.of(1), 15,
                            Spell.Resolution.Save(
                                Ability.Dexterity,
                                Spell.Resolution.Save.OnFail.Damages(DiceExpression.of("3d6"), DamageType.Fire, null, upcast = DiceExpression.of("1d6"), halved = true),
                                Spell.Resolution.Save.Cone(15),
                            ),
                        ),
                    )
                    )
                ),
            "cone of cold is a constitution save in a 60 foot cone from its caster against 8d8 cold, halved on a success, a d8 more a slot" to (
                "srd52:spell/cone-of-cold" to (
                    seen(
                        Spell(
                            spellId("cone-of-cold"), Spell.Level.of(5), 60,
                            Spell.Resolution.Save(
                                Ability.Constitution,
                                Spell.Resolution.Save.OnFail.Damages(DiceExpression.of("8d8"), DamageType.Cold, null, upcast = DiceExpression.of("1d8"), halved = true),
                                Spell.Resolution.Save.Cone(60),
                            ),
                        ),
                    )
                    )
                ),
            "lightning bolt is a dexterity save in a line 100 feet long and 5 wide from its caster against 8d6 lightning, halved on a success, a d6 more a slot" to (
                "srd52:spell/lightning-bolt" to (
                    seen(
                        Spell(
                            spellId("lightning-bolt"), Spell.Level.of(3), 100,
                            Spell.Resolution.Save(
                                Ability.Dexterity,
                                Spell.Resolution.Save.OnFail.Damages(DiceExpression.of("8d6"), DamageType.Lightning, null, upcast = DiceExpression.of("1d6"), halved = true),
                                Spell.Resolution.Save.Line(100, 5),
                            ),
                        ),
                    )
                    )
                ),
            "dissonant whispers is a wisdom save against 3d6 psychic, halved on a success, fleeing on a failure, a d6 more a slot" to (
                "srd52:spell/dissonant-whispers" to (
                    seen(
                        Spell(
                            spellId("dissonant-whispers"), Spell.Level.of(1), 60,
                            Spell.Resolution.Save(
                                Ability.Wisdom,
                                Spell.Resolution.Save.OnFail.Damages(
                                    DiceExpression.of("3d6"), DamageType.Psychic, null, Spell.Resolution.Save.OnFail.Damages.Rider.FleesWithItsReaction,
                                    DiceExpression.of("1d6"), halved = true,
                                ),
                            ),
                            seen = true,
                        ),
                    )
                    )
                ),
            "inflict wounds is a constitution save at a touch against 2d10 necrotic, halved on a success, a d10 more a slot" to (
                "srd52:spell/inflict-wounds" to (
                    seen(
                        Spell(
                            spellId("inflict-wounds"), Spell.Level.of(1), 5,
                            Spell.Resolution.Save(
                                Ability.Constitution,
                                Spell.Resolution.Save.OnFail.Damages(
                                    DiceExpression.of("2d10"), DamageType.Necrotic, null, upcast = DiceExpression.of("1d10"), halved = true,
                                ),
                            ),
                        ),
                    )
                    )
                ),
            "vicious mockery is a wisdom save against a d6 of psychic that leaves disadvantage on the next attack" to (
                "srd52:spell/vicious-mockery" to (
                    seen(
                        Spell(
                            spellId("vicious-mockery"), Spell.Level.of(0), 60,
                            Spell.Resolution.Save(
                                Ability.Wisdom,
                                Spell.Resolution.Save.OnFail.Damages(
                                    DiceExpression.of("1d6"), DamageType.Psychic, DiceExpression.of("1d6"),
                                    Spell.Resolution.Save.OnFail.Damages.Rider.DisadvantageOnItsNextAttack,
                                ),
                            ),
                        ),
                    )
                    )
                ),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.eachRead { row -> seen(shipped<SpellEntry>(row.first)) }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `command is a wisdom save whose failure leaves its caster to pick halt or grovel, at a foe more for each higher slot`() {
        // Given
        val expected = seen(
            Spell(
                spellId("command"), Spell.Level.of(1), 60,
                Spell.Resolution.Save(
                    Ability.Wisdom,
                    Spell.Resolution.Save.OnFail.Commanded(
                        listOf(Spell.Resolution.Save.OnFail.Commanded.Command.Halt, Spell.Resolution.Save.OnFail.Commanded.Command.Grovel),
                    ),
                    moreTargets = 1,
                ),
                seen = true,
            ),
        )

        // When
        val actual = seen(shipped<SpellEntry>("srd52:spell/command"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `polymorph is a wisdom save at a foe whose failure gives it a beast's form of its challenge rating or lower, held with concentration`() {
        // Given
        val expected = seen(
            Spell(
                spellId("polymorph"), Spell.Level.of(4), 60,
                Spell.Resolution.Save(Ability.Wisdom, Spell.Resolution.Save.OnFail.Polymorphs(setOf(CreatureType.Beast), setOf(Kept.Type))),
                seen = true,
                concentration = 60,
            ),
        )

        // When
        val actual = seen(shipped<SpellEntry>("srd52:spell/polymorph"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `true polymorph, whose forms are any, does not play`() {
        // Given
        val expected = null

        // When
        val actual = shipped<SpellEntry>("srd52:spell/true-polymorph").spell

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `command's approach, flee and drop are told`() {
        // Given
        val expected = listOf(
            NotPlayedYet("activation.resolution.onFail.3.modifier", "compelled"),
            NotPlayedYet("activation.resolution.onFail.4.modifier", "compelled"),
            NotPlayedYet("activation.resolution.onFail.5", "drop"),
        )

        // When
        val actual = shipped<SpellEntry>("srd52:spell/command").notPlayed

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
    fun `eldritch blast tells nothing`() {
        // Given
        val expected = emptyList<NotPlayedYet>()

        // When
        val actual = shipped<SpellEntry>("srd52:spell/eldritch-blast").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `chill touch and shocking grasp tell nothing`() {
        // Given
        val expected = listOf(emptyList<NotPlayedYet>(), emptyList())

        // When
        val actual = listOf("chill-touch", "shocking-grasp").map { shipped<SpellEntry>("srd52:spell/$it").notPlayed }

        // Then
        assertEquals(expected, actual)
    }
}
