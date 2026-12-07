package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.ScalingKey

// The Rogue's features of plugins/rules/srd52 (features/core.yaml) through level 3, as far as the rules read them.

/** Sneak Attack: once a turn, as many d6s as the sneakAttackD6 scaling number on a hit it opens. */
val SNEAK_ATTACK = Feature(
    featureId("sneak-attack"),
    "Sneak Attack",
    listOf(Passive.SneakAttack(Amount.Rolled(DiceExpression.of("1d6"), ScalingKey.of("sneakAttackD6")))),
    null,
    emptyList(),
)

/** Cunning Action: Dash, Disengage or Hide as a Bonus Action. */
val CUNNING_ACTION = Feature(
    featureId("cunning-action"),
    "Cunning Action",
    listOf(Passive.BonusTactics(setOf(Tactic.Dash, Tactic.Disengage, Tactic.Hide))),
    null,
    emptyList(),
)

/** Steady Aim: as a Bonus Action before moving, Advantage on the next attack and no moving until the turn ends. */
val STEADY_AIM = Feature(
    featureId("steady-aim"),
    "Steady Aim",
    emptyList(),
    null,
    listOf(
        Feature.Activation(
            Feature.Activation.Cost.BonusAction, null, Feature.Activation.Effect.SteadyAim, null, Feature.Activation.Reach.Itself,
        ),
    ),
)
