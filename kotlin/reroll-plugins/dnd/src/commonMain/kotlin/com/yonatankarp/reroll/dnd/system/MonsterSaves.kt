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
 * action it still has (and of one of limited use, a use left), at each foe in the Initiative order it may harm
 * ([foesOf]), within the action's feet, not behind Total Cover, and one it sees; action by action in the order printed,
 * foe by foe.
 */
internal fun Actor.saveActions(state: DndState, rulebook: Rulebook): List<TurnChoice.Use> {
    // shortcut: only a monster of the enemies forces a printed save; one on the party's side plays its attacks alone,
    // weaker than printed. Upgrade when the party's judge weighs a save action.
    if (!budget.action || build != null || side != Actor.Side.Enemy) return emptyList()
    return statBlock(rulebook).saveActions.flatMap { (place, action) ->
        val id = KnownAction.Id.Printed(place)
        if (!hasUseOf(id, rulebook)) return@flatMap emptyList()
        state.foesOf(this, rulebook)
            .filter { state.feetBetween(this, it) <= action.feet && state.coverAgainst(this, it) != Cover.Total }
            .filter { state.seesCreature(this, it, rulebook) }
            .map { TurnChoice.Use(id, it.id, it.looks(rulebook)) }
    }
}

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
internal fun DndState.forcedSave(actor: ActorId, choice: TurnChoice.Use, rulebook: Rulebook, dice: Dice): Stepped? {
    val monster = actors.getValue(actor)
    val save = monster.saveActionOf(choice.action, rulebook)?.save ?: return null
    val paid = monster.useSpentOn(choice.action, rulebook).map { Occurrence.Own(it) }
    val numbers = monster.numbers(rulebook)
    val rolled = save.damage.groupBy { it.type }.mapValues { (_, parts) -> parts.sumOf { it.amount.roll(numbers, dice, times = 1) } }
    val onSuccess = if (save.halved) SavedDamage.Half else SavedDamage.None
    val struck = savedAgainst(monster, save.ability, rolled, onSuccess, choice.target, rulebook, dice, dc = save.dc)
    return SystemResult(events = paid + struck.events, next = struck.next + doneActing(actor))
}
