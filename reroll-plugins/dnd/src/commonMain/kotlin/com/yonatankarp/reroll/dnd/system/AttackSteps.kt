package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.sight.squareOf
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// The steps of an attack in a fight: the roll, the reroll or the kept miss, the hit or the miss dealt, the mastery after
// it, a spell attack's burst, and a thrown weapon landing.

/**
 * The attack roll, reported, where it goes ([aimOf]): lost, it is told and nothing is rolled, spent or thrown; the player
 * whose target is gone with two or more foes in reach is asked where it goes ([ChooseRetarget]). An Opportunity Attack
 * spends its attacker's Reaction as it is made, not again when it is rolled once more; one made fresh by an attacker
 * with no Reaction left, which only a damaged save holds, is let pass: nothing is rolled, spent or thrown. A hit is dealt next, at whoever
 * the attack went to, unless the target takes a Reaction to it: warding itself, when it misses after all, or making the
 * attacker roll again ([rollAgainFor]). The player is asked whether to ([ReactionOffer]), anyone else takes the first
 * unasked. The player missing with Heroic Inspiration is asked whether to spend it on a reroll. A roll made [again],
 * the reroll itself, is asked nothing. An attack its target's stat block redirects ([redirected]) is made at the ally
 * it swaps with instead, before anything is rolled. A hit its target's stat block parries, and strikes back at with an
 * attack once missed ([riposteOf]), is a miss before any of this, then that attack is made. A hit its target's stat block parries ([parried]) is a miss before any of this. A thrown weapon lands by whoever the attack went to once the hit or the miss is
 * dealt, after any Reaction to it; a roll again throws it from the roll made again.
 *
 * Before the d20 is drawn, at whoever the attack goes to, a Luck Point may be asked about ([luckBefore]): the answer
 * runs this step again with what was chosen, the point spent with the roll it changes ([luckOn]: only where it can be),
 * and kept on its reroll, which neither asks nor spends it again.
 */
internal fun attackRolled(
    state: DndState,
    frame: DndFrame.AttackRoll,
    rulebook: Rulebook,
    dice: Dice,
    again: D20Test.Again? = null,
): Stepped {
    if (frame.opportunity && !frame.again && state.actors[frame.attacker]?.budget?.reaction == false) return SystemResult()
    val aim = state.aimOf(
        frame.attacker, frame.action, frame.target, rulebook, frame.leapt.isNotEmpty(), frame.opportunity, frame.provokedFrom,
    )
    val target = when (aim) {
        is AttackAim.At -> aim.target
        AttackAim.Unmade -> return SystemResult()
        is AttackAim.Lost -> return SystemResult(
            events = listOf(Occurrence.Own(DndEvent.AttackLost(frame.attacker, frame.action, frame.target, aim.why))),
        )
        is AttackAim.Among -> {
            val choice = ChooseRetarget(frame.attacker, frame.action, frame.slot, frame.type, frame.withoutModifier, aim.foes)
            val asked = Decision(
                "dnd5.5e:retarget:${frame.attacker.value}", frame.attacker, "Where does the attack go now?", choice.options, choice,
            )
            return SystemResult(next = listOf(Next.Ask(asked)))
        }
    }
    // A stat block's Redirect hands the attack on to an ally before anything is rolled.
    if (again == null) state.redirected(frame, state.actors.getValue(target), rulebook)?.let { return it }
    if (again == null && frame.luck == null) {
        state.luckBefore(frame, state.attackAimed(frame.attacker, frame.action, target, rulebook), rulebook)?.let { return SystemResult(next = listOf(it)) }
    }
    val luck = state.luckOn(frame.luck, frame.attacker, target, rerolled = again != null, rulebook)
    val rolled = state.attackRoll(frame.attacker, frame.action, target, rulebook, dice, again, luck)
    // A stat block's Parry turns the hit into a miss before anything else answers it.
    val attack = state.attackAimed(frame.attacker, frame.action, rolled.target, rulebook).known.attack
    val parry = parried(rolled.report, attack, state.actors.getValue(rolled.target), rulebook)
    val report = parry?.report ?: rolled.report
    val attacker = state.actors.getValue(frame.attacker)
    val reaction = listOfNotNull(
        DndEvent.BudgetSpent(frame.attacker, Actor.Budget.Part.Reaction).takeIf { frame.opportunity && attacker.budget.reaction },
    )
    // A Light weapon's attack marks the turn as it is made, so a lost one opens no off-hand attack; a reroll marks nothing more.
    val light = !frame.opportunity && state.combat?.current == frame.attacker &&
        Actor.TurnMark.LightAttack(frame.action) !in attacker.usedThisTurn
    val marked = if (light) attacker.lightAttackMarks(frame.action, rulebook) else emptyList()
    val lucky = if (again == null) state.luckSpentOn(luck, frame.attacker, rolled.target, rulebook) else emptyList()
    // An attack roll against a foe extends what the attacker keeps up turn by turn.
    val parrying = parry?.spent.orEmpty()
    val reported = lucky + (reaction + marked + listOfNotNull(attacker.firstAttackRollMark(state)) + report + parrying + state.extendedBy(frame.attacker, rolled.target)).map { Occurrence.Own(it) }
    val against = when (val against = report.against) {
        is DndEvent.RollReported.Against.Attack -> against
        is DndEvent.RollReported.Against.Check, is DndEvent.RollReported.Against.Save, is DndEvent.RollReported.Against.Object ->
            error("An attack roll is reported against its target")
    }
    val spent = reported + rolled.spent.map { Occurrence.Own(it) }
    val thrown = throwOf(frame.attacker, frame.action, rolled.target)
    when (val outcome = against.outcome) {
        is AttackOutcome.Hit -> {
            val hit = DndFrame.ApplyHit(
                frame.attacker, frame.action, rolled.target, outcome.critical, rolled.edge, frame.withoutModifier,
                frame.slot, frame.leapt, frame.type,
            )
            val target = state.actors.getValue(rolled.target)
            val reactions = listOfNotNull(
                target.wardFor(report.total, against.armorClass, outcome.critical, rulebook),
                target.rollAgainFor(attacker, outcome.critical, rolled.spent.isNotEmpty() || frame.opportunity, state, rulebook),
            )
            if (reactions.isEmpty()) return SystemResult(events = spent, next = listOf(Next.Run(hit)) + thrown)
            val trigger = Trigger.Hit(hit, report.total, against.armorClass)
            if (target.id != ActorId.PLAYER) {
                // Anyone but the player takes the first at once: a ward, which turns the hit, before a roll again.
                val taken = reacted(DndFrame.React(target.id, reactions.first(), trigger), state, rulebook, dice)
                return SystemResult(events = spent + taken.events, next = taken.next)
            }
            // Asked whether to take one, nothing of the Reaction is spent yet.
            val offer = ReactionOffer(target.id, trigger, reactions)
            val asked = Decision(
                "dnd5.5e:reaction:${target.id.value}:hit",
                target.id,
                "An attack roll of ${report.total} hits you (AC ${against.armorClass}). Use your Reaction?",
                offer.options,
                offer,
            )
            return SystemResult(events = spent, next = listOf(Next.Ask(asked)))
        }
        AttackOutcome.Miss -> Unit
    }
    // shortcut: a miss the target parried is not offered a Heroic Inspiration reroll, which would roll against the Armor
    // Class the Parry no longer raises; weaker than printed for the player. Upgrade with the Parry kept for the reroll.
    if (attacker.id != ActorId.PLAYER || !attacker.heroicInspiration || again != null || parry != null) {
        val burst = state.afterOwn(spent).burstAfter(frame.attacker, frame.action, rolled.target, rulebook, dice)
        val riposte = state.afterOwn(spent).riposteOf(parry, rolled.target, frame.attacker, rulebook)
        return SystemResult(events = spent, next = missFollowUps(attacker, frame.action, rolled.target, frame.slot, frame.type, rulebook) + burst + thrown + riposte)
    }
    // Asked whether to reroll, nothing the roll would spend is spent yet, and a thrown weapon is still in hand.
    // The reroll is at whoever the attack went to, which may not be the creature first aimed at.
    val missed = MissedAttack(
        frame.attacker, frame.action, rolled.target, frame.withoutModifier, frame.slot, frame.leapt, frame.type, frame.opportunity,
        frame.provokedFrom, rolled.held.kept, rolled.held.added, frame.luck,
    )
    val asked = Decision(
        "dnd5.5e:inspiration:${attacker.id.value}",
        attacker.id,
        "${attacker.id.value} misses. Spend Heroic Inspiration to reroll?",
        missed.options,
        missed,
    )
    return SystemResult(events = reported, next = listOf(Next.Ask(asked)))
}

/** The burst [attacker]'s missed spell attack with [action] at [target] goes off in ([burstOf]), then a look at the fight. */
private fun DndState.burstAfter(attacker: ActorId, action: KnownAction.Id, target: ActorId, rulebook: Rulebook, dice: Dice): List<Next.Run<DndFrame>> =
    burstOf(attacker, action, target, rulebook, dice)?.let { listOf(Next.Run(it), Next.Run(DndFrame.CheckCombatEnd)) }.orEmpty()

/** [attacker]'s weapon landing by [target] when its [action] throws one. */
private fun throwOf(attacker: ActorId, action: KnownAction.Id, target: ActorId): List<Next.Run<DndFrame>> =
    listOfNotNull(action.thrownWeapon?.let { Next.Run(DndFrame.ThrowWeapon(attacker, it, target)) })

/**
 * What [attacker]'s miss with its [action] at [target] still sets off: half its damage when a miss deals that, a
 * levelled spell's cast with a [slot] of that level, of the damage [type] picked for it, then a mastered weapon's
 * mastery, as Graze's, and what a miss teaches the attacker ([studied]).
 */
private fun missFollowUps(
    attacker: Actor,
    action: KnownAction.Id,
    target: ActorId,
    slot: Spell.Level?,
    type: DamageType?,
    rulebook: Rulebook,
): List<Next.Run<DndFrame>> {
    val halved = if (attacker.halvesItsMiss(action)) {
        listOf(Next.Run(DndFrame.ApplyMiss(attacker.id, action, target, slot, type)))
    } else {
        emptyList()
    }
    val followed = attacker.masteryOf(action, rulebook) != null || attacker.studiesItsMisses
    val mastery = if (followed) {
        listOf(Next.Run(DndFrame.MasteryMiss(attacker.id, action, target)))
    } else {
        emptyList()
    }
    return halved + mastery
}

/** What the [hit] that is turned into a miss still sets off, as any miss ([missFollowUps]). */
private fun missFollowUps(attacker: Actor, hit: DndFrame.ApplyHit, rulebook: Rulebook): List<Next.Run<DndFrame>> =
    missFollowUps(attacker, hit.action, hit.target, hit.slot, hit.type, rulebook)

/**
 * [frame]'s Reaction taken: a ward cast at a hit turns it into a miss, which still sets off what a miss does; a
 * feature used at a hit makes the attacker roll again ([rolledAgain]); a spell cast at the creature that dealt the
 * damage strikes back at it ([struckBack]), as a feature that strikes back does ([featureStruckBack]); a ward cast at a
 * spell that targets the reactor wards it ([warded]). The Reaction is spent only now. Taken only while it is still one the rules
 * would offer at that trigger, by the creature hit or the one that took the damage, and for damage that was dealt;
 * otherwise the trigger is let pass, and nothing happens when a hit's attacker or target is gone.
 * shortcut: a damaged save's impossible reaction offer plays as let pass rather than refused as damaged, upgrade if the
 * kernel gains a state-aware resume check (owner decision).
 */
internal fun reacted(frame: DndFrame.React, state: DndState, rulebook: Rulebook, dice: Dice): Stepped = when (val trigger = frame.trigger) {
    is Trigger.Hit -> {
        val attacker = state.actors[trigger.hit.attacker]
        val reactor = state.actors[frame.reactor]
        when {
            attacker == null || trigger.hit.target !in state.actors -> SystemResult()
            reactor == null || reactor.id != trigger.hit.target || frame.reaction !in reactor.reactionsAt(trigger, attacker, state, rulebook) ->
                letPass(DndFrame.LetPass(frame.reactor, trigger), state, rulebook, dice)
            else -> when (val reaction = frame.reaction) {
                is Reaction.Cast -> {
                    val warded = reactor.wardCast(reaction, rulebook).map { Occurrence.Own(it) }
                    val burst = state.afterOwn(warded).burstAfter(attacker.id, trigger.hit.action, trigger.hit.target, rulebook, dice)
                    SystemResult(events = warded, next = missFollowUps(attacker, trigger.hit, rulebook) + burst + trigger.hit.thrown)
                }
                is Reaction.Feature -> state.rolledAgain(reactor, reaction, trigger.hit)
            }
        }
    }
    is Trigger.Damaged -> {
        val reactor = state.actors[frame.reactor]?.takeIf { it.id == trigger.bearer && trigger.amount > 0 }
        val strikes = reactor?.let { state.strikeBacksFor(it, trigger.source, rulebook) }.orEmpty()
        when (val reaction = frame.reaction) {
            !in strikes -> letPass(DndFrame.LetPass(frame.reactor, trigger), state, rulebook, dice)
            is Reaction.Cast -> state.struckBack(frame.reactor, reaction, trigger.source, rulebook, dice)
            is Reaction.Feature -> state.featureStruckBack(checkNotNull(reactor), reaction, trigger.source, rulebook, dice)
        }
    }
    is Trigger.Targeted -> state.warded(frame.reactor, frame.reaction, trigger, rulebook)
    is Trigger.DamageRolled -> state.dodged(frame.reactor, frame.reaction, trigger, rulebook, dice)
}

/**
 * The Reactions [this] creature may take at [trigger]'s hit by [attacker], in the order offered: a ward ([wardFor]),
 * then a feature that makes the attacker roll again ([rollAgainFor]), the roll taken as having spent nothing, since one
 * that did is never offered.
 */
private fun Actor.reactionsAt(trigger: Trigger.Hit, attacker: Actor, state: DndState, rulebook: Rulebook): List<Reaction> = listOfNotNull(
    wardFor(trigger.total, trigger.armorClass, trigger.hit.critical, rulebook),
    rollAgainFor(attacker, trigger.hit.critical, spentAnything = false, state, rulebook),
)

/**
 * [frame]'s trigger let pass: a hit is dealt, then its thrown weapon lands; damage taken is taken, a spell lands; damage
 * rolled lands as it was rolled.
 */
internal fun letPass(frame: DndFrame.LetPass, state: DndState, rulebook: Rulebook, dice: Dice): Stepped = when (val trigger = frame.trigger) {
    is Trigger.Hit -> SystemResult(next = listOf(Next.Run(trigger.hit)) + trigger.hit.thrown)
    is Trigger.Damaged, is Trigger.Targeted -> SystemResult()
    is Trigger.DamageRolled -> state.rolledLanded(trigger, trigger.parts, rulebook, dice)
}

/** The weapon [this] hit's attack throws landing by its target, dealt with the hit or the miss a Reaction turns it to. */
private val DndFrame.ApplyHit.thrown: List<Next.Run<DndFrame>> get() = throwOf(attacker, action, target)

/**
 * The player's Heroic Inspiration spent, and the attack [frame] missed with rolled again, an Opportunity Attack still one:
 * one d20 only, the lower, beside the higher one [DndFrame.Reroll.kept], what its effects' dice added kept as well.
 */
internal fun rerolled(frame: DndFrame.Reroll, state: DndState, rulebook: Rulebook, dice: Dice): Stepped {
    val again = DndFrame.AttackRoll(
        frame.attacker, frame.action, frame.target, frame.withoutModifier, frame.slot, frame.leapt, frame.type,
        frame.opportunity, frame.provokedFrom, frame.luck, again = true,
    )
    val rolled = attackRolled(state, again, rulebook, dice, D20Test.Again(frame.kept, frame.added))
    // shortcut: a reroll not made (lost, or its target gone) spends no Heroic Inspiration and is told lost, the miss's
    // follow-ups dropped (weaker than printed), which no fight reaches: nothing moves between the miss and its reroll.
    // Upgrade if anything comes to act between them.
    if (rolled.events.none { (it as? Occurrence.Own)?.event is DndEvent.RollReported }) return SystemResult(events = rolled.events)
    return SystemResult(events = listOf(Occurrence.Own(DndEvent.InspirationSpent(frame.attacker))) + rolled.events, next = rolled.next)
}

// shortcut: a kept miss of a levelled spell deals its half as cast with its own level, of the type it deals the target
// the most of (weaker than printed for a higher slot, as Acid Arrow's): the frame carries no slot or type. Upgrade with
// both on DndFrame.KeepTheMiss (a save change).

/**
 * Keeping the miss spends what the attack roll would have: the attacker's next-attack effects and the target's
 * openings, though not the attacker's hiding. Then the miss still sets off what a miss does, and a thrown weapon lands.
 */
internal fun missKept(frame: DndFrame.KeepTheMiss, state: DndState, rulebook: Rulebook): Stepped {
    val attacker = state.actors[frame.attacker] ?: return SystemResult()
    val spent = attacker.nextAttackSpent() + state.actors[frame.target]?.openingsSpent(frame.attacker).orEmpty()
    return SystemResult(
        events = spent.map { Occurrence.Own(it) },
        next = missFollowUps(attacker, frame.action, frame.target, null, null, rulebook) + throwOf(frame.attacker, frame.action, frame.target),
    )
}

/**
 * The hit's damage rolled, then offered to the target to lessen where it may ([dodgeOffer]), then landed ([hitLanded]).
 */
internal fun hitApplied(frame: DndFrame.ApplyHit, state: DndState, rulebook: Rulebook, dice: Dice): Stepped {
    // The attacker settles on the features it uses on the hit before any of its damage is rolled.
    state.riderOffer(frame, rulebook)?.let { return it }
    val rolled = state.hitRolled(frame, rulebook, dice)
    state.dodgeOffer(frame, rolled, rulebook)?.let { return it }
    return state.hitLanded(frame, rolled, rulebook, dice)
}

/**
 * [frame]'s hit dealt with the damage [rolled] for it, then the target striking back at the attacker where it may
 * ([strikeBackOffer]), then keeping Concentration through it, which comes before the hit's mastery, then the attack
 * leaping on where it does, keeping the damage type it dealt, then the attacker's Rampage where the hit sets it off
 * ([rampaged]), then a look at the fight.
 */
internal fun DndState.hitLanded(frame: DndFrame.ApplyHit, rolled: RolledHit, rulebook: Rulebook, dice: Dice): Stepped {
    val state = this
    val struck = state.hitDealt(frame, rolled, rulebook, dice)
    val dealt = struck.events
    val damage = dealt.takenBy(frame.target)
    val mastered = state.actors.getValue(frame.attacker).masteryOf(frame.action, rulebook) != null
    val mastery = if (mastered) {
        listOf(Next.Run(DndFrame.MasteryHit(frame.attacker, frame.action, frame.target, damage)))
    } else {
        emptyList()
    }
    // Striking back at the attacker comes right after the damage, before Concentration and the mastery.
    val struckBack = listOfNotNull(state.strikeBackOffer(frame.target, frame.attacker, damage, rulebook)).map { Next.Run(it) }
    // Keeping Concentration through the hit comes before the hit's mastery.
    val kept = listOfNotNull(state.concentrationTested(frame.target, damage)).map { Next.Run(it) }
    // The orb leaps on with the type it dealt here.
    val type = frame.type ?: state.actors.getValue(frame.attacker).typeAgainst(frame.action, state.actors.getValue(frame.target), rulebook)
    val leap = if (struck.leaps) listOf(Next.Run(DndFrame.Leap(frame.attacker, frame.action, frame.target, frame.slot, frame.leapt, type))) else emptyList()
    val rampage = state.rampaged(frame.attacker, frame.target, dealt, rulebook)
    // A spell attack's burst goes off once the hit is dealt and the target has struck back and kept Concentration through it.
    val burst = listOfNotNull(state.afterOwn(dealt).burstOf(frame.attacker, frame.action, frame.target, rulebook, dice)).map { Next.Run(it) }
    return SystemResult(
        events = dealt + rampage.events,
        next = struckBack + kept + burst + mastery + leap + rampage.next + Next.Run(DndFrame.CheckCombatEnd),
    )
}

/**
 * [frame]'s attack leaping on from the creature it hit, with an attack roll at the next it goes to, of the type it dealt;
 * nothing once it has leapt as often as the level of its slot, or with no creature to go to ([leapTargets]). The player
 * picks among two or more ([ChooseLeap]); anyone else's goes to the first.
 */
internal fun leapt(frame: DndFrame.Leap, state: DndState, rulebook: Rulebook): Stepped {
    val struck = frame.leapt + frame.from
    val attacker = state.actors[frame.attacker] ?: return SystemResult()
    val most = frame.slot?.value ?: attacker.spellOf(frame.action)?.level?.value ?: 0
    if (struck.size - 1 >= most) return SystemResult()
    val leap = attacker.spellAttackOf(frame.action)?.leap ?: return SystemResult()
    val within = state.leapTargets(attacker, frame.from, leap.feet, struck, rulebook)
    if (within.isEmpty()) return SystemResult()
    val choice = ChooseLeap(frame.attacker, frame.action, frame.slot, struck, frame.type, within)
    if (attacker.id != ActorId.PLAYER || within.size == 1) return SystemResult(next = listOf(Next.Run(choice.leapingTo(within.first()))))
    val asked = Decision("dnd5.5e:leap:${attacker.id.value}", attacker.id, "Where does the orb leap?", choice.options, choice)
    return SystemResult(next = listOf(Next.Ask(asked)))
}

/**
 * The creatures an attack by [attacker] may leap to from [from]: its foes still standing within [feet] of [from], none
 * it [struck], the nearest to [from] first, then the one with the fewest Hit Points, then the first in the Initiative
 * order.
 */
private fun DndState.leapTargets(attacker: Actor, from: ActorId, feet: Int, struck: List<ActorId>, rulebook: Rulebook): List<ActorId> {
    val origin = squareOf(actors.getValue(from)) ?: return emptyList()
    val within = foesOf(attacker, rulebook).filter { it.id !in struck }
        .mapNotNull { foe -> squareOf(foe)?.feetTo(origin)?.takeIf { it <= feet }?.let { foe to it } }
    return within.sortedWith(compareBy<Pair<Actor, Int>> { it.second }.thenBy { it.first.hp }).map { it.first.id }
}

/** A mastered weapon's mastery on the hit [frame] tells of. */
internal fun masteryHitPlayed(frame: DndFrame.MasteryHit, state: DndState, rulebook: Rulebook, dice: Dice): Stepped {
    val played = state.masteryHit(frame.attacker, frame.action, frame.target, frame.dealt, rulebook, dice)
    return SystemResult(events = played.events.map { Occurrence.Own(it) }, next = played.next.map { Next.Run(it) })
}

/** The damage a miss deals, then a look at the fight. */
internal fun missApplied(frame: DndFrame.ApplyMiss, state: DndState, rulebook: Rulebook, dice: Dice): Stepped = SystemResult(
    events = state.missDealt(frame.attacker, frame.action, frame.target, frame.slot, frame.type, rulebook, dice),
    next = listOf(Next.Run(DndFrame.CheckCombatEnd)),
)

/** A mastered weapon's mastery on the miss [frame] tells of, what the miss teaches, and a look at the fight when it grazed. */
internal fun masteryMissPlayed(frame: DndFrame.MasteryMiss, state: DndState, rulebook: Rulebook, dice: Dice): Stepped {
    val grazed = state.masteryMiss(frame.attacker, frame.action, frame.target, rulebook, dice)
    val studied = state.afterOwn(grazed).studied(frame.attacker, frame.target).map { Occurrence.Own(it) }
    val look = if (grazed.isEmpty()) emptyList() else listOf(Next.Run(DndFrame.CheckCombatEnd))
    return SystemResult(events = grazed + studied, next = look)
}

/** [frame]'s thrown weapon landing, nothing when its thrower is gone. */
internal fun weaponThrown(frame: DndFrame.ThrowWeapon, state: DndState): Stepped {
    val thrower = state.actors[frame.thrower]
    return if (thrower == null) {
        SystemResult()
    } else {
        SystemResult(events = state.thrown(thrower, frame.weapon, frame.target).map { Occurrence.Own(it) })
    }
}

/**
 * The attack [parry] strikes back with, made by [parrier] at [attacker], as a Riposte's: where the Parry prints one, the
 * attack at its place plays where [attacker] is within [parrier]'s reach; none otherwise.
 */
private fun DndState.riposteOf(parry: Parried?, parrier: ActorId, attacker: ActorId, rulebook: Rulebook): List<Next.Run<DndFrame>> {
    val strike = parry?.strikesBack ?: return emptyList()
    // The Parry turned the hit into a miss, so the parrier took none of it and stands as it did when attacked.
    val striker = actors[parrier] ?: return emptyList()
    val struck = actors[attacker] ?: return emptyList()
    val action = striker.knownActions(rulebook).firstOrNull { it.id == strike } ?: return emptyList()
    if (feetBetween(striker, struck) > reachOf(striker, action, rulebook)) return emptyList()
    return listOf(Next.Run(DndFrame.AttackRoll(parrier, strike, attacker)))
}
