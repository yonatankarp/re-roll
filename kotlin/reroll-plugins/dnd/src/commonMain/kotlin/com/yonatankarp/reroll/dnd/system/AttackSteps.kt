package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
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
// it, and a thrown weapon landing.

/**
 * The attack roll, reported. A hit is dealt next, at whoever the attack went to, unless the target wards itself
 * from it with its Reaction, when it misses after all: the player is asked whether to ([ReactionOffer]), anyone else
 * wards itself unasked. The player missing with Heroic Inspiration is asked whether to spend it on a reroll. A roll
 * made [again], the reroll itself, is asked nothing.
 */
internal fun attackRolled(
    state: DndState,
    frame: DndFrame.AttackRoll,
    rulebook: Rulebook,
    dice: Dice,
    again: D20Test.Again? = null,
): Stepped {
    val rolled = state.attackRoll(
        frame.attacker, frame.action, frame.target, rulebook, dice, frame.leapt.isNotEmpty(), frame.opportunity, frame.provokedFrom,
        again,
    )
        ?: return SystemResult()
    val report = rolled.report
    // An attack roll against a foe extends what the attacker keeps up turn by turn.
    val reported = (listOf(report) + state.extendedBy(frame.attacker, rolled.target)).map { Occurrence.Own(it) }
    val against = when (val against = report.against) {
        is DndEvent.RollReported.Against.Attack -> against
        is DndEvent.RollReported.Against.Check, is DndEvent.RollReported.Against.Save, is DndEvent.RollReported.Against.Object ->
            error("An attack roll is reported against its target")
    }
    val spent = reported + rolled.spent.map { Occurrence.Own(it) }
    val attacker = state.actors.getValue(frame.attacker)
    when (val outcome = against.outcome) {
        is AttackOutcome.Hit -> {
            val hit = DndFrame.ApplyHit(
                frame.attacker, frame.action, rolled.target, outcome.critical, rolled.edge, frame.withoutModifier,
                frame.slot, frame.leapt, frame.type,
            )
            val target = state.actors.getValue(rolled.target)
            val ward = target.wardFor(report.total, against.armorClass, outcome.critical, rulebook)
                ?: return SystemResult(events = spent, next = listOf(Next.Run(hit)))
            if (target.id != ActorId.PLAYER) {
                return SystemResult(
                    events = spent + target.wardCast(ward, rulebook).map { Occurrence.Own(it) },
                    next = missFollowUps(attacker, hit, rulebook),
                )
            }
            // Asked whether to ward itself, nothing of the Reaction is spent yet.
            val offer = ReactionOffer(target.id, Trigger.Hit(hit, report.total, against.armorClass), listOf(ward))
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
    if (attacker.id != ActorId.PLAYER || !attacker.heroicInspiration || again != null) {
        return SystemResult(events = spent, next = missFollowUps(attacker, frame.action, rolled.target, frame.slot, frame.type, rulebook))
    }
    // Asked whether to reroll, nothing the roll would spend is spent yet.
    // The reroll is at whoever the attack went to, which may not be the creature first aimed at.
    val missed = MissedAttack(
        frame.attacker, frame.action, rolled.target, frame.withoutModifier, frame.slot, frame.leapt, frame.type, frame.opportunity,
        frame.provokedFrom, rolled.held.kept, rolled.held.added,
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

/**
 * What [attacker]'s miss with its [action] at [target] still sets off: half its damage when a miss deals that, a
 * levelled spell's cast with a [slot] of that level, of the damage [type] picked for it, then a mastered weapon's
 * mastery, as Graze's.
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
    val mastery = if (attacker.masteryOf(action, rulebook) != null) {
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
 * [frame]'s Reaction taken: a ward cast at a hit turns it into a miss, which still sets off what a miss does. The
 * Reaction is spent only now. Taken only while it is still the ward the rules would offer at that hit; otherwise the
 * hit is dealt as if let pass, and nothing happens when its attacker or target is gone.
 * shortcut: a damaged save's impossible reaction offer plays as let pass rather than refused as damaged, upgrade if the
 * kernel gains a state-aware resume check (owner decision).
 */
internal fun reacted(frame: DndFrame.React, state: DndState, rulebook: Rulebook): Stepped = when (val trigger = frame.trigger) {
    is Trigger.Hit -> {
        val attacker = state.actors[trigger.hit.attacker]
        val reactor = state.actors[frame.reactor]
        when {
            attacker == null || trigger.hit.target !in state.actors -> SystemResult()
            reactor == null || reactor.wardFor(trigger.total, trigger.armorClass, trigger.hit.critical, rulebook) != frame.reaction ->
                letPass(DndFrame.LetPass(frame.reactor, trigger))
            else -> when (val reaction = frame.reaction) {
                is Reaction.Cast -> SystemResult(
                    events = reactor.wardCast(reaction, rulebook).map { Occurrence.Own(it) },
                    next = missFollowUps(attacker, trigger.hit, rulebook),
                )
            }
        }
    }
}

/** [frame]'s trigger let pass: a hit is dealt. */
internal fun letPass(frame: DndFrame.LetPass): Stepped = when (val trigger = frame.trigger) {
    is Trigger.Hit -> SystemResult(next = listOf(Next.Run(trigger.hit)))
}

/**
 * The player's Heroic Inspiration spent, and the attack [frame] missed with rolled again, an Opportunity Attack still one:
 * one d20 only, the lower, beside the higher one [DndFrame.Reroll.kept], what its effects' dice added kept as well.
 */
internal fun rerolled(frame: DndFrame.Reroll, state: DndState, rulebook: Rulebook, dice: Dice): Stepped {
    val again = DndFrame.AttackRoll(
        frame.attacker, frame.action, frame.target, frame.withoutModifier, frame.slot, frame.leapt, frame.type,
        frame.opportunity, frame.provokedFrom,
    )
    val rolled = attackRolled(state, again, rulebook, dice, D20Test.Again(frame.kept, frame.added))
    return SystemResult(events = listOf(Occurrence.Own(DndEvent.InspirationSpent(frame.attacker))) + rolled.events, next = rolled.next)
}

/**
 * Keeping the miss spends what the attack roll would have: the attacker's next-attack effects and the target's
 * openings, though not the attacker's hiding.
 */
internal fun missKept(frame: DndFrame.KeepTheMiss, state: DndState): Stepped {
    val spent = state.actors[frame.attacker]?.nextAttackSpent().orEmpty() +
        state.actors[frame.target]?.openingsSpent(frame.attacker).orEmpty()
    return SystemResult(events = spent.map { Occurrence.Own(it) })
}

/**
 * The hit dealt, then keeping Concentration through it, which comes before the hit's mastery, then the attack leaping
 * on where it does, keeping the damage type it dealt, then the attacker's Rampage where the hit sets it off ([rampaged]),
 * then a look at the fight.
 */
internal fun hitApplied(frame: DndFrame.ApplyHit, state: DndState, rulebook: Rulebook, dice: Dice): Stepped {
    val struck = state.hit(
        frame.attacker, frame.action, frame.target, frame.critical, frame.edge, frame.withoutModifier, frame.slot, frame.type,
        rulebook, dice,
    )
    val dealt = struck.events
    val damage = dealt.damageTo(frame.target)
    val mastered = state.actors.getValue(frame.attacker).masteryOf(frame.action, rulebook) != null
    val mastery = if (mastered) {
        listOf(Next.Run(DndFrame.MasteryHit(frame.attacker, frame.action, frame.target, damage)))
    } else {
        emptyList()
    }
    // Keeping Concentration through the hit comes before the hit's mastery.
    val kept = listOfNotNull(state.concentrationTested(frame.target, damage)).map { Next.Run(it) }
    // The orb leaps on with the type it dealt here.
    val type = frame.type ?: state.actors.getValue(frame.attacker).typeAgainst(frame.action, state.actors.getValue(frame.target), rulebook)
    val leap = if (struck.leaps) listOf(Next.Run(DndFrame.Leap(frame.attacker, frame.action, frame.target, frame.slot, frame.leapt, type))) else emptyList()
    val rampage = state.rampaged(frame.attacker, frame.target, dealt, rulebook)
    return SystemResult(events = dealt + rampage.events, next = kept + mastery + leap + rampage.next + Next.Run(DndFrame.CheckCombatEnd))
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

/** A mastered weapon's mastery on the miss [frame] tells of, and a look at the fight when it grazed. */
internal fun masteryMissPlayed(frame: DndFrame.MasteryMiss, state: DndState, rulebook: Rulebook, dice: Dice): Stepped {
    val grazed = state.masteryMiss(frame.attacker, frame.action, frame.target, rulebook, dice)
    return if (grazed.isEmpty()) SystemResult() else SystemResult(events = grazed, next = listOf(Next.Run(DndFrame.CheckCombatEnd)))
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
