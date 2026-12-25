package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.sight.coverAgainst
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.sight.seesCreature
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// A stat block's actions that force a saving throw on one foe, as SRD 5.2.1 prints them: "Dexterity Saving Throw: DC N,
// one creature the monster can see within N feet. Failure: ... Success: Half damage."

/**
 * The saving throws [this] monster can force on its turn: each of its stat block's save actions it can afford with the
 * action it still has (and of one of limited use, a use left; of a spell, while nothing bars it from spells), at each foe in the Initiative order it may harm
 * ([foesOf]), within the action's feet, not behind Total Cover, and one it sees; action by action in the order printed,
 * foe by foe.
 */
internal fun Actor.saveActions(state: DndState, rulebook: Rulebook): List<TurnChoice.Use> {
    // shortcut: only a monster of the enemies forces a printed save, a party-side stat block plays its attacks alone,
    // upgrade when the party's judge weighs a save action.
    if (!budget.action || build != null || side != Actor.Side.Enemy) return emptyList()
    return statBlock(rulebook).saveActions.flatMap { (place, action) ->
        val id = KnownAction.Id.Printed(place)
        if (!hasUseOf(id, rulebook) || barredFrom(id, rulebook)) return@flatMap emptyList()
        foesSaving(action, state, rulebook).map { TurnChoice.Use(id, it.id, it.looks(rulebook)) }
    }
}

/** The foes [this] monster's [action] can force its save on, as [saveActions] says, in the Initiative order. */
internal fun Actor.foesSaving(action: Monster.SaveAction, state: DndState, rulebook: Rulebook): List<Actor> =
    state.foesOf(this, rulebook)
        .filter { state.feetBetween(this, it) <= action.feet && state.coverAgainst(this, it) != Cover.Total }
        .filter { state.seesCreature(this, it, rulebook) }

/** [this] creature's save action that [action] names, where it is one; null for any other action. */
internal fun Actor.saveActionOf(action: KnownAction.Id, rulebook: Rulebook): Monster.SaveAction? = when (action) {
    is KnownAction.Id.Printed -> if (build == null) statBlock(rulebook).saveAction(action.index) else null
    is KnownAction.Id.Wielded, is KnownAction.Id.Thrown, KnownAction.Id.UnarmedStrike, is KnownAction.Id.Cast -> null
}

/**
 * [actor]'s save action [choice] at its one foe: a use spent first where it is of limited use, then its damage rolled
 * once, part by part in the order printed, then the foe's save against the printed DC ([savedAgainst]): a failure takes
 * all of it, a success half of it, rounded down, or none; then what follows its action. Null where [choice] is no save action.
 */
internal fun DndState.forcedSave(actor: ActorId, choice: TurnChoice.Use, rulebook: Rulebook, dice: Dice): Stepped? =
    savedFrom(actor, choice.action, choice.target, rulebook, dice)?.thenDoneActing(actor)

/**
 * [actor]'s save action [action] forced on [target], as [forcedSave] says, with nothing after it; null where [action]
 * is no save action. A Legendary Action that makes one forces it so, off its turn.
 */
internal fun DndState.savedFrom(actor: ActorId, action: KnownAction.Id, target: ActorId, rulebook: Rulebook, dice: Dice): Stepped? {
    val monster = actors.getValue(actor)
    val save = monster.saveActionOf(action, rulebook)?.save ?: return null
    val paid = monster.useSpentOn(action, rulebook).map { Occurrence.Own(it) }
    val numbers = monster.numbers(rulebook)
    val rolled = save.damage.groupBy { it.type }.mapValues { (_, parts) -> parts.sumOf { it.amount.roll(numbers, dice, times = 1) } }
    val onSuccess = if (save.halved) SavedDamage.Half else SavedDamage.None
    // A save action plays the damage its data writes and nothing else:
    // shortcut: Slaying Bow without its kill at 100 HP or fewer (srd52 writes its damage alone), upgrade when the data
    // writes the kill and #277 S4 plays it.
    // shortcut: Infernal Tail without its wound (srd52 writes `onFail: []`), upgrade when the data writes the wound and
    // #277 S2 plays it.
    // shortcut: Mind Spike and Finger of Death played as plain saves, not as spells (no Concentration, no undead
    // rising; barred from spells all the same), upgrade when a stat block's spells play as spells.
    // shortcut: the log names the save, not the action, upgrade with #277 S2's view source name.
    val struck = savedAgainst(monster, save.ability, rolled, onSuccess, target, rulebook, dice, dc = save.dc)
    return SystemResult(events = paid + struck.events, next = struck.next)
}
