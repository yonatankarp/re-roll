package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.sight.seesCreature
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// Reactions that lessen a hit's damage once it is rolled and before it is dealt, as Uncanny Dodge: offered with the
// damage rolled, the player asked, anyone else deciding at once.

/**
 * The offer [frame]'s target gets of lessening the damage [rolled] for the hit, before any of it is dealt: what rolling
 * it did, then the offer, where the target may take a Reaction to it now ([dodgesFor]) and the hit deals some damage.
 * None for an attack that leaps, whose dice are read as they land, so the hit is dealt at once.
 */
internal fun DndState.dodgeOffer(frame: DndFrame.ApplyHit, rolled: RolledHit, rulebook: Rulebook): Stepped? {
    if (rolled.leaps || rolled.parts.sumOf { it.values.sum() } <= 0) return null
    val target = actors[frame.target] ?: return null
    if (dodgesFor(target, frame.attacker, rulebook).isEmpty()) return null
    val parts = rolled.parts.flatMap { hits -> hits.map { (type, amount) -> Trigger.DamageRolled.Part(type, amount) } }
    val offer = DndFrame.OfferReaction(Trigger.DamageRolled(frame.target, frame.attacker, parts, frame))
    return SystemResult(events = rolled.events, next = listOf(Next.Run(offer)))
}

/**
 * The Reactions [bearer] may take to lessen the damage of a hit by [attacker]: each feature that halves a hit
 * ([Passive.HalvesAHit]), while it sees the attacker. None while it is down or Incapacitated, or has no Reaction.
 */
internal fun DndState.dodgesFor(bearer: Actor, attacker: ActorId, rulebook: Rulebook): List<Reaction.Feature> {
    val hitting = actors[attacker] ?: return emptyList()
    if (bearer.isDown || bearer.isIncapacitated || !bearer.budget.reaction || !seesCreature(bearer, hitting, rulebook)) return emptyList()
    return bearer.build?.features.orEmpty().filter { Passive.HalvesAHit in it.passives }.map { Reaction.Feature(it.id) }
}

/**
 * [trigger]'s offer made, if its bearer may still lessen the damage ([dodgesFor]): the player is asked, anyone else
 * takes the first at once; with none, the damage lands as rolled.
 */
internal fun DndState.dodgeOffered(trigger: Trigger.DamageRolled, rulebook: Rulebook, dice: Dice): Stepped {
    val bearer = actors[trigger.bearer] ?: return SystemResult()
    val dodges = dodgesFor(bearer, trigger.source, rulebook)
    if (dodges.isEmpty()) return rolledLanded(trigger, trigger.parts, rulebook, dice)
    if (bearer.id != ActorId.PLAYER) return SystemResult(next = listOf(Next.Run(DndFrame.React(bearer.id, dodges.first(), trigger))))
    val offer = ReactionOffer(bearer.id, trigger, dodges)
    val asked = Decision("dnd5.5e:reaction:${bearer.id.value}:damage", bearer.id, "An attack hits you. Use your Reaction?", offer.options, offer)
    return SystemResult(next = listOf(Next.Ask(asked)))
}

/**
 * [reactor] taking [reaction] against [trigger]'s damage: where it still may ([dodgesFor]), its Reaction spent and the
 * attack's own damage halved ([halved]) before the hit lands; otherwise the damage lands as rolled.
 */
internal fun DndState.dodged(reactor: ActorId, reaction: Reaction, trigger: Trigger.DamageRolled, rulebook: Rulebook, dice: Dice): Stepped {
    val bearer = actors[reactor]?.takeIf { it.id == trigger.bearer }
    if (bearer == null || reaction !in dodgesFor(bearer, trigger.source, rulebook)) return rolledLanded(trigger, trigger.parts, rulebook, dice)
    val spent = listOf(Occurrence.Own(DndEvent.BudgetSpent(reactor, Actor.Budget.Part.Reaction)))
    val landed = afterOwn(spent).rolledLanded(trigger, halved(trigger.parts, ownParts(trigger)), rulebook, dice)
    return SystemResult(events = spent + landed.events, next = landed.next)
}

/**
 * [trigger]'s hit landed with [parts] of damage: the attack's own ([ownParts]) dealt as one, then each favor's, mark's
 * and riding feature's after it, as they were rolled.
 */
internal fun DndState.rolledLanded(trigger: Trigger.DamageRolled, parts: List<Trigger.DamageRolled.Part>, rulebook: Rulebook, dice: Dice): Stepped {
    val own = ownParts(trigger)
    val grouped = listOf(parts.take(own).associateTo(linkedMapOf()) { it.type to it.amount }) +
        parts.drop(own).map { mapOf(it.type to it.amount) }
    val riders = actors[trigger.hit.attacker]?.let { riderParts(it, trigger.hit.riding) } ?: 0
    return hitLanded(trigger.hit, RolledHit(emptyList(), grouped, riders, leaps = false), rulebook, dice)
}

/** How many of [trigger]'s parts are the attack's own damage: those before each favor's, mark's and riding feature's. */
private fun DndState.ownParts(trigger: Trigger.DamageRolled): Int {
    val hit = trigger.hit
    val attacker = actors[hit.attacker] ?: return trigger.parts.size
    val others = attacker.favorsOn(hit.action).size + (actors[hit.target]?.marksBy(hit.attacker)?.size ?: 0) + riderParts(attacker, hit.riding)
    return maxOf(0, trigger.parts.size - others)
}

/** How many parts of damage [riding] adds to a hit by [attacker]. */
private fun riderParts(attacker: Actor, riding: List<Feature.Id>): Int =
    riding.sumOf { feature -> attacker.riderOf(feature)?.does.orEmpty().count { it is Passive.HitRider.Does.Damage } }

/**
 * [parts] with the first [own] of them, the attack's own damage, halved, rounded down over their sum: each part halved,
 * then a point given back to each odd part in turn until they add up to half the sum.
 */
internal fun halved(parts: List<Trigger.DamageRolled.Part>, own: Int): List<Trigger.DamageRolled.Part> {
    val attack = parts.take(own)
    var owed = attack.sumOf { it.amount } / 2 - attack.sumOf { it.amount / 2 }
    val lessened = attack.map { part ->
        val back = if (owed > 0 && part.amount % 2 == 1) 1 else 0
        owed -= back
        part.copy(amount = part.amount / 2 + back)
    }
    return lessened + parts.drop(own)
}
