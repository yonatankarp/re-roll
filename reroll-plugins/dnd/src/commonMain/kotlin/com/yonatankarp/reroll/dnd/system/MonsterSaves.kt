package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Deed
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.sight.coverAgainst
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.sight.seesCreature
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// A stat block's actions that force a saving throw on one foe, as SRD 5.2.1 prints them: "Dexterity Saving Throw: DC N,
// one creature the monster can see within N feet. Failure: ... Success: Half damage." A failure may give conditions
// besides, as "Failure: The target has the Frightened condition until the end of the mummy's next turn."

/**
 * The saving throws [this] monster can force on its turn: each of its stat block's save actions it can afford with the
 * part of the turn it takes, its action or its Bonus Action (and of one of limited use, a use left; of a spell, while nothing bars it from spells), at each foe in the Initiative order it may harm
 * ([foesOf]), within the action's feet, not behind Total Cover, one it sees where the action prints that or fills an
 * area, and of a save that deals no damage,
 * one not immune to everything it leaves, and not one a save it succeeded on spares from it ([sparedFrom]); action by
 * action in the order printed, foe by foe.
 */
internal fun Actor.saveActions(state: DndState, rulebook: Rulebook): List<TurnChoice.Use> {
    // shortcut: only a monster of the enemies forces a printed save, a party-side stat block plays its attacks alone,
    // upgrade when the party's judge weighs a save action.
    if (build != null || side != Actor.Side.Enemy) return emptyList()
    return statBlock(rulebook).saveActions.flatMap { (place, action) ->
        val id = KnownAction.Id.Printed(place)
        val affords = if (action.bonusAction) budget.bonusAction else budget.action
        if (!affords || !hasUseOf(id, rulebook) || barredFrom(id, rulebook)) return@flatMap emptyList()
        foesSaving(action, place, state, rulebook).map { TurnChoice.Use(id, it.id, it.looks(rulebook)) }
    }
}

/**
 * The foes [this] monster's [action], printed at [place], can force its save on, as [saveActions] says, in the
 * Initiative order.
 */
internal fun Actor.foesSaving(action: Monster.SaveAction, place: Int, state: DndState, rulebook: Rulebook): List<Actor> =
    state.foesOf(this, rulebook)
        .filter { state.feetBetween(this, it) <= action.feet && state.coverAgainst(this, it) != Cover.Total }
        // Only a foe it sees where the action prints that; an area is aimed only at a foe it sees.
        .filter { (!action.seen && action.area == null) || state.seesCreature(this, it, rulebook) }
        // An area is aimed at a foe it would catch there.
        .filter { foe -> action.area == null || state.caughtAiming(this, action, place, foe).any { it.id == foe.id } }
        .filter { foe ->
            val save = action.save
            save.damage.isNotEmpty() || save.afflicts.any { foe.takes(it, rulebook) } || save.riders.any { foe.takes(it, rulebook) }
        }
        .filterNot { it.sparedFrom(this, place) }

/** [this] creature's save action that [action] names, where it is one; null for any other action. */
internal fun Actor.saveActionOf(action: KnownAction.Id, rulebook: Rulebook): Monster.SaveAction? = when (action) {
    is KnownAction.Id.Printed -> if (build == null) statBlock(rulebook).saveAction(action.index) else null
    is KnownAction.Id.Wielded, is KnownAction.Id.Thrown, KnownAction.Id.UnarmedStrike, is KnownAction.Id.Cast -> null
}

/**
 * [actor]'s save action [choice] at its one foe: a use spent first where it is of limited use, then its damage rolled
 * once, part by part in the order printed, then the foe's save against the printed DC ([savedAgainst]), with the
 * [luck] it chose of a Luck Point before it ([luckBefore]): a failure takes all of it, a success half of it, rounded
 * down, or none; then what follows its action. Null where [choice] is no save action.
 */
internal fun DndState.forcedSave(actor: ActorId, choice: TurnChoice.Use, rulebook: Rulebook, dice: Dice, luck: Luck? = null): Stepped? =
    savedFrom(actor, choice.action, choice.target, rulebook, dice, luck)?.thenDoneActing(actor)

/**
 * [actor]'s save action [action] forced on [target], as [forcedSave] says, the target spending a Luck Point on it where
 * its [luck] says, and on as many of its [othersSaving] as it prints besides, all against the same
 * damage, one after another ([savesAgainstAction]); null where [action] is no save action. One with an area,
 * aimed at [target], spends its use and begins its Concentration where it asks for it, rolls its damage once, then
 * lets every creature it catches there ([caughtAiming]) save one after another in a [DndFrame.Burst], [target] first
 * with its [luck]. A Legendary Action that makes one forces it so, off its turn.
 */
internal fun DndState.savedFrom(
    actor: ActorId,
    action: KnownAction.Id,
    target: ActorId,
    rulebook: Rulebook,
    dice: Dice,
    luck: Luck? = null,
): Stepped? {
    val monster = actors.getValue(actor)
    val saveAction = monster.saveActionOf(action, rulebook) ?: return null
    val save = saveAction.save
    // What the deed ends on the monster: one that is a spell is a spell cast, and its damage damage dealt.
    // shortcut: damage dealt ends it as the action is taken, even where the target takes none, upgrade when damage keeps
    // who dealt it.
    val deeds = listOfNotNull(Deed.SpellCast.takeIf { saveAction.spell }, Deed.DamageDealt.takeIf { save.damage.isNotEmpty() })
    val paid = (monster.useSpentOn(action, rulebook) + monster.endedByItsDeeds(*deeds.toTypedArray())).map { Occurrence.Own(it) }
    val numbers = monster.numbers(rulebook)
    val rolled = save.damage.groupBy { it.type }.mapValues { (_, parts) -> parts.sumOf { it.amount.roll(numbers, dice, times = 1) } }
    // A save action plays the damage its data writes and nothing else:
    // shortcut: Slaying Bow without its kill at 100 HP or fewer (srd52 writes its damage alone), upgrade when the data
    // writes the kill and #277 S4 plays it.
    // shortcut: Infernal Tail without its wound (srd52 writes `onFail: []`), upgrade when the data writes the wound as
    // a condition or a mark the save plays.
    // shortcut: Mind Spike and Finger of Death played as plain saves, not as spells (no Concentration, no undead
    // rising; barred from spells all the same), upgrade when a stat block's spells play as spells.
    // shortcut: the log names the save, not the action, upgrade with #277 S2's view source name.
    val place = when (action) {
        is KnownAction.Id.Printed -> action.index
        is KnownAction.Id.Wielded, is KnownAction.Id.Thrown, KnownAction.Id.UnarmedStrike, is KnownAction.Id.Cast -> return null
    }
    val source = ActiveEffect.Source.ofPrinted(place)
    val begun = if (save.afflicts.map { it.lasts }.filterIsInstance<Monster.Lasting.Minutes>().any { it.concentration }) concentrationBegun(monster, source) else emptyList()
    // An area's creatures save one after another in its burst, the foe it is aimed at first, so the Luck Point it chose
    // before goes on its own save.
    if (saveAction.area != null) {
        val caught = caughtAiming(monster, saveAction, place, actors.getValue(target)).map { it.id }
        val burst = DndFrame.Burst(actor, action, target, rolled, caught, released = emptyList(), luck = luck).takeIf { caught.isNotEmpty() }
        return SystemResult(events = paid + begun.map { Occurrence.Own(it) }, next = listOfNotNull(burst).map { Next.Run(it) })
    }
    val targets = listOf(target) + monster.othersSaving(saveAction, place, target, this, rulebook)
    val saves = afterOwn(begun.map { Occurrence.Own(it) })
        .savesAgainstAction(DndFrame.SavesAgainstAction(actor, place, rolled, targets, released = emptyList(), luck), rulebook, dice)
    return SystemResult(events = paid + begun.map { Occurrence.Own(it) } + saves.events, next = saves.next)
}

/**
 * The foes besides [first] that [this] monster's [action], printed at [place], forces its save on, up to as many as it
 * prints: of those it may force it on ([foesSaving]), each within the action's `within` feet of [first] and not behind
 * Total Cover from it where it prints that, the nearest to the monster first, then in the Initiative order.
 */
internal fun Actor.othersSaving(action: Monster.SaveAction, place: Int, first: ActorId, state: DndState, rulebook: Rulebook): List<ActorId> {
    val firstFoe = state.actors.getValue(first)
    return foesSaving(action, place, state, rulebook)
        .filter { it.id != first }
        .filter { foe -> action.within?.let { state.feetBetween(firstFoe, foe) <= it } ?: true }
        // A leap goes from the first target, so it needs a clear path from there too, not only from the monster.
        .filter { foe -> action.within == null || state.coverAgainst(firstFoe, foe) != Cover.Total }
        .sortedBy { state.feetBetween(this, it) }
        .take(action.count - 1)
        .map { it.id }
}

/**
 * [frame]'s save action forced on each of its targets in turn: the target's save against the printed DC
 * ([savedAgainst]), a failure taking all the damage rolled and the conditions the save gives (each it isn't immune to),
 * a success half of it, rounded down, or none, and the immunity the save leaves. Each saves in the state those before
 * it left; one gone by then makes none. One that may spend a Luck Point on its save is asked before it (the first's
 * [DndFrame.SavesAgainstAction.luck] already chosen); one that may strike back at the monster is offered it right after
 * its own damage, then makes its save to keep Concentration through that damage, before the next saves: the saves go on
 * from the next in a [DndFrame.SavesAgainstAction]. What an older step [DndFrame.SavesAgainstAction.released] runs last.
 * Nothing where the monster is gone or prints no save action at that place.
 */
internal fun DndState.savesAgainstAction(frame: DndFrame.SavesAgainstAction, rulebook: Rulebook, dice: Dice): Stepped {
    val letPass = SystemResult<DndEvent, DndFrame, DndResume>(next = frame.released.map { Next.Run(it) })
    val monster = actors[frame.actor] ?: return letPass
    val save = monster.saveActionOf(KnownAction.Id.Printed(frame.place), rulebook)?.save ?: return letPass
    val onSuccess = if (save.halved) SavedDamage.Half else SavedDamage.None
    val events = mutableListOf<Occurrence<DndEvent>>()
    val left = frame.released
    var now = this
    frame.targets.forEachIndexed { index, target ->
        val saving = now.actors[target] ?: return@forEachIndexed
        val chosen = if (index == 0) frame.luck else null
        val lucked = DndFrame.SavesAgainstAction(frame.actor, frame.place, frame.rolled, frame.targets.drop(index), left, chosen)
        now.luckBeforeSaving(lucked, save.ability, target, rulebook)?.let { return SystemResult(events = events, next = listOf(it)) }
        val (given, spared) = now.leftBy(monster, frame.place, save, target, rulebook)
        val spent = saving.luckSpent(chosen, Passive.Lucky.Test.Save, rulebook)
        events += spent
        val struck = now.afterOwn(spent).savedAgainst(
            monster, save.ability, frame.rolled, onSuccess, target, rulebook, dice, dc = save.dc,
            advantage = saving.spendsLuck(chosen, Passive.Lucky.Test.Save, rulebook), onAFailure = given[null].orEmpty(),
            onASuccess = spared, onAFailureBy = given.byMargin(), edges = save.edges, drains = save.drainFrom(frame.place),
        )
        events += struck.events
        now = now.afterOwn(spent + struck.events)
        // Striking back at the monster comes right after the damage, before Concentration, as after a save spell's.
        val offer = now.strikeBackOffer(target, frame.actor, struck.events.takenBy(target), rulebook)
        if (offer == null && struck.next.isEmpty()) return@forEachIndexed
        val rest = frame.targets.drop(index + 1)
        val after = if (rest.isEmpty()) {
            left.map { Next.Run(it) }
        } else {
            listOf(Next.Run(DndFrame.SavesAgainstAction(frame.actor, frame.place, frame.rolled, rest, left)))
        }
        return SystemResult(events = events, next = listOfNotNull(offer).map { Next.Run(it) } + struck.next + after)
    }
    return SystemResult(events = events, next = left.map { Next.Run(it) })
}

/**
 * What [giver]'s [save], printed at [place], leaves on [target]: on a failure each condition it gives that the target
 * takes ([takes]), unless it has the worse one a second failure left it already, grouped by the margin it needs (null
 * for any failure), its riders with those any failure gives ([ridersOf]), and on a success the immunity it leaves, if any
 * ([immunityOf]).
 */
internal fun DndState.leftBy(giver: Actor, place: Int, save: Monster.Save, target: ActorId, rulebook: Rulebook): Pair<Map<Int?, List<DndEvent>>, List<DndEvent>> {
    val saving = actors.getValue(target)
    val source = ActiveEffect.Source.ofPrinted(place)
    // A condition tied to another is not given to a creature immune to that other, which it would end with at once.
    val afflicts = save.afflicts.filter { saving.takes(it, rulebook) }.filterNot { saving.worseAlready(it, source, giver) }
    val conditions = afflicts.groupBy({ it.failedBy }, { DndEvent.EffectAdded(target, afflictionOf(giver, source, save, it, target)) })
    val riders = save.riders.filter { saving.takes(it, rulebook) }.flatMap { ridersOf(giver, source, it, target) }.map { DndEvent.EffectAdded(target, it) }
    val given = if (riders.isEmpty()) conditions else conditions + (null to conditions[null].orEmpty() + riders)
    val spared = listOfNotNull(save.immunity?.let { DndEvent.EffectAdded(target, immunityOf(giver, place, it)) })
    return given to spared
}

/**
 * Whether [this] creature takes the condition [given] on a failure: one it is not immune to, nor to the condition it is
 * tied to, which it would end with at once, and no larger than the size it prints.
 *
 * shortcut: a creature whose size the rules do not know takes no condition that prints one (weaker), upgrade when every
 * creature in a fight has a size.
 */
private fun Actor.takes(given: Monster.Afflict, rulebook: Rulebook): Boolean = !immuneTo(given.condition, rulebook) &&
    given.endsWith?.let { root -> immuneTo(root, rulebook) } != true &&
    (given.largest == null || noLargerThan(given.largest, rulebook))

// Whether what [rider] leaves takes hold of [this] creature: always, but what ends with a condition not on one immune to it.
private fun Actor.takes(rider: Monster.Save.Rider, rulebook: Rulebook): Boolean = when (rider) {
    is Monster.Save.Rider.DamageAtItsTurnEnd, Monster.Save.Rider.LowersItsMaxHp -> true
    is Monster.Save.Rider.Hampers -> rider.endsWith?.let { immuneTo(it, rulebook) } != true
}

// Whether [this] creature has what a second failure of the same save of [giver]'s left it, so a new first failure adds
// nothing: a save against the lesser condition made again would end the worse one with it.
// shortcut: caught again by the same breath, it is given neither condition anew, where the text begins the two failures
// again and so would lengthen the worse one (weaker), upgrade when an effect of a source can be ended without its others.
private fun Actor.worseAlready(given: Monster.Afflict, source: ActiveEffect.Source, giver: Actor): Boolean = given.worse?.let { worse ->
    effects.any { it.source == source && it.caster == giver.id && it.what == ActiveEffect.What.Has(worse.condition) }
} ?: false

/** The source that lowers a Hit Point maximum where a failure of [this] save, printed at [place], does; null for any other. */
internal fun Monster.Save.drainFrom(place: Int): ActiveEffect.Source? =
    ActiveEffect.Source.ofPrinted(place).takeIf { Monster.Save.Rider.LowersItsMaxHp in riders }

// What [rider] of [giver]'s save, [source], leaves on [target], which failed it: damage at the end of its next turn,
// or what hampers its turns until that turn ends. A maximum lowered is the damage's own ([maxHpLowered]).
private fun DndState.ridersOf(giver: Actor, source: ActiveEffect.Source, rider: Monster.Save.Rider, target: ActorId): List<ActiveEffect> = when (rider) {
    is Monster.Save.Rider.DamageAtItsTurnEnd -> listOf(
        ActiveEffect(
            source, giver.id, ActiveEffect.What.Changes(Modifier.DamageAtTurnEnd(rider.dice, rider.type)), ActiveEffect.Lasts.UntilEnded,
            nextTurnOf(target)?.copy(atItsTurnEnd = true),
        ),
    )
    Monster.Save.Rider.LowersItsMaxHp -> emptyList()
    is Monster.Save.Rider.Hampers -> {
        val (lasts, runsOut) = checkNotNull(untilAMoment(Monster.Lasting.UntilTheTargetsNextTurnEnds, target))
        rider.by.map { ActiveEffect(source, giver.id, ActiveEffect.What.Changes(it.modifier), lasts, runsOut, endsWith = rider.endsWith) }
    }
}

private val Monster.Save.Rider.Hampers.Hindrance.modifier: Modifier
    get() = when (this) {
        Monster.Save.Rider.Hampers.Hindrance.NoReactions -> Modifier.NoReactions
        Monster.Save.Rider.Hampers.Hindrance.OneActionOrBonusAction -> Modifier.OneActionOrBonusAction
        Monster.Save.Rider.Hampers.Hindrance.HalfSpeed -> Modifier.HalfSpeed
    }

/** The conditions [leftBy] gives only on a failure by a margin, by that margin. */
internal fun Map<Int?, List<DndEvent>>.byMargin(): Map<Int, List<DndEvent>> = mapNotNull { (by, events) -> by?.let { it to events } }.toMap()

/**
 * Whether [this] creature is spared [giver]'s action printed at [place] by a save it succeeded on: an immunity left by
 * that giver's action at that place, or by the action at that place of any creature of the giver's stat block where the
 * immunity is its kin's.
 */
internal fun Actor.sparedFrom(giver: Actor, place: Int): Boolean = effects.any { effect ->
    listOfNotNull(effect.modifier).filterIsInstance<Modifier.ImmuneAfterSave>().any {
        when (val of = it.of) {
            is Modifier.ImmuneAfterSave.Of.Giver -> effect.caster == giver.id && of.place == place
            is Modifier.ImmuneAfterSave.Of.Kin -> giver.statBlockId == of.monster && of.place == place
            is Modifier.ImmuneAfterSave.Of.Spell -> false
        }
    }
}

/**
 * The immunity [giver]'s action printed at [place] leaves on a creature that succeeds on its save, for [immunity]'s
 * minutes: lasting past the fight for each whole hour of them, rounded down, through every fight; one under an hour
 * runs out after its ten rounds a minute.
 */
private fun DndState.immunityOf(giver: Actor, place: Int, immunity: Monster.Immunity): ActiveEffect {
    val of = if (immunity.kin) Modifier.ImmuneAfterSave.Of.Kin(checkNotNull(giver.statBlockId) { "Only a stat block forces a printed save" }, place) else Modifier.ImmuneAfterSave.Of.Giver(place)
    val hours = immunity.minutes / MINUTES_AN_HOUR
    // shortcut: an immunity under an hour ends with its fight, upgrade when time between fights counts minutes.
    val runsOut = if (hours >= 1) null else ActiveEffect.RunsOut(giver.id, roundNow() + ROUNDS_A_MINUTE * immunity.minutes)
    return ActiveEffect(
        ActiveEffect.Source.ofPrinted(place), giver.id, ActiveEffect.What.Changes(Modifier.ImmuneAfterSave(of)),
        ActiveEffect.Lasts.UntilEnded, runsOut, lingers = if (hours >= 1) ActiveEffect.Lingers.Lasting(hours) else null,
    )
}

/**
 * The effect [giver]'s [save], [source], leaves on [target] that failed it, giving [afflict]'s condition: until the
 * start or the end of the giver's next turn, until the end of the target's next turn, or for its minutes (ten rounds
 * each, held with the giver's Concentration where it is), lingering past the fight for each whole hour of them it
 * holds, rounded down, but one another creature can shake off; saved against again at the end of each of the target's
 * turns where it repeats, ended by damage or a shake where it says so, and with the condition it is tied to.
 */
private fun DndState.afflictionOf(giver: Actor, source: ActiveEffect.Source, save: Monster.Save, afflict: Monster.Afflict, target: ActorId): ActiveEffect {
    val kept = keptFor(afflict.lasts, ActiveEffect.RunsOut(giver.id, roundNow()), target, afflict.shaken)
    return ActiveEffect(
        source, giver.id, ActiveEffect.What.Has(afflict.condition), kept.lasts, kept.runsOut,
        endsOnDamage = afflict.endsOnDamage,
        shaken = afflict.shaken,
        endsWith = afflict.endsWith,
        repeats = ActiveEffect.RepeatedSave(save.ability, save.dc, afflict.worse?.condition).takeIf { afflict.repeats },
        lingers = kept.lingers,
    )
}

/**
 * The worse [condition] a second failure leaves [target] in place of [first], which a stat block's action gave it: for as
 * long as the action prints, ended by damage where it says so and by a shake where the first was, with no more saves.
 * Null where its giver is gone from the fight or the action prints no such condition.
 *
 * shortcut: a second failure once the giver is gone from the fight leaves nothing (weaker), as how long the worse
 * condition lasts is read off the giver's stat block, upgrade when an effect keeps how long its worse condition lasts.
 *
 * shortcut: it is kept no longer than the action's data writes: a silver dragon's Paralyzed to the end of the target's
 * next turn, where the text repeats the save for up to a minute, and a gorgon's Petrified for a minute, where the text
 * gives it no end (weaker), upgrade when the data writes the one's saves and the rules keep a condition with no end.
 */
internal fun DndState.worseOfAStatBlock(first: ActiveEffect, condition: Condition, target: ActorId, rulebook: Rulebook): ActiveEffect? {
    val place = first.source.printedPlace ?: return null
    val giver = actors[first.caster] ?: return null
    val worse = giver.saveActionOf(KnownAction.Id.Printed(place), rulebook)?.save?.afflicts
        ?.find { first.what == ActiveEffect.What.Has(it.condition) }?.worse?.takeIf { it.condition == condition } ?: return null
    // The save made again ends the target's turn, so its minutes are counted from the end of that turn.
    val kept = keptFor(worse.lasts, ActiveEffect.RunsOut(target, roundNow(), atItsTurnEnd = true), target, first.shaken)
    return ActiveEffect(
        first.source, giver.id, ActiveEffect.What.Has(condition), kept.lasts, kept.runsOut,
        endsOnDamage = worse.endsOnDamage, shaken = first.shaken, lingers = kept.lingers,
    )
}

// How long an effect is kept in a fight: what ends it, when it runs out, if it does, and how long past the fight it
// lingers, if it does.
private class Keeping(val lasts: ActiveEffect.Lasts, val runsOut: ActiveEffect.RunsOut?, val lingers: ActiveEffect.Lingers?)

// The round of the fight a stat block forces its save in.
private fun DndState.roundNow(): Int = checkNotNull(combat) { "A stat block forces a save in a fight" }.round

// How long what a stat block leaves on [target] is kept, where it lasts as [lasting] says, its minutes counted from the
// moment of the fight it is [givenAt], one that can be [shaken] off or not.
private fun DndState.keptFor(lasting: Monster.Lasting, givenAt: ActiveEffect.RunsOut, target: ActorId, shaken: Boolean): Keeping {
    val moment = untilAMoment(lasting, target)
    return when (lasting) {
        Monster.Lasting.UntilItsNextTurnStarts, Monster.Lasting.UntilItsNextTurnEnds, Monster.Lasting.UntilTheTargetsNextTurnEnds,
        Monster.Lasting.UntilTheTurnEnds,
        ->
            Keeping(checkNotNull(moment).first, moment.second, null)
        is Monster.Lasting.Minutes -> Keeping(
            if (lasting.concentration) ActiveEffect.Lasts.WhileConcentrating else ActiveEffect.Lasts.UntilEnded,
            givenAt.copy(round = givenAt.round + ROUNDS_A_MINUTE * lasting.minutes),
            // shortcut: an hour's condition counts whole hours past the fight, rounded down, and one under an hour ends with
            // the fight (weaker), upgrade when time between fights counts minutes.
            // shortcut: a condition another creature can shake off ends with the fight (weaker), upgrade when the time
            // between fights offers the shake.
            (lasting.minutes / MINUTES_AN_HOUR).takeIf { it >= 1 && !lasting.concentration && !shaken }?.let(ActiveEffect.Lingers::Hours),
        )
    }
}

/**
 * How an effect a stat block gives on [target] lasts until the moment of the fight [lasting] names, and when it runs out:
 * until the start or the end of the giver's next turn, the end of the target's own next turn, or the end of the turn it is
 * given in; null for one kept for
 * minutes, which no moment ends.
 */
internal fun DndState.untilAMoment(lasting: Monster.Lasting, target: ActorId): Pair<ActiveEffect.Lasts, ActiveEffect.RunsOut?>? = when (lasting) {
    Monster.Lasting.UntilItsNextTurnStarts -> ActiveEffect.Lasts.UntilCastersNextTurn to null
    Monster.Lasting.UntilItsNextTurnEnds -> ActiveEffect.Lasts.UntilCastersNextTurnEnds to null
    Monster.Lasting.UntilTheTargetsNextTurnEnds -> ActiveEffect.Lasts.UntilEnded to nextTurnOf(target)?.copy(atItsTurnEnd = true)
    Monster.Lasting.UntilTheTurnEnds -> ActiveEffect.Lasts.UntilEnded to combat?.let { ActiveEffect.RunsOut(it.current, it.round, atItsTurnEnd = true) }
    is Monster.Lasting.Minutes -> null
}
