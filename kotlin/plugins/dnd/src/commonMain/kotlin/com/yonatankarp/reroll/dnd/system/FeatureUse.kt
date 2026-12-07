package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.grid.Cover
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

// Using a feature on a turn, as Second Wind, Action Surge, Steady Aim or Divine Spark.

/**
 * The features this creature can use now, in the order it has them, each in its ways of being used in their order:
 * while it has a use left of the pool one spends, its action or Bonus Action left for one that takes it, for one more
 * action only once its own is spent and not already this turn, and for a steady aim only before it has moved this turn.
 * One used on itself is offered once; one that reaches a creature of its side, or a foe, at each in reach.
 */
internal fun Actor.featureUses(state: DndState, rulebook: Rulebook): List<TurnChoice.UseFeature> =
    build?.features.orEmpty().flatMap { feature ->
        feature.activations.withIndex().filter { (_, activation) -> canUse(activation, state, rulebook) }
            .flatMap { (index, activation) ->
                val name = activation.label?.let { "${feature.name} ($it)" } ?: feature.name
                val reached = when (val reaches = activation.reaches) {
                    Feature.Activation.Reach.Itself -> return@flatMap listOf(TurnChoice.UseFeature(id, feature.id, index, name))
                    is Feature.Activation.Reach.Ally -> state.alliesReached(this, reaches.feet)
                    is Feature.Activation.Reach.Foe -> state.inReach(this, reaches.feet, Spell.Side.Foes, rulebook)
                }
                reached.map { TurnChoice.UseFeature(id, feature.id, index, name, TurnChoice.UseFeature.Target(it.id, it.looks(rulebook))) }
            }
    }

/** The feature [this] creature uses in [use], and the way of using it [use] takes. */
internal fun Actor.activationOf(use: TurnChoice.UseFeature): Pair<Feature, Feature.Activation> {
    val feature = checkNotNull(build?.features?.find { it.id == use.feature }) { "${id.value} has no ${use.feature}" }
    val activation = checkNotNull(feature.activations.getOrNull(use.activation)) {
        "${use.feature} has no way of being used at ${use.activation}"
    }
    return feature to activation
}

/**
 * [use] taken: what it takes of the turn, one use of the pool it spends, the user's hiding given away, then what it does
 * to the creature it reaches. Damage on a save is rolled before the save is made.
 */
internal fun featureUsed(
    use: TurnChoice.UseFeature,
    state: DndState,
    rulebook: Rulebook,
    dice: Dice,
): List<Occurrence<DndEvent>> {
    val user = state.actors.getValue(use.user)
    val (feature, activation) = user.activationOf(use)
    val taken = when (activation.cost) {
        Feature.Activation.Cost.Action -> listOf(DndEvent.BudgetSpent(user.id, Actor.Budget.Part.Action))
        Feature.Activation.Cost.BonusAction -> listOf(DndEvent.BudgetSpent(user.id, Actor.Budget.Part.BonusAction))
        Feature.Activation.Cost.Free -> emptyList()
    }
    val spent = listOfNotNull(activation.spends?.let { DndEvent.ResourceSpent(user.id, Actor.Resource.of(it.name), 1) })
    val paid = (taken + spent + user.givenAway()).map { Occurrence.Own(it) }
    val target = state.actors.getValue(use.target?.id ?: user.id)
    val done = when (val effect = activation.effect) {
        // Nothing is rolled while something stops it regaining Hit Points.
        is Feature.Activation.Effect.Heal -> if (target.cannotHeal) {
            emptyList()
        } else {
            listOf(Occurrence.Own(DndEvent.Healed(target.id, user.healed(target, effect, rulebook, dice))))
        }
        is Feature.Activation.Effect.SaveDamage -> {
            val rolled = mapOf(effect.damage.type to effect.damage.amount.roll(user.numbers(rulebook), dice, 1))
            state.savedAgainst(user, effect.ability, rolled, SavedDamage.Half, target.id, rulebook, dice)
        }
        Feature.Activation.Effect.ExtraAction ->
            listOf(DndEvent.ActionRegained(user.id), DndEvent.OncePerTurnUsed(user.id, SURGED)).map { Occurrence.Own(it) }
        Feature.Activation.Effect.SteadyAim -> {
            val source = ActiveEffect.Source.of("feature:${feature.id}:${use.activation}")
            listOf(Modifier.AdvantageOnItsNextAttack, Modifier.CannotMove).map { modifier ->
                Occurrence.Own(
                    DndEvent.EffectAdded(
                        user.id,
                        ActiveEffect(source, user.id, ActiveEffect.What.Changes(modifier), ActiveEffect.Lasts.UntilCastersTurnEnds),
                    ),
                )
            }
        }
    }
    return paid + done
}

/**
 * What [this] creature's [heal] gives back to [target], worked out from this creature: no more than the Hit Points the
 * target has room for (a dying one's from 0), and never less than 0.
 */
private fun Actor.healed(target: Actor, heal: Feature.Activation.Effect.Heal, rulebook: Rulebook, dice: Dice): Int {
    val room = maxOf(0, target.maxHp(rulebook) - maxOf(target.hp, 0))
    return minOf(maxOf(0, heal.amount.roll(numbers(rulebook), dice, 1)), room)
}

/**
 * The creatures of [user]'s side a feature reaching [feet] can work on, in the Initiative order: itself and the dying
 * included, but not the dead, and none behind Total Cover.
 */
private fun DndState.alliesReached(user: Actor, feet: Int): List<Actor> = combat?.order.orEmpty().map(actors::getValue)
    .filter { it.side == user.side && !it.isDead }
    .filter { feetBetween(user, it) <= feet && coverAgainst(user, it) != Cover.Total }

/** Whether this creature has a use left of the feature it counts in [pool]; none when no feature of its counts it. */
internal fun Actor.hasUseLeft(pool: Pool, rulebook: Rulebook): Boolean {
    val uses = build?.features.orEmpty().firstNotNullOfOrNull { feature -> feature.uses?.takeIf { it.pool == pool } }
    return uses != null && spent[Actor.Resource.of(pool.name)] < uses.most(numbers(rulebook))
}

private fun Actor.canUse(activation: Feature.Activation, state: DndState, rulebook: Rulebook): Boolean {
    val pool = activation.spends
    if (pool != null && !hasUseLeft(pool, rulebook)) return false
    val turnAllows = when (activation.cost) {
        Feature.Activation.Cost.Action -> budget.action
        Feature.Activation.Cost.BonusAction -> budget.bonusAction
        Feature.Activation.Cost.Free -> true
    }
    val effectAllows = when (activation.effect) {
        is Feature.Activation.Effect.Heal, is Feature.Activation.Effect.SaveDamage -> true
        Feature.Activation.Effect.ExtraAction -> !budget.action && SURGED !in usedThisTurn
        Feature.Activation.Effect.SteadyAim -> state.combat?.moved(id) == 0
    }
    return turnAllows && effectAllows
}

/** The mark of the one more action Action Surge gives, taken once a turn. */
private val SURGED = Actor.TurnMark.of("surged")
