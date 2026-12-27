package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.rest.Rest

// The Monk's Focus of plugins/rules/srd52 (features/monk.yaml) as far as the rules read its focused ways: Patient
// Defense and Step of the Wind for a Focus Point. Its Flurry of Blows, and the free Bonus Action Disengage and Dash,
// are left out.

/** The pool of the monk's Focus Points. */
val FOCUS_POINTS = Pool.of("focus-points")

private fun focused(label: String, vararg tactics: Tactic) = Feature.Activation(
    Feature.Activation.Cost.BonusAction, FOCUS_POINTS, Feature.Activation.Effect.Tactics(tactics.toSet()), label,
    Feature.Activation.Reach.Itself,
)

/**
 * Monk's Focus with two Focus Points, all back on either rest: Patient Defense Disengages and Dodges, Step of the Wind
 * Disengages and Dashes, each with the Bonus Action and a Focus Point.
 */
val MONKS_FOCUS = Feature(
    featureId("monk-s-focus"),
    "Monk's Focus",
    emptyList(),
    Feature.Uses(FOCUS_POINTS, Formula(2, emptyList(), null), mapOf(Rest.Short to Feature.Uses.Recharge.All, Rest.Long to Feature.Uses.Recharge.All)),
    listOf(focused("Patient Defense", Tactic.Disengage, Tactic.Dodge), focused("Step of the Wind", Tactic.Disengage, Tactic.Dash)),
)
