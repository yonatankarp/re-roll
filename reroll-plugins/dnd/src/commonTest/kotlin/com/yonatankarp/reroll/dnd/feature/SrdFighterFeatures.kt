package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.kernel.content.ContentId

// The Fighter's features of plugins/rules/srd52 (features/core.yaml) through level 3, and the Champion's, as far as the
// rules read them.

private val FIGHTER_CLASS = requireNotNull(ContentId.parse("srd52:class/fighter"))

/** Uses counted in [pool], as many as the class's [key] scaling number, recharged as [recharges] say. */
private fun usesBy(pool: String, key: String, recharges: Map<Rest, Feature.Uses.Recharge>) =
    Feature.Uses(Pool.of(pool), Formula(0, listOf(Formula.Term.Scaling(ScalingKey.of(key))), null), recharges)

/**
 * Second Wind: as a Bonus Action, regain 1d10 plus the Fighter level in Hit Points. Its uses are the secondWind scaling
 * number; one comes back on a Short Rest and all on a Long Rest.
 */
val SECOND_WIND = Feature(
    featureId("second-wind"),
    "Second Wind",
    emptyList(),
    usesBy("second-wind", "secondWind", mapOf(Rest.Short to Feature.Uses.Recharge.One, Rest.Long to Feature.Uses.Recharge.All)),
    listOf(
        Feature.Activation(
            Feature.Activation.Cost.BonusAction,
            Pool.of("second-wind"),
            Feature.Activation.Effect.Heal(
                Amount(
                    Amount.Rolled(DiceExpression.of("1d10"), null),
                    Formula(0, listOf(Formula.Term.ClassLevel(FIGHTER_CLASS, Formula.Term.ClassLevel.Portion.Whole, 1)), null),
                ),
            ),
            null,
            Feature.Activation.Reach.Itself,
        ),
    ),
)

/**
 * Action Surge: one more action on the Fighter's turn, once a turn. Its uses are the actionSurge scaling number, all
 * back on either rest.
 */
val ACTION_SURGE = Feature(
    featureId("action-surge"),
    "Action Surge",
    emptyList(),
    usesBy("action-surge", "actionSurge", mapOf(Rest.Short to Feature.Uses.Recharge.All, Rest.Long to Feature.Uses.Recharge.All)),
    listOf(
        Feature.Activation(
            Feature.Activation.Cost.Free, Pool.of("action-surge"), Feature.Activation.Effect.ExtraAction, null,
            Feature.Activation.Reach.Itself,
        ),
    ),
)

/** Tactical Mind: a use of Second Wind adds 1d10 to a failed check, kept when the check still fails. */
val TACTICAL_MIND = Feature(
    featureId("tactical-mind"),
    "Tactical Mind",
    listOf(Passive.RescuedCheck(DiceExpression.of("1d10"), Pool.of("second-wind"))),
    null,
    emptyList(),
)

/** Remarkable Athlete, the Champion's: Advantage on Initiative and on Strength (Athletics) checks. */
val REMARKABLE_ATHLETE = Feature(
    featureId("remarkable-athlete"),
    "Remarkable Athlete",
    listOf(Passive.InitiativeAdvantage, Passive.AdvantageOnChecks(Skill.Athletics)),
    null,
    emptyList(),
)
