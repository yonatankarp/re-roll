package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

// Using a feature on a turn, as Second Wind, Action Surge or Steady Aim.

/**
 * The features this creature can use now, in the order it has them: while it has a use left, its Bonus Action left for
 * one that takes it, for one more action only once its own is spent and not already this turn, and for a steady aim
 * only before it has moved this turn.
 */
internal fun Actor.featureUses(state: DndState, rulebook: Rulebook): List<TurnChoice.UseFeature> =
    build?.features.orEmpty().filter { feature -> canUse(feature, state, rulebook) }
        .map { TurnChoice.UseFeature(id, it.id, it.name) }

/** [use] taken: what it takes of the turn, one of the feature's uses, then what it does. */
internal fun featureUsed(
    use: TurnChoice.UseFeature,
    state: DndState,
    rulebook: Rulebook,
    dice: Dice,
): List<Occurrence<DndEvent>> {
    val user = state.actors.getValue(use.user)
    val feature = checkNotNull(user.build?.features?.find { it.id == use.feature }) {
        "${user.id.value} has no ${use.feature}"
    }
    val activation = checkNotNull(feature.activation) { "${use.feature} is not used on a turn" }
    val taken = when (activation.cost) {
        Feature.Activation.Cost.BonusAction -> listOf(DndEvent.BudgetSpent(user.id, Actor.Budget.Part.BonusAction))
        Feature.Activation.Cost.Free -> emptyList()
    }
    val spent = listOfNotNull(feature.uses?.let { DndEvent.ResourceSpent(user.id, Actor.Resource.of(it.pool.name), 1) })
    val done = when (val effect = activation.effect) {
        // Nothing is rolled while something stops it regaining Hit Points.
        is Feature.Activation.Effect.Heal ->
            if (user.cannotHeal) emptyList() else listOf(DndEvent.Healed(user.id, user.healedBy(effect.amount, rulebook, dice)))
        Feature.Activation.Effect.ExtraAction ->
            listOf(DndEvent.ActionRegained(user.id), DndEvent.OncePerTurnUsed(user.id, SURGED))
        Feature.Activation.Effect.SteadyAim -> {
            val source = ActiveEffect.Source.of("feature:${feature.id}:0")
            listOf(Modifier.AdvantageOnItsNextAttack, Modifier.CannotMove).map { modifier ->
                DndEvent.EffectAdded(
                    user.id,
                    ActiveEffect(source, user.id, ActiveEffect.What.Changes(modifier), ActiveEffect.Lasts.UntilCastersTurnEnds),
                )
            }
        }
    }
    return (taken + spent + done).map { Occurrence.Own(it) }
}

/** Whether this creature has a use left of the feature it counts in [pool]; none when no feature of its counts it. */
internal fun Actor.hasUseLeft(pool: Pool, rulebook: Rulebook): Boolean {
    val uses = build?.features.orEmpty().firstNotNullOfOrNull { feature -> feature.uses?.takeIf { it.pool == pool } }
    return uses != null && spent[Actor.Resource.of(pool.name)] < uses.most(numbers(rulebook))
}

private fun Actor.canUse(feature: Feature, state: DndState, rulebook: Rulebook): Boolean {
    val activation = feature.activation ?: return false
    val uses = feature.uses
    if (uses != null && !hasUseLeft(uses.pool, rulebook)) return false
    val turnAllows = when (activation.cost) {
        Feature.Activation.Cost.BonusAction -> budget.bonusAction
        Feature.Activation.Cost.Free -> true
    }
    val effectAllows = when (activation.effect) {
        is Feature.Activation.Effect.Heal -> true
        Feature.Activation.Effect.ExtraAction -> !budget.action && SURGED !in usedThisTurn
        Feature.Activation.Effect.SteadyAim -> state.combat?.moved(id) == 0
    }
    return turnAllows && effectAllows
}

/** The mark of the one more action Action Surge gives, taken once a turn. */
private val SURGED = Actor.TurnMark.of("surged")
