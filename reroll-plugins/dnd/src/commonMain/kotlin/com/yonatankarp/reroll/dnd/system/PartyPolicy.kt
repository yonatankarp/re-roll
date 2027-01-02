package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.decision.Option

// How the rules play a party member's turn: as a sensible player would, every choice weighed by the party's judge.

/**
 * What the party member whose [turn] it is does with it:
 * - Prone, it stands up first. (Dying, its Death Saving Throw is all it is offered.)
 * - Offered flight (only the player is), it runs when the foes still standing have more than three times the Hit Points
 *   of its own side still standing, unless the party has run from this fight before: the way out leads back to it
 *   as it was left, so running again would only bring the same fight round again.
 * - It picks up a weapon lying within reach, which is free.
 * - Offered nothing aimed at a foe still standing or at a party member down or to be revived, it attacks an object a
 *   foe still standing gives up over ([objectiveSmash]).
 * - With its action left, it walks to a better attack when there is one (see [approach]), unless it may revive a dead
 *   ally where it stands.
 * - Then it takes what the judge weighs worth most among its attacks, spells, potions, scrolls and features, and the
 *   Dodge action: a choice that is free first; otherwise it plans its action and its Bonus Action together, as only one
 *   of them may spend a spell slot: the best action with the best Bonus Action spending none, or the best action
 *   spending none with the best Bonus Action, whichever pair is worth more (the first on a tie). It takes the action
 *   first when that spends the slot, else the Bonus Action, else the action (a turn offers only what is left of it). A
 *   slot is spent only on a fresh turn, and a healer with one slot left keeps it for healing. The first offered among
 *   equals, and nothing worth nothing. A spell that begins Concentration is not weighed while what the caster concentrates on
 *   still holds a creature up and about, and is worth half to a caster under two fifths of its Hit Points. An area is
 *   weighed only where it catches more foes than it costs friends.
 * - With nothing worth doing and its action left, it steps nearer a foe it can hurt.
 * - Otherwise it finishes its turn as the rules finish any (see [finishedTurn]). Its other tactics are never chosen
 *   here.
 */
internal fun DndState.partyTurn(turn: TurnOf, rulebook: Rulebook): TurnChoice {
    val actor = actors.getValue(turn.actor)
    val choices = turn.choices
    choices.firstOrNull { it.kind == ChoiceKind.StandUp }?.let { return it }
    val weighed = choices.filter { !it.isTactic || it == DODGE }
    return finishedTurn(actor, choices, chosen(actor, weighed, choices, rulebook), rulebook)
}

/**
 * Where the party member [asked] where to move steps: having Dashed, nearer the foes it can hurt; otherwise to a better
 * attack, else nearer the foes it can hurt; or nowhere.
 */
internal fun DndState.partyMove(asked: MoveTo, rulebook: Rulebook): Option.Id {
    val actor = actors.getValue(asked.actor)
    val dashing = if (actor.took(Tactic.Dash) > 0) stepToward(actor, rulebook) else null
    return asked.toward(dashing ?: approach(actor, rulebook) ?: stepToward(actor, rulebook))
}

/**
 * What [actor] does among the [choices] its tactics weigh, as [partyTurn] says, [offered] being all its turn offers, the
 * tactics too.
 */
private fun DndState.chosen(
    actor: Actor,
    choices: List<TurnChoice>,
    offered: List<TurnChoice>,
    rulebook: Rulebook,
): TurnChoice {
    choices.firstOrNull { it.kind == ChoiceKind.Flee }?.let { if (!ranFromBefore && outlasted(actor, rulebook)) return it }
    choices.firstOrNull { it.kind == ChoiceKind.PickUp }?.let { return it }
    objectiveSmash(actor, offered)?.let { return it }
    val move = choices.firstOrNull { it.kind == ChoiceKind.Move }
    // A dead ally offered a revival is in reach where the caster stands; a walk to a better attack could take it out.
    val reviving = choices.any { actor.spellChosen(it)?.revival != null }
    if (move != null && actor.budget.action && !reviving && approach(actor, rulebook) != null) return move
    weighedBest(actor, choices, rulebook)?.let { return it }
    if (move != null && actor.budget.action && stepToward(actor, rulebook) != null) return move
    return choices.last()
}

/** Whether the party has run from the fight going on before, and has not won or lost it since. */
private val DndState.ranFromBefore: Boolean get() = combat?.let { it.encounter in retreats } ?: false

/**
 * Whether the foes still standing that [actor]'s side knows of have more than three times the Hit Points of its side
 * still standing (one down has none to count).
 */
private fun DndState.outlasted(actor: Actor, rulebook: Rulebook): Boolean {
    val standing = combat?.order.orEmpty().map(actors::getValue)
    val foes = knownFoes(actor.side, rulebook).sumOf { it.hp }
    val friends = standing.filter { it.side == actor.side }.sumOf { it.hp }
    return foes > OUTLASTING * friends
}

/** The choice the judge weighs worth most, as [partyTurn] says, or null when nothing is worth anything. */
private fun DndState.weighedBest(actor: Actor, choices: List<TurnChoice>, rulebook: Rulebook): TurnChoice? {
    val judge = Judge(this, actor, rulebook)
    val dodging = choices.firstOrNull { it == DODGE }?.let { Weighed(it, judge.dodgeWorth(actor), Spends.Action) }
    val holding = holdingConcentration(actor)
    // A caster about to drop gets more from damage now than from a spell it won't keep.
    val shaky = actor.hp < SHAKY * actor.maxHp(rulebook)
    val weighed = choices.filterNot { holding && actor.concentrates(it) || aimedForNothing(actor, it, rulebook) }.mapNotNull { choice ->
        val worth = judge.worth(actor, choice)?.let { if (shaky && actor.concentrates(choice)) it * HALVED else it }
        val spends = spends(actor, choice, rulebook)
        if (worth == null || spends == null) null else Weighed(choice, worth, spends)
    } + listOfNotNull(dodging)
    val fresh = actor.budget.action && actor.budget.bonusAction
    // A healer keeps its last slot to bring someone back.
    val lastSlot = actor.slotsLeftCount() <= 1 && actor.spellsInAFight(rulebook).any { !it.isCantrip && it.heals }
    val worthy = weighed.filter {
        it.worth > 0 && (!actor.spendsASlot(it.choice) || (fresh && (!lastSlot || actor.heals(it.choice))))
    }
    fun best(spending: Spends, slotted: Boolean = true) = worthy
        .filter { it.spends == spending && (slotted || !actor.spendsASlot(it.choice)) }
        .sortedByDescending { it.worth }.firstOrNull()
    best(Spends.Nothing)?.let { return it.choice }
    // Either the action spends the slot or the Bonus Action does, never both. (A turn not fresh offers only one of them.)
    val plans = listOf(
        best(Spends.Action) to best(Spends.BonusAction, slotted = false),
        best(Spends.Action, slotted = false) to best(Spends.BonusAction),
    )
    val (main, bonus) = plans.maxBy { (main, bonus) -> (main?.worth ?: 0.0) + (bonus?.worth ?: 0.0) }
    // The slot first, so the other half can't take it; otherwise the Bonus Action before the action.
    if (main != null && actor.spendsASlot(main.choice)) return main.choice
    return (bonus ?: main)?.choice
}

/**
 * Whether [choice] casts a spell whose area, aimed where [actor] would aim it ([aimsFor]), catches no more foes than it
 * costs friends, which is never taken.
 */
private fun DndState.aimedForNothing(actor: Actor, choice: TurnChoice, rulebook: Rulebook): Boolean {
    if (choice !is TurnChoice.Cast || choice.aim != TurnChoice.Cast.Aim.Area) return false
    val area = actor.areaSpell(choice.spell)
    return (aimsFor(actor, area.spell, area.area, rulebook).firstOrNull()?.score ?: 0) <= 0
}

/** Whether [choice] spends one of this creature's spell slots: a levelled spell cast, unless cast without a slot. */
private fun Actor.spendsASlot(choice: TurnChoice?): Boolean =
    choice != null && !(choice is TurnChoice.Cast && choice.free) && spellChosen(choice)?.isCantrip == false

/**
 * Whether [choice] leaves what its caster keeps up with Concentration: a spell cast held so, or a mark moved, which the
 * same Concentration holds.
 */
private fun Actor.concentrates(choice: TurnChoice): Boolean =
    choice is TurnChoice.MoveMark || spellCast(choice)?.concentration != null

/** Whether [choice] casts a spell that heals. */
private fun Actor.heals(choice: TurnChoice): Boolean =
    spellCast(choice)?.heals == true

/** Whether this spell heals the creatures it strikes: with its healing, or with its toughness. */
private val Spell.heals: Boolean
    get() = when (val resolves = resolves) {
        is Spell.Resolution.Automatic.Gives -> when (resolves.gift) {
            is Spell.Resolution.Automatic.Healing, is Spell.Resolution.Automatic.Toughness -> true
            is Spell.Resolution.Automatic.Bonuses, is Spell.Resolution.Automatic.Ward, is Spell.Resolution.Automatic.Cure,
            is Spell.Resolution.Automatic.Mark, is Spell.Resolution.Automatic.Favor, is Spell.Resolution.Automatic.Revival,
            is Spell.Resolution.Automatic.Glows, Spell.Resolution.Automatic.Stabilize,
            -> false
        }
        is Spell.Resolution.Attack, is Spell.Resolution.Save, is Spell.Resolution.Automatic.Darts -> false
    }

/**
 * Whether what [actor] concentrates on still holds a creature up and about, so a new Concentration spell would end it.
 */
private fun DndState.holdingConcentration(actor: Actor): Boolean {
    val spell = actor.concentratingOn ?: return false
    return actors.values.any { !it.isDown && it.effects.any { effect -> effect.source == spell && effect.caster == actor.id } }
}

/** What [choice] spends of [actor]'s turn, for one of its attacks, spells, potions, scrolls or features; null for any other. */
private fun spends(actor: Actor, choice: TurnChoice, rulebook: Rulebook): Spends? = when (choice) {
    is TurnChoice.Use, is TurnChoice.UseItem -> Spends.Action
    is TurnChoice.Cast -> when (actor.knownSpell(choice.spell).castingTime) {
        Spell.CastingTime.Action -> Spends.Action
        Spell.CastingTime.BonusAction -> Spends.BonusAction
        Spell.CastingTime.Reaction -> null
    }
    is TurnChoice.Read -> when (rulebook.spellOfScroll(choice.scroll).castingTime) {
        Spell.CastingTime.Action -> Spends.Action
        Spell.CastingTime.BonusAction -> Spends.BonusAction
        Spell.CastingTime.Reaction -> null
    }
    is TurnChoice.Drink, is TurnChoice.Extend, is TurnChoice.MoveMark -> Spends.BonusAction
    is TurnChoice.UseFeature -> when (actor.activationOf(choice).second.cost) {
        Feature.Activation.Cost.Action -> Spends.Action
        Feature.Activation.Cost.BonusAction -> Spends.BonusAction
        Feature.Activation.Cost.Free -> Spends.Nothing
    }
    TurnChoice.Pass, TurnChoice.DeathSave, is TurnChoice.Move, is TurnChoice.StandUp, is TurnChoice.Dash,
    is TurnChoice.Disengage, is TurnChoice.Dodge, is TurnChoice.Hide, TurnChoice.Search, is TurnChoice.LightUp, TurnChoice.Douse, is TurnChoice.HelpAttack,
    is TurnChoice.HelpCheck, is TurnChoice.Study, is TurnChoice.Stabilise, is TurnChoice.Shake, is TurnChoice.BreakFree, is TurnChoice.PickUp, is TurnChoice.Door, is TurnChoice.Smash, is TurnChoice.Grapple, is TurnChoice.Shove, is TurnChoice.Escape,
    is TurnChoice.OffHand, is TurnChoice.Flee,
    -> null
}

/** A choice, what the judge weighs it worth, and what it spends of the turn. */
private class Weighed(val choice: TurnChoice, val worth: Double, val spends: Spends)

/** What a choice spends of a turn: its action, its Bonus Action, or nothing. */
private enum class Spends { Action, BonusAction, Nothing }

/** Whether this is one of the tactics, which a party member weighs only the Dodge of. */
private val TurnChoice.isTactic: Boolean
    get() = when (this) {
        is TurnChoice.StandUp, is TurnChoice.Dash, is TurnChoice.Disengage, is TurnChoice.Dodge, is TurnChoice.Hide,
        TurnChoice.Search, is TurnChoice.LightUp, TurnChoice.Douse, is TurnChoice.HelpAttack, is TurnChoice.HelpCheck, is TurnChoice.Study, is TurnChoice.Stabilise, is TurnChoice.Shake, is TurnChoice.BreakFree, is TurnChoice.Grapple,
        is TurnChoice.Shove, is TurnChoice.Escape, is TurnChoice.OffHand,
        -> true
        TurnChoice.Pass, TurnChoice.DeathSave, is TurnChoice.Move, is TurnChoice.PickUp, is TurnChoice.Door, is TurnChoice.Smash, is TurnChoice.Flee,
        is TurnChoice.Drink, is TurnChoice.UseFeature, is TurnChoice.Extend, is TurnChoice.MoveMark, is TurnChoice.Use, is TurnChoice.Cast,
        is TurnChoice.Read, is TurnChoice.UseItem,
        -> false
    }

/** The Dodge action taken with the action, the one tactic a party member weighs. */
private val DODGE = TurnChoice.Dodge(TurnChoice.Spending.Action)

private const val OUTLASTING = 3

private const val SHAKY = 0.4

private const val HALVED = 0.5

/** The spell [choice] casts or attacks with; null for a choice with no spell. */
private fun Actor.spellChosen(choice: TurnChoice): Spell? = when (choice) {
    is TurnChoice.Use -> spellOf(choice.action)
    is TurnChoice.Cast -> spellOf(KnownAction.Id.Cast(choice.spell))
    is TurnChoice.Move, is TurnChoice.StandUp, is TurnChoice.Dash, is TurnChoice.Disengage, is TurnChoice.Dodge,
    is TurnChoice.Hide, is TurnChoice.Study, is TurnChoice.HelpAttack, is TurnChoice.HelpCheck, is TurnChoice.Shake, is TurnChoice.BreakFree,
    is TurnChoice.Stabilise, is TurnChoice.PickUp, is TurnChoice.Door, is TurnChoice.Smash, is TurnChoice.Grapple, is TurnChoice.Shove, is TurnChoice.Escape,
    is TurnChoice.OffHand, is TurnChoice.Flee, is TurnChoice.Drink, is TurnChoice.UseFeature, is TurnChoice.Extend, is TurnChoice.MoveMark, TurnChoice.Pass,
    TurnChoice.DeathSave, TurnChoice.Search, is TurnChoice.LightUp, TurnChoice.Douse, is TurnChoice.Read, is TurnChoice.UseItem,
    -> null
}

/** The spell [choice] casts as a spell cast; null for any other choice, an attack with a spell among them. */
private fun Actor.spellCast(choice: TurnChoice): Spell? = when (choice) {
    is TurnChoice.Cast -> spellOf(KnownAction.Id.Cast(choice.spell))
    is TurnChoice.Move, is TurnChoice.StandUp, is TurnChoice.Dash, is TurnChoice.Disengage, is TurnChoice.Dodge,
    is TurnChoice.Hide, is TurnChoice.Study, is TurnChoice.HelpAttack, is TurnChoice.HelpCheck, is TurnChoice.Shake, is TurnChoice.BreakFree,
    is TurnChoice.Stabilise, is TurnChoice.PickUp, is TurnChoice.Door, is TurnChoice.Smash, is TurnChoice.Grapple, is TurnChoice.Shove, is TurnChoice.Escape,
    is TurnChoice.OffHand, is TurnChoice.Flee, is TurnChoice.Drink, is TurnChoice.UseFeature, is TurnChoice.Extend, is TurnChoice.MoveMark, is TurnChoice.Use,
    TurnChoice.Pass, TurnChoice.DeathSave, TurnChoice.Search, is TurnChoice.LightUp, TurnChoice.Douse, is TurnChoice.Read, is TurnChoice.UseItem,
    -> null
}
