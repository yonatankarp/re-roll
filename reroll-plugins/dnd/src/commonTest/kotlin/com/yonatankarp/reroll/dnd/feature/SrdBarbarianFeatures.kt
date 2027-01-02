package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.dnd.rest.Rest

// The Barbarian's Rage and Reckless Attack of plugins/rules/srd52 (features/barbarian.yaml), as far as the rules read them.

private val RAGE_CHANGES = listOf(
    Feature.Activation.Effect.Lasting.Change.Resistance(DamageType.Bludgeoning),
    Feature.Activation.Effect.Lasting.Change.Resistance(DamageType.Piercing),
    Feature.Activation.Effect.Lasting.Change.Resistance(DamageType.Slashing),
    Feature.Activation.Effect.Lasting.Change.DamageBonus(
        Ability.Strength,
        Formula(0, listOf(Formula.Term.Scaling(ScalingKey.of("rageDamage"))), null),
    ),
    Feature.Activation.Effect.Lasting.Change.AdvantageOnChecks(Ability.Strength),
    Feature.Activation.Effect.Lasting.Change.AdvantageOnSaves(Ability.Strength),
    Feature.Activation.Effect.Lasting.Change.NoSpells,
)

/**
 * Rage: as a Bonus Action, for 10 minutes, Resistance to Bludgeoning, Piercing and Slashing damage, the rageDamage
 * scaling number more damage on Strength weapon attacks, Advantage on Strength checks and saving throws, and no spells;
 * it ends the barbarian's Concentration. Its uses are the rages scaling number; one comes back on a Short Rest and all
 * on a Long Rest.
 */
val RAGE = Feature(
    featureId("rage"),
    "Rage",
    emptyList(),
    Feature.Uses(
        Pool.of("rage"),
        Formula(0, listOf(Formula.Term.Scaling(ScalingKey.of("rages"))), null),
        mapOf(Rest.Short to Feature.Uses.Recharge.One, Rest.Long to Feature.Uses.Recharge.All),
    ),
    listOf(
        Feature.Activation(
            Feature.Activation.Cost.BonusAction,
            Pool.of("rage"),
            Feature.Activation.Effect.Lasting(RAGE_CHANGES, minutes = 10, endsConcentration = true, extended = true),
            null,
            Feature.Activation.Reach.Itself,
        ),
    ),
)

/**
 * Reckless Attack: decided before the first attack roll of the turn, Advantage on attack rolls with Strength and on
 * attack rolls against the barbarian, until its next turn starts.
 */
val RECKLESS_ATTACK = Feature(
    featureId("reckless-attack"),
    "Reckless Attack",
    emptyList(),
    null,
    listOf(
        Feature.Activation(
            Feature.Activation.Cost.Free,
            null,
            Feature.Activation.Effect.Lasting(
                listOf(
                    Feature.Activation.Effect.Lasting.Change.AdvantageOnAttacks(Ability.Strength),
                    Feature.Activation.Effect.Lasting.Change.OpenToAttacks,
                ),
                minutes = null, endsConcentration = false, extended = false,
            ),
            null,
            Feature.Activation.Reach.Itself,
        ),
    ),
)
