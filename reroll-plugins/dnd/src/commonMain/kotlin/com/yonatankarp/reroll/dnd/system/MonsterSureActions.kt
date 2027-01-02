package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Deed
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.sight.coverAgainst
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.sight.seesCreature
import com.yonatankarp.reroll.dnd.sight.squareOf
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// A stat block's actions that land with no attack roll and no saving throw: damage at a foe, as a night hag's Magic
// Missile; Hit Points given back to one of its side, as a priest's Healing Word; a foe its own action holds pulled to
// it, as an ettercap's Reel; a condition given to itself or one of its side, as an imp's Invisibility.

/**
 * The sure actions [this] monster can take on its turn: each of its stat block's it can afford with the part of the turn
 * it takes (and of one of limited use, a use left; of a spell, while nothing bars it from spells), at each creature it
 * reaches ([reachedBy]), in the Initiative order; action by action in the order printed.
 */
internal fun Actor.sureActions(state: DndState, rulebook: Rulebook): List<TurnChoice.Use> {
    // shortcut: only a monster of the enemies takes a sure action, as only one forces a printed save; a party-side stat
    // block plays its attacks alone, upgrade when the party's judge weighs a sure action.
    if (build != null || side != Actor.Side.Enemy) return emptyList()
    return statBlock(rulebook).sureActions.flatMap { (place, action) ->
        val id = KnownAction.Id.Printed(place)
        val affords = if (action.bonusAction) budget.bonusAction else budget.action
        if (!affords || !hasUseOf(id, rulebook) || barredFrom(id, rulebook)) return@flatMap emptyList()
        state.reachedBy(this, action.does, rulebook).map { TurnChoice.Use(id, it.id, it.looks(rulebook)) }
    }
}

/**
 * The creatures [actor]'s sure action that [does] so reaches, in the Initiative order, each within its feet and not
 * behind Total Cover: for damage, each foe it sees; for a heal, each of its side that is not dead and
 * that it sees, itself too unless it may not; for a pull, each foe it sees that the action it names holds Restrained and
 * that would move; for a condition, itself alone or each of its side within its feet, itself too, but none immune to
 * the condition; for a shift, itself, in no form and not in that shape already.
 */
internal fun DndState.reachedBy(actor: Actor, does: Monster.SureAction.Does, rulebook: Rulebook): List<Actor> = when (does) {
    is Monster.SureAction.Does.Deals -> foesOf(actor, rulebook).filter { within(actor, it, does.feet) && seesCreature(actor, it, rulebook) }
    // shortcut: a heal reaches only one of its side it sees, as Healing Word prints, though Cure Wounds' touch needs no
    // sight (weaker); upgrade when the data marks which heals need sight.
    is Monster.SureAction.Does.Heal -> alliesReached(actor, does.feet, does.notSelf).filter { it.id == actor.id || seesCreature(actor, it, rulebook) }
    is Monster.SureAction.Does.Pull -> foesOf(actor, rulebook)
        .filter { within(actor, it, does.feet) && seesCreature(actor, it, rulebook) }
        .filter { it.heldBy(actor, does.heldBy, rulebook) && pulledAlong(squareOf(actor), it, does.pulls) != null }
    is Monster.SureAction.Does.Gives -> (if (does.feet == null) listOf(actor) else alliesReached(actor, does.feet))
        .filterNot { it.immuneTo(does.condition, rulebook) }
    // A creature in another's form plays that stat block, whose shapes are none of its own.
    is Monster.SureAction.Does.ShapeShift -> listOf(actor).filter { it.form == null && it.statBlock(rulebook).shape?.name != does.shape }
}

private fun DndState.within(actor: Actor, target: Actor, feet: Int): Boolean =
    feetBetween(actor, target) <= feet && coverAgainst(actor, target) != Cover.Total

/** Whether [this] creature is Restrained by [holder]'s action printed as [name]. */
private fun Actor.heldBy(holder: Actor, name: String, rulebook: Rulebook): Boolean {
    val place = holder.statBlock(rulebook).placeOf(name) ?: return false
    return effects.any { it.caster == holder.id && it.what == ActiveEffect.What.Has(Condition.Restrained) && it.source == ActiveEffect.Source.ofPrinted(place) }
}

/** [this] creature's sure action that [action] names, where it is one; null for any other action. */
internal fun Actor.sureActionOf(action: KnownAction.Id, rulebook: Rulebook): Monster.SureAction? = when (action) {
    is KnownAction.Id.Printed -> if (build == null) statBlock(rulebook).sureAction(action.index) else null
    is KnownAction.Id.Wielded, is KnownAction.Id.Thrown, KnownAction.Id.UnarmedStrike, is KnownAction.Id.Cast -> null
}

/**
 * [actor]'s sure action [choice] at its one creature: a use spent first where it is of limited use, and what the deed
 * ends on the actor (one that is a spell is a spell cast, and its damage damage dealt: ended as the action is taken),
 * then what it does ([sureDone]), then what follows its action. A spell's damage at a creature that may ward itself
 * against the spell ([wardAgainst]) waits for the ward offered first, and is done in its own frame. Null where [choice]
 * is no sure action.
 */
internal fun DndState.sureActed(actor: ActorId, choice: TurnChoice.Use, rulebook: Rulebook, dice: Dice): Stepped? {
    val monster = actors.getValue(actor)
    val action = monster.sureActionOf(choice.action, rulebook) ?: return null
    val place = when (val id = choice.action) {
        is KnownAction.Id.Printed -> id.index
        is KnownAction.Id.Wielded, is KnownAction.Id.Thrown, KnownAction.Id.UnarmedStrike, is KnownAction.Id.Cast -> return null
    }
    // shortcut: damage dealt ends it as the action is taken, even where the target takes none, upgrade when damage keeps
    // who dealt it.
    val deeds = listOfNotNull(Deed.SpellCast.takeIf { action.spell != null }, Deed.DamageDealt.takeIf { action.does is Monster.SureAction.Does.Deals })
    val paid = (monster.useSpentOn(choice.action, rulebook) + monster.endedByItsDeeds(*deeds.toTypedArray())).map { Occurrence.Own(it) }
    val warded = action.spell?.takeIf { action.does is Monster.SureAction.Does.Deals }
        ?.let { spell -> wardsOffered(actor, spell, listOf(choice.target), rulebook) }.orEmpty()
    if (warded.isNotEmpty()) {
        val done = DndFrame.SureDone(actor, KnownAction.Id.Printed(place), choice.target)
        return SystemResult<DndEvent, DndFrame, DndResume>(events = paid, next = (warded + done).map { Next.Run(it) }).thenDoneActing(actor)
    }
    val already = action.spell?.takeIf { action.does is Monster.SureAction.Does.Deals }
        ?.let { spell -> wardedAlready(spell, listOf(choice.target), rulebook) }.orEmpty()
    val done = afterOwn(paid).sureDone(monster, place, action, choice.target, rulebook, dice)
    return SystemResult(events = paid + already + done.events, next = done.next).thenDoneActing(actor)
}

/** What [frame]'s sure action does to its target once any ward against it was answered ([sureDone]); nothing once either is gone. */
internal fun DndState.sureDone(frame: DndFrame.SureDone, rulebook: Rulebook, dice: Dice): Stepped {
    val actor = actors[frame.actor]?.takeIf { frame.target in actors } ?: return SystemResult()
    val action = actor.sureActionOf(frame.action, rulebook) ?: return SystemResult()
    return sureDone(actor, frame.action.index, action, frame.target, rulebook, dice)
}

/**
 * What [actor]'s sure [action] printed at [place] does to [target]: each projectile's damage rolled, part by part in the
 * order printed, and dealt in turn, those after the target drops lost, and none of it for a spell the target is warded
 * against ([untouchedBy]), the target's save to keep its Concentration through each projectile that hurt it run next
 * ([concentrationSaves]); the heal rolled and given, no more
 * than the Hit Points the target has room for and never below 0, nothing for one that can't regain Hit Points; the
 * target pulled straight toward the actor as far as it goes; the condition given, the actor's Concentration begun on it
 * (ending any it held), running out ten rounds on for each of its minutes and ended by the target's deeds it names; the
 * shape taken ([shifted]).
 */
private fun DndState.sureDone(actor: Actor, place: Int, action: Monster.SureAction, target: ActorId, rulebook: Rulebook, dice: Dice): Stepped {
    val numbers = actor.numbers(rulebook)
    return when (val does = action.does) {
        is Monster.SureAction.Does.Deals -> {
            if (action.spell?.let { actors.getValue(target).untouchedBy(it, rulebook) } == true) return SystemResult()
            var state = this
            val events = mutableListOf<Occurrence<DndEvent>>()
            val saves = mutableListOf<Next.Run<DndFrame>>()
            repeat(does.projectiles) {
                if (state.actors.getValue(target).isDown) return SystemResult(events = events, next = saves)
                val rolled = does.damage.groupBy { it.type }.mapValues { (_, parts) -> parts.sumOf { it.amount.roll(numbers, dice, times = 1) } }
                val dealt = state.dealt(target, rolled, critical = false, rulebook, dice)
                events += dealt
                saves += state.concentrationSaves(dealt)
                state = state.afterOwn(dealt)
            }
            SystemResult(events = events, next = saves)
        }
        is Monster.SureAction.Does.Heal -> {
            val healed = actors.getValue(target)
            if (healed.cannotHeal) return SystemResult()
            val room = maxOf(0, healed.maxHp(rulebook) - maxOf(healed.hp, 0))
            SystemResult(events = listOf(Occurrence.Own(DndEvent.Healed(target, minOf(maxOf(0, does.amount.roll(numbers, dice, times = 1)), room)))))
        }
        is Monster.SureAction.Does.Pull ->
            SystemResult(events = listOfNotNull(pulledAlong(squareOf(actor), actors.getValue(target), does.pulls)?.let { Occurrence.Own(DndEvent.Moved(target, it.last(), 0, it)) }))
        is Monster.SureAction.Does.Gives -> {
            val source = ActiveEffect.Source.ofPrinted(place)
            val round = checkNotNull(combat) { "A stat block takes its action in a fight" }.round
            val given = ActiveEffect(
                source, actor.id, ActiveEffect.What.Has(does.condition), ActiveEffect.Lasts.WhileConcentrating,
                ActiveEffect.RunsOut(actor.id, round + ROUNDS_A_MINUTE * does.minutes), endedBy = does.endedBy,
            )
            SystemResult(events = (concentrationBegun(actor, source) + DndEvent.EffectAdded(target, given)).map { Occurrence.Own(it) })
        }
        is Monster.SureAction.Does.ShapeShift -> SystemResult(events = actor.shifted(place, does.shape, rulebook).map { Occurrence.Own(it) })
    }
}

/**
 * The squares [target] is pulled through up to [feet] straight toward [toward], from its own to where it ends up: null
 * when it can't move, or either has no square.
 */
private fun DndState.pulledAlong(toward: Square?, target: Actor, feet: Int): List<Square>? {
    val combat = combat ?: return null
    val start = combat.placement.positions[target.id] ?: return null
    if (toward == null) return null
    val blocked = actors.values.filter { it.id != target.id && !it.isDead }.mapNotNull { combat.placement.positions[it.id] }
    return combat.terrain.pulled(toward, start, feet, blocked.toSet())
}
