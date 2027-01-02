package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId

// How the rules finish any turn they play, the party's or a monster's, once they have chosen what to do with it.

/**
 * What [actor] does with its turn, offered [choices], having [chosen] one of them:
 * - A dying friend within reach is made Stable, by a spell that needs no check where it has one, rather than
 *   attacking, moving, ending the turn, or casting a spell or using a feature with the action on another: the player
 *   first, as its death ends the run, then the one with the most failed saves. A companion that has failed none waits
 *   until there is nothing better to do.
 * - Moving with its action left, it Dashes with its Bonus Action first when the step alone would leave every foe out of
 *   its reach.
 * - Then it does what it chose. With nothing chosen, it hides with its Bonus Action, makes its off-hand attack at the
 *   foe with the fewest Hit Points, walks on after a Dash, escapes the first grapple holding it, searches for the foes
 *   that hid, Dashes with its action when it has no movement left and a foe still stands, Dodges beside a foe, or ends
 *   its turn.
 */
internal fun DndState.finishedTurn(
    actor: Actor,
    choices: List<TurnChoice>,
    chosen: TurnChoice,
    rulebook: Rulebook,
): TurnChoice {
    stabilising(actor, choices, chosen)?.let { return it }
    val bonusDash = choices.firstOrNull { it.kind == ChoiceKind.Dash && it.tacticSpending == TurnChoice.Spending.BonusAction }
    if (chosen.kind == ChoiceKind.Move && bonusDash != null && actor.budget.action) {
        val step = stepToward(actor, rulebook)
        if (step == null || !reachesFrom(actor, step, rulebook)) return bonusDash
    }
    if (chosen != TurnChoice.Pass) return chosen
    choices.firstOrNull { it.kind == ChoiceKind.Hide && it.tacticSpending == TurnChoice.Spending.BonusAction }?.let { return it }
    choices.mapNotNull { it.offHand }.minByOrNull { actors.getValue(it.target).hp }?.let { return it }
    val move = choices.firstOrNull { it.kind == ChoiceKind.Move }
    if (move != null && actor.took(Tactic.Dash) > 0 && stepToward(actor, rulebook) != null) return move
    choices.firstOrNull { it.kind == ChoiceKind.Escape }?.let { return it }
    if (TurnChoice.Search in choices) return TurnChoice.Search
    val standing = knownFoes(actor.side, rulebook)
    val dash = choices.firstOrNull { it.kind == ChoiceKind.Dash && it.tacticSpending == TurnChoice.Spending.Action }
    if (dash != null && move == null && standing.isNotEmpty()) return dash
    val dodge = choices.firstOrNull { it.kind == ChoiceKind.Dodge && it.tacticSpending == TurnChoice.Spending.Action }
    if (dodge != null && standing.any { feetBetween(actor, it) <= BESIDE }) return dodge
    return TurnChoice.Pass
}

/**
 * The dying friend [actor] makes Stable instead of [chosen], if any: by a spell that does it with no check where one
 * reaches the friend, else by Help, as a turn offers its casts before Help and the sort keeps their order.
 */
private fun DndState.stabilising(actor: Actor, choices: List<TurnChoice>, chosen: TurnChoice): TurnChoice? {
    val dying = choices.mapNotNull { choice -> actor.stabilisedBy(choice)?.let { it to choice } }
        .sortedWith(
            compareByDescending<Pair<ActorId, TurnChoice>> { (ally, _) -> ally == ActorId.PLAYER }
                .thenByDescending { (ally, _) -> actors.getValue(ally).deathSaves.failures },
        )
        .firstOrNull() ?: return null
    val (ally, choice) = dying
    val failures = actors.getValue(ally).deathSaves.failures
    val urgent = ally == ActorId.PLAYER || failures > 0 || chosen == TurnChoice.Pass
    return choice.takeIf { actor.givesWayToStabilising(chosen, ally) && urgent }
}

/** The dying friend [choice] makes Stable: Help's, or a spell's that does it aimed at one; null for any other. */
private fun Actor.stabilisedBy(choice: TurnChoice): ActorId? = choice.stabilising?.ally
    ?: (choice as? TurnChoice.Cast)?.takeIf { spellOf(KnownAction.Id.Cast(it.spell))?.stabilizes == true }
        ?.let { (it.aim as? TurnChoice.Cast.Aim.At)?.target }

/**
 * Whether making the [dying] friend Stable comes before [choice]: ending the turn, moving, an attack, a scroll read, or
 * a spell cast or a feature used with the action on any but the dying one. A spell cast with the Bonus Action, as Healing Word, or one
 * aimed at the dying friend, as Cure Wounds on it, is kept.
 */
private fun Actor.givesWayToStabilising(choice: TurnChoice, dying: ActorId): Boolean =
    when (choice) {
        TurnChoice.Pass, is TurnChoice.Move, is TurnChoice.Use, is TurnChoice.Smash, is TurnChoice.Read, is TurnChoice.UseItem -> true
        is TurnChoice.Cast -> checkNotNull(spellOf(KnownAction.Id.Cast(choice.spell))).castingTime == Spell.CastingTime.Action &&
            when (val aim = choice.aim) {
                is TurnChoice.Cast.Aim.At -> aim.target != dying
                is TurnChoice.Cast.Aim.Choose, TurnChoice.Cast.Aim.LowestHitPoints, TurnChoice.Cast.Aim.Area -> true
            }
        is TurnChoice.UseFeature -> activationOf(choice).second.cost == Feature.Activation.Cost.Action &&
            when (val aim = choice.aim) {
                TurnChoice.UseFeature.Aim.Itself, is TurnChoice.UseFeature.Aim.Choose -> true
                is TurnChoice.UseFeature.Aim.At -> aim.id != dying
            }
        TurnChoice.DeathSave, is TurnChoice.StandUp, is TurnChoice.Dash, is TurnChoice.Disengage, is TurnChoice.Dodge,
        is TurnChoice.Hide, TurnChoice.Search, is TurnChoice.LightUp, TurnChoice.Douse, is TurnChoice.HelpAttack, is TurnChoice.HelpCheck, is TurnChoice.Study, is TurnChoice.Stabilise, is TurnChoice.Shake, is TurnChoice.BreakFree,
        is TurnChoice.PickUp, is TurnChoice.Door, is TurnChoice.Grapple, is TurnChoice.Shove, is TurnChoice.Escape, is TurnChoice.OffHand,
        is TurnChoice.Flee, is TurnChoice.Drink, is TurnChoice.Extend, is TurnChoice.MoveMark,
        -> false
    }

private const val BESIDE = 5

/** This choice when it is an off-hand attack; null for any other. */
private val TurnChoice.offHand: TurnChoice.OffHand?
    get() = when (this) {
        is TurnChoice.OffHand -> this
        is TurnChoice.Move, is TurnChoice.StandUp, is TurnChoice.Dash, is TurnChoice.Disengage, is TurnChoice.Dodge,
        is TurnChoice.Hide, is TurnChoice.Study, is TurnChoice.HelpAttack, is TurnChoice.HelpCheck, is TurnChoice.Shake, is TurnChoice.BreakFree,
        is TurnChoice.Stabilise, is TurnChoice.PickUp, is TurnChoice.Door, is TurnChoice.Smash, is TurnChoice.Grapple, is TurnChoice.Shove, is TurnChoice.Escape,
        is TurnChoice.Flee, is TurnChoice.Drink, is TurnChoice.UseFeature, is TurnChoice.Extend, is TurnChoice.MoveMark, is TurnChoice.Use, is TurnChoice.Cast,
        is TurnChoice.Read, is TurnChoice.UseItem, TurnChoice.Pass, TurnChoice.DeathSave, TurnChoice.Search, is TurnChoice.LightUp, TurnChoice.Douse,
        -> null
    }

/** This choice when it makes a dying friend Stable; null for any other. */
private val TurnChoice.stabilising: TurnChoice.Stabilise?
    get() = when (this) {
        is TurnChoice.Stabilise -> this
        is TurnChoice.Move, is TurnChoice.StandUp, is TurnChoice.Dash, is TurnChoice.Disengage, is TurnChoice.Dodge,
        is TurnChoice.Hide, is TurnChoice.Study, is TurnChoice.HelpAttack, is TurnChoice.HelpCheck, is TurnChoice.Shake, is TurnChoice.BreakFree,
        is TurnChoice.PickUp, is TurnChoice.Door, is TurnChoice.Smash, is TurnChoice.Grapple, is TurnChoice.Shove, is TurnChoice.Escape, is TurnChoice.OffHand,
        is TurnChoice.Flee, is TurnChoice.Drink, is TurnChoice.UseFeature, is TurnChoice.Extend, is TurnChoice.MoveMark, is TurnChoice.Use, is TurnChoice.Cast,
        is TurnChoice.Read, is TurnChoice.UseItem, TurnChoice.Pass, TurnChoice.DeathSave, TurnChoice.Search, is TurnChoice.LightUp, TurnChoice.Douse,
        -> null
    }
