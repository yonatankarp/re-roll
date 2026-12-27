package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.kernel.content.ContentId

// The Paladin's Lay On Hands of plugins/rules/srd52 (features/paladin.yaml), as far as the rules read it.

private val PALADIN_CLASS = requireNotNull(ContentId.parse("srd52:class/paladin"))

/** The pool of Lay On Hands' healing. */
val LAY_ON_HANDS_POOL = Pool.of("lay-on-hands")

/**
 * Lay On Hands: a pool of five times the Paladin level, all back on a Long Rest. As a Bonus Action, a creature of the
 * paladin's side it touches, itself included, regains Hit Points from the pool; or, for 5 from the pool, its Poisoned
 * condition ends.
 */
val LAY_ON_HANDS = Feature(
    featureId("lay-on-hands"),
    "Lay On Hands",
    emptyList(),
    Feature.Uses(
        LAY_ON_HANDS_POOL,
        Formula(0, listOf(Formula.Term.ClassLevel(PALADIN_CLASS, Formula.Term.ClassLevel.Portion.Whole, 5)), null),
        mapOf(Rest.Long to Feature.Uses.Recharge.All),
    ),
    listOf(
        Feature.Activation(
            Feature.Activation.Cost.BonusAction, emptyList(), Feature.Activation.Effect.PoolHeal(LAY_ON_HANDS_POOL), null,
            Feature.Activation.Reach.Ally(5),
        ),
        Feature.Activation(
            Feature.Activation.Cost.BonusAction, listOf(Feature.Activation.Spend(LAY_ON_HANDS_POOL, 5)),
            Feature.Activation.Effect.EndConditions(setOf(Condition.Poisoned)), "Poisoned", Feature.Activation.Reach.Ally(5),
        ),
    ),
)
