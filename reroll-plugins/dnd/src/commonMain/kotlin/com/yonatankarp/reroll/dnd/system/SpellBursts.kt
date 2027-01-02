package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.sight.coverBetween
import com.yonatankarp.reroll.dnd.sight.squareOf
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// What a stat block's spell attack goes off in as its shard explodes, hit or miss, as Ice Knife's: "Hit or miss, the
// shard then explodes. The target and each creature within 5 feet of it must succeed on a Dexterity saving throw or
// take Cold damage." A stat block's save action that fills an area, as a breath weapon, goes off the same way.

/**
 * The burst [attacker]'s spell attack with its [action] at [target] goes off in, once its hit or miss is final: its
 * damage rolled once, part by part in the order printed, and the creatures it catches where everyone now stands
 * ([caughtRound]), to save one after another ([burstGoesOff]); null for an attack that prints no burst that plays, or one
 * that catches no one.
 */
internal fun DndState.burstOf(attacker: ActorId, action: KnownAction.Id, target: ActorId, rulebook: Rulebook, dice: Dice): DndFrame.Burst? {
    val attacking = actors[attacker] ?: return null
    val burst = attacking.burstOf(action, rulebook) ?: return null
    val aimed = actors[target] ?: return null
    val caught = caughtRound(aimed, burst).map { it.first.id }
    if (caught.isEmpty()) return null
    val numbers = attacking.numbers(rulebook)
    val rolled = burst.damage.groupBy { it.type }.mapValues { (_, parts) -> parts.sumOf { it.amount.roll(numbers, dice, times = 1) } }
    return DndFrame.Burst(attacker, action, target, rolled, caught, released = emptyList())
}

/** [this] creature's burst of the stat block action [action] names, where it prints one that plays; null otherwise. */
private fun Actor.burstOf(action: KnownAction.Id, rulebook: Rulebook): Monster.Action.Burst? = when (action) {
    is KnownAction.Id.Printed -> if (build == null) statBlock(rulebook).action(action.index)?.burst else null
    is KnownAction.Id.Wielded, is KnownAction.Id.Thrown, KnownAction.Id.UnarmedStrike, is KnownAction.Id.Cast -> null
}

/**
 * What the creatures a burst catches save against, of the ability [ability] at [dc], keeping what [onSuccess] leaves
 * of the damage on a success, with Magic Resistance where it is [againstSpell]: a spell attack's shard, a spell, whose
 * success leaves nothing of it, or a save action's area printed at [place], whose [save] leaves its conditions on a
 * failure and its immunity on a success; the area spreads from the one making it where it is [fromItself], and from
 * the corner south-east of the target's square where it bursts at that [corner], as a sphere does.
 */
private class Blast(
    val ability: Ability,
    val dc: Dc,
    val onSuccess: SavedDamage,
    val againstSpell: Boolean,
    val fromItself: Boolean,
    val corner: Boolean,
    val place: Int,
    val save: Monster.Save?,
)

/** What [this] creature's burst or area of the stat block action [action] names is saved against; null for neither. */
private fun Actor.blastOf(action: KnownAction.Id, rulebook: Rulebook): Blast? {
    val place = when (action) {
        is KnownAction.Id.Printed -> action.index
        is KnownAction.Id.Wielded, is KnownAction.Id.Thrown, KnownAction.Id.UnarmedStrike, is KnownAction.Id.Cast -> return null
    }
    burstOf(action, rulebook)?.let { return Blast(it.ability, it.dc, SavedDamage.None, againstSpell = true, fromItself = false, corner = false, place, save = null) }
    val printed = saveActionOf(action, rulebook) ?: return null
    val area = printed.area ?: return null
    val onSuccess = if (printed.save.halved) SavedDamage.Half else SavedDamage.None
    return Blast(printed.save.ability, printed.save.dc, onSuccess, printed.spell, area.fromItself, area is Monster.SaveAction.Area.Sphere, place, printed.save)
}

/**
 * Each living creature [burst] round [target] catches, in the Initiative order, with the cover it has against it: the
 * target, which has none, and each other creature within the burst's radius of the target's square, the attacker and
 * its allies as well as its foes, as printed, with the cover it has from that square; none behind Total Cover from it.
 * None where the target stands nowhere.
 */
internal fun DndState.caughtRound(target: Actor, burst: Monster.Action.Burst): List<Pair<Actor, Cover>> {
    val centre = squareOf(target) ?: return emptyList()
    return everyoneIn().mapNotNull { creature ->
        val at = checkNotNull(squareOf(creature)) { "${creature.id.value} stands nowhere" }
        val cover = coverFrom(target, creature) ?: return@mapNotNull null
        (creature to cover).takeIf { centre.feetTo(at) <= burst.radius && cover != Cover.Total }
    }
}

// The cover [creature] has from [target]'s square, from its corner south-east alone where the area bursts at that
// [corner], none for the target itself; null where either stands nowhere. An area from the one making it passes the
// maker as [target], so it is the maker's square cover is had from.
private fun DndState.coverFrom(target: Actor, creature: Actor, corner: Boolean = false): Cover? {
    val centre = squareOf(target) ?: return null
    val at = squareOf(creature) ?: return null
    val point = (centre.x + 1.0 to centre.y + 1.0).takeIf { corner }
    return if (creature.id == target.id) Cover.None else coverBetween(centre, at, setOf(target.id, creature.id), point)
}

/**
 * [frame]'s burst: each creature it caught saves in turn with the burst's ability against its printed DC, a Dexterity
 * save with the cover it has from the target's square, with Magic Resistance as against a spell; a failure takes all
 * the damage rolled and a success none, so Evasion leaves nothing more ([savedAgainst]). A stat block's save action
 * that fills an area goes off so too ([caughtAiming]), its save's own ability and DC, Magic Resistance only where it is
 * a spell, the cover had from the attacker's square for a cone or a line and from the corner it bursts at for a
 * sphere, a success keeping half the damage where it says so, a failure leaving its conditions and a success its
 * immunity ([leftBy]). Each saves in the state those
 * before it left; one dead by then makes none. One that may spend a Luck Point on its save is asked before it (the
 * first's [DndFrame.Burst.luck] already chosen); one that may strike back at the attacker is offered it right after
 * its own damage (a stat block strikes back with nothing, so the attacker caught never does), then makes its save to
 * keep Concentration through that damage, before the next saves, so a spell its broken Concentration ends no longer
 * holds those after it: the saves go on from the next in a [DndFrame.Burst]. What an older step [DndFrame.Burst.released]
 * runs last. Nothing where the attacker is gone or its action prints no burst that plays, or where the target stands
 * nowhere.
 */
// shortcut: the damage a burst deals sets off no Rampage (weaker), until a Rampage reads damage from any source.
internal fun DndState.burstGoesOff(frame: DndFrame.Burst, rulebook: Rulebook, dice: Dice): Stepped {
    val letPass = SystemResult<DndEvent, DndFrame, DndResume>(next = frame.released.map { Next.Run(it) })
    val attacker = actors[frame.attacker] ?: return letPass
    val blast = attacker.blastOf(frame.action, rulebook) ?: return letPass
    val target = actors[frame.target] ?: return letPass
    // A cone or a line spreads from the one making it, any other burst from the creature it is aimed at.
    val from = if (blast.fromItself) attacker else target
    val events = mutableListOf<Occurrence<DndEvent>>()
    val left = frame.released
    var now = this
    frame.caught.forEachIndexed { index, caught ->
        val saving = now.actors[caught]?.takeIf { !it.isDead } ?: return@forEachIndexed
        val cover = now.coverFrom(from, saving, blast.corner) ?: return@forEachIndexed
        val chosen = if (index == 0) frame.luck else null
        val lucked = DndFrame.Burst(frame.attacker, frame.action, frame.target, frame.rolled, frame.caught.drop(index), left, chosen)
        now.luckBeforeSaving(lucked, blast.ability, caught, rulebook)?.let { return SystemResult(events = events, next = listOf(it)) }
        val spent = saving.luckSpent(chosen, Passive.Lucky.Test.Save, rulebook)
        events += spent
        val (given, spared) = blast.save?.let { now.afterOwn(spent).leftBy(attacker, blast.place, it, caught, rulebook) } ?: (emptyMap<Int?, List<DndEvent>>() to emptyList())
        val struck = now.afterOwn(spent).savedAgainst(
            attacker, blast.ability, frame.rolled, blast.onSuccess, caught, rulebook, dice, dc = blast.dc,
            advantage = saving.spendsLuck(chosen, Passive.Lucky.Test.Save, rulebook), onAFailure = given[null].orEmpty(),
            onASuccess = spared, onAFailureBy = given.byMargin(), edges = blast.save?.edges.orEmpty(), drains = blast.save?.drainFrom(blast.place),
            cover = cover, againstSpell = blast.againstSpell,
        )
        events += struck.events
        val kept = struck.next.map { next ->
            when (next) {
                is Next.Run -> next
                is Next.Ask -> error("A burst's failed save asks nothing")
            }
        }
        now = now.afterOwn(spent + struck.events)
        val offer = now.strikeBackOffer(caught, frame.attacker, struck.events.takenBy(caught), rulebook)
        if (offer == null && kept.isEmpty()) return@forEachIndexed
        val rest = frame.caught.drop(index + 1)
        val after = if (rest.isEmpty()) {
            left.map { Next.Run(it) }
        } else {
            listOf(Next.Run(DndFrame.Burst(frame.attacker, frame.action, frame.target, frame.rolled, rest, left)))
        }
        return SystemResult(events = events, next = listOfNotNull(offer).map { Next.Run(it) } + kept + after)
    }
    return SystemResult(events = events, next = left.map { Next.Run(it) })
}
