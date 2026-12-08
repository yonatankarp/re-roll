package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.rest.Rest

// The Sorcerer's Innate Sorcery of plugins/rules/srd52 (features/sorcerer.yaml), as far as the rules read it.

/**
 * Innate Sorcery: as a Bonus Action, for 1 minute, Advantage on the attack rolls of the sorcerer's spells and 1 more to
 * their save DC. Two uses, all back on a Long Rest.
 */
val INNATE_SORCERY = Feature(
    featureId("innate-sorcery"),
    "Innate Sorcery",
    emptyList(),
    Feature.Uses(Pool.of("innate-sorcery"), Formula(2, emptyList(), null), mapOf(Rest.Long to Feature.Uses.Recharge.All)),
    listOf(
        Feature.Activation(
            Feature.Activation.Cost.BonusAction,
            Pool.of("innate-sorcery"),
            Feature.Activation.Effect.Lasting(
                listOf(
                    Feature.Activation.Effect.Lasting.Change.AdvantageOnSpellAttacks,
                    Feature.Activation.Effect.Lasting.Change.SpellSaveDcBonus(Formula(1, emptyList(), null)),
                ),
                minutes = 1, endsConcentration = false, extended = false,
            ),
            null,
            Feature.Activation.Reach.Itself,
        ),
    ),
)
