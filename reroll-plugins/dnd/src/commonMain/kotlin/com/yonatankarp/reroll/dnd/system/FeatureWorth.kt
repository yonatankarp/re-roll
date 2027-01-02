package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.system.Judge.Companion.A_USE
import com.yonatankarp.reroll.dnd.system.Judge.Companion.HALF
import com.yonatankarp.reroll.dnd.system.Judge.Companion.HARDER_HITTING

// What a feature is worth to the party as [Judge] weighs it: healing, damage, an extra action, Steady Aim, and what a
// lasting use changes.

/**
 * A feature's worth: what it does to the creature it reaches, less a little for the use it spends. Healing is worked
 * out from the one using it; healing shared among creatures chosen one by one is weighed as if each of those it
 * would heal most got all of it; healing from a pool as the room it fills, up to what the pool has left; ending
 * conditions as a cure of the worst of them the target has; one more action (offered only once the actor's own is spent) is worth a round of
 * what it deals; an Unarmed Strike is weighed as the attack it is; tactics and getting something back are worth
 * nothing to a companion.
 */
internal fun Judge.featureWorth(actor: Actor, use: TurnChoice.UseFeature): Double {
    val (_, activation) = actor.activationOf(use)
    val target = when (val aim = use.aim) {
        TurnChoice.UseFeature.Aim.Itself, is TurnChoice.UseFeature.Aim.Choose -> actor
        is TurnChoice.UseFeature.Aim.At -> state.actors.getValue(aim.id)
    }
    val gained = when (val effect = activation.effect) {
        is Feature.Activation.Effect.Heal ->
            healWorth(target, effect.amount.doubledAverage(actor.numbers(rulebook)) / 2.0)
        // Only what goes past the Temporary Hit Points it has is gained, since they don't add up.
        is Feature.Activation.Effect.TempHp ->
            keepUpWorth(target, effect.amount.doubledAverage(actor.numbers(rulebook)) / 2.0 - target.tempHp)
        is Feature.Activation.Effect.SharedHeal -> sharedHealWorth(actor, effect, activation.reaches)
        is Feature.Activation.Effect.SaveDamage ->
            hurtWorth(target, likelySaveDamage(actor, target, effect.ability, effect.damage, SavedDamage.Half, rulebook))
        Feature.Activation.Effect.ExtraAction -> rate * threat(actor)
        Feature.Activation.Effect.SteadyAim -> steadyAimWorth(actor)
        is Feature.Activation.Effect.Lasting -> lastingWorth(actor, target, use, effect)
        Feature.Activation.Effect.UnarmedStrike -> attackWorth(actor, KnownAction.Id.UnarmedStrike, target)
        is Feature.Activation.Effect.PoolHeal ->
            healWorth(target, minOf(actor.usesLeft(effect.pool, rulebook), target.maxHp(rulebook) - maxOf(target.hp, 0)).toDouble())
        is Feature.Activation.Effect.EndConditions -> Condition.worstFirst.firstOrNull { it in effect.conditions && target.has(it) }
            ?.let { hampering(it) * maxOf(threat(target), HALF * meanFoeThreat) } ?: 0.0
        // shortcut: companions never spend a use on tactics a feature gives; upgrade when the judge prices escapes.
        is Feature.Activation.Effect.Tactics -> 0.0
        // shortcut: companions never buy back a slot or a use in a fight; upgrade when the judge prices what is kept.
        is Feature.Activation.Effect.Regain -> 0.0
    }
    if (gained <= 0) return gained
    val used = if (activation.spends.isEmpty()) 0.0 else A_USE
    return gained - used * reference(actor)
}

/**
 * What [actor]'s [heal], shared among creatures it [reaches] chosen one by one, is worth: for the most it may choose of
 * those it would heal most, what all of the heal on average is worth to each ([healWorth]).
 */
private fun Judge.sharedHealWorth(actor: Actor, heal: Feature.Activation.Effect.SharedHeal, reaches: Feature.Activation.Reach): Double {
    val bloodied = when (reaches) {
        is Feature.Activation.Reach.BloodiedAllies -> reaches
        Feature.Activation.Reach.Itself, is Feature.Activation.Reach.Ally, is Feature.Activation.Reach.Foe ->
            error("A shared heal works on creatures chosen one by one")
    }
    val each = heal.amount.doubledAverage(actor.numbers(rulebook)) / 2.0
    return state.bloodiedReached(actor, bloodied, rulebook).map { healWorth(it, each) }
        .sortedDescending().take(bloodied.count).sumOf { maxOf(0.0, it) }
}

/**
 * What [effect], from [actor]'s [use], is worth on [target] while the fight is likely to last, nothing where the same
 * use already holds the target or on a foe; on one of the actor's side, the sum of its changes: each Resistance
 * [RESISTING] of an average foe's round, a bonus to damage [HARDER_HITTING] of the target's own round, Advantage on
 * checks or saves [FAVOURED] of it, Advantage on its spell attacks [SURER] of it, a higher spell save DC nothing, and
 * being barred from spells costs [BARRED] of it. What lasts until the user's next turn starts is worth what it makes of its
 * attack, less what it opens it to ([recklessWorth]).
 */
private fun Judge.lastingWorth(actor: Actor, target: Actor, use: TurnChoice.UseFeature, effect: Feature.Activation.Effect.Lasting): Double {
    val held = target.effects.any { it.source == use.source && it.caster == actor.id }
    if (held || target.side != actor.side) return 0.0
    if (effect.untilNextTurn) return recklessWorth(actor, use)
    return changesWorth(target, effect)
}

/**
 * What [actor] extending what its feature left on it is worth: as much as its changes ([changesWorth]) when it has no
 * attack to make this turn, and nothing while it has one, since the attack roll extends it as well.
 */
internal fun Judge.extendWorth(actor: Actor, extending: TurnChoice.Extend): Double {
    if (actor.attacks(state, rulebook).isNotEmpty()) return 0.0
    val (_, activation) = actor.activationOf(extending.feature, extending.activation)
    return when (val effect = activation.effect) {
        is Feature.Activation.Effect.Lasting -> changesWorth(actor, effect)
        is Feature.Activation.Effect.Heal, is Feature.Activation.Effect.TempHp, is Feature.Activation.Effect.SharedHeal, is Feature.Activation.Effect.SaveDamage,
        Feature.Activation.Effect.ExtraAction, Feature.Activation.Effect.SteadyAim, Feature.Activation.Effect.UnarmedStrike,
        is Feature.Activation.Effect.PoolHeal, is Feature.Activation.Effect.EndConditions, is Feature.Activation.Effect.Tactics,
        is Feature.Activation.Effect.Regain,
        -> 0.0
    }
}

/** What [effect]'s changes are worth on [target], as [lastingWorth] weighs them. */
private fun Judge.changesWorth(target: Actor, effect: Feature.Activation.Effect.Lasting): Double {
    val own = threat(target)
    return effect.changes.sumOf { change ->
        when (change) {
            is Feature.Activation.Effect.Lasting.Change.Resistance -> RESISTING * meanFoeThreat
            is Feature.Activation.Effect.Lasting.Change.DamageBonus -> HARDER_HITTING * own
            is Feature.Activation.Effect.Lasting.Change.AdvantageOnChecks,
            is Feature.Activation.Effect.Lasting.Change.AdvantageOnSaves,
            -> FAVOURED * own
            Feature.Activation.Effect.Lasting.Change.NoSpells -> -BARRED * own
            Feature.Activation.Effect.Lasting.Change.AdvantageOnSpellAttacks -> SURER * own
            // What lasts until the next turn starts is weighed by the attack it is for ([recklessWorth]).
            is Feature.Activation.Effect.Lasting.Change.SpellSaveDcBonus, is Feature.Activation.Effect.Lasting.Change.UntilNextTurn -> 0.0
        }
    }
}

/**
 * Steady Aim's worth for the rest of the turn: a quarter of [actor]'s round for its next attack's Advantage, while it
 * has the action to attack with, less three tenths for standing still, each for one round of the fight's likely
 * length. (It is offered only before it is used, so it never already holds the rogue.)
 */
private fun Judge.steadyAimWorth(actor: Actor): Double {
    val round = 1.0 / horizon
    val aimed = if (actor.budget.action) AIMED * threat(actor) * round else 0.0
    return aimed + -ROOTED * threat(actor) * round
}

private const val AIMED = 0.25
private const val ROOTED = 0.3
private const val RESISTING = 0.08
private const val FAVOURED = 0.05
private const val SURER = 0.25
private const val BARRED = 0.3
