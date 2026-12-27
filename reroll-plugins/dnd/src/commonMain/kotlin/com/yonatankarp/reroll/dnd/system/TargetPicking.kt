package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option

// How the rules pick a spell's targets for a creature they play, one at a time, as a sensible caster would.

/**
 * Whom [caster] adds next to those its [spell] strikes, cast with the [chosen] slot or else the lowest that will do,
 * having [picked] those so far, as [nextTarget] picks; no one for a spell attack, whose beams it spreads to no one.
 */
internal fun DndState.nextPick(
    caster: Actor,
    spell: Spell.Id,
    chosen: Spell.Level?,
    picked: List<ActorId>,
    rulebook: Rulebook,
): ActorId? {
    // A spell attack's beams go all at one foe through the turn's choice; spread one by one they are the player's.
    if (caster.spellAttackOf(KnownAction.Id.Cast(spell)) != null) return null
    val known = caster.picked(spell)
    val slot = caster.slotFor(KnownAction.Id.Cast(spell), chosen)
    return nextTarget(caster, known, known.targetsAbove(slot?.let(known::levelsAbove) ?: 0), picked, rulebook)
}

/**
 * Whom [caster] adds next to the [targets] its [spell], cast without an attack roll, strikes, having [picked] those so
 * far; null once it has as many as the spell strikes, or no one is left to add. Of those in reach (any again for darts,
 * otherwise each once and none the spell already holds, whoever cast it), the one still standing nearest to dropping
 * once the darts aimed at it strike (at a dart's average damage); once all would drop, the one dropped with the least
 * to spare. The first in the Initiative order of equals. A saving throw's foes are picked as a gift's creatures are,
 * and foes kept together from those [keptPool] leaves.
 */
internal fun DndState.nextTarget(
    caster: Actor,
    spell: Spell,
    targets: Spell.Targets,
    picked: List<ActorId>,
    rulebook: Rulebook,
): ActorId? {
    if (picked.size >= targets.count) return null
    val darts = when (targets) {
        is Spell.Targets.Darts -> true
        is Spell.Targets.Creatures -> false
    }
    // Only darts strike a creature twice, so only theirs count against what it has left.
    val perHit = when (val resolves = spell.resolves) {
        is Spell.Resolution.Automatic.Darts -> resolves.damage.amount.doubledAverage(caster.numbers(rulebook)) / 2.0
        is Spell.Resolution.Automatic.Gives, is Spell.Resolution.Save -> 0.0
        is Spell.Resolution.Attack -> error("${spell.id} strikes with a spell attack")
    }
    val source = ActiveEffect.Source.ofSpell(spell.id)
    val left = { target: Actor -> target.hp - perHit * picked.count { it == target.id } }
    val eligible = { it: Actor -> darts || (it.id !in picked && it.effects.none { effect -> effect.source == source }) }
    val free = when (val together = (spell.resolves as? Spell.Resolution.Save)?.together) {
        null -> inReachOf(caster, spell, spell.side, rulebook).filter(eligible)
        else -> keptPool(caster, spell, together, picked, targets.count, eligible, rulebook)
    }
    val standing = compareByDescending<Actor> { left(it) > 0 }
    return free.sortedWith(standing.thenBy { if (left(it) > 0) left(it) else -left(it) }).firstOrNull()?.id
}

/** Every creature [caster] picks for its [spell] cast with the [chosen] slot or else the lowest that will do, one by one ([nextPick]). */
internal fun DndState.picksOf(caster: Actor, spell: Spell.Id, chosen: Spell.Level?, rulebook: Rulebook): List<ActorId> =
    buildList { while (true) add(nextPick(caster, spell, chosen, this, rulebook) ?: break) }

/** Every creature [reader] sends its Spell Scroll [scroll]'s darts at, one by one ([nextTarget]). */
internal fun DndState.scrollPicksOf(reader: Actor, scroll: ContentId, rulebook: Rulebook): List<ActorId> {
    val spell = rulebook.spellOfScroll(scroll)
    return buildList { while (true) add(nextTarget(reader, spell, spell.targetsAbove(0), this, rulebook) ?: break) }
}

/**
 * The rules' answer to [asked] for the creature choosing: add whom [nextPick] picks for a spell, or [nextTarget] for a
 * Spell Scroll's darts, or [nextFeaturePick] for a feature, else cast, else turn back.
 */
internal fun DndState.pickPolicy(asked: PickTargets, rulebook: Rulebook): Option.Id {
    val caster = actors.getValue(asked.actor)
    val next = when (val picking = asked.picking) {
        is Picking.OfSpell -> nextPick(caster, picking.spell, picking.slot, asked.picked, rulebook)
        is Picking.OfScroll -> rulebook.spellOfScroll(picking.scroll).let { spell ->
            nextTarget(caster, spell, spell.targetsAbove(0), asked.picked, rulebook)
        }
        is Picking.OfFeature -> nextFeaturePick(caster, picking.feature, picking.activation, asked.picked, rulebook)
    }
    if (next != null) return PickTargets.adding(next)
    return PickTargets.CAST.takeIf { cast -> asked.options.any { it.id == cast } } ?: PickTargets.BACK.id
}

/** The rules' answer to [asked] for the creature aiming: the square the caster scores best ([aimsFor]), while that scores; else turn back. */
internal fun DndState.aimPolicy(asked: AimArea, rulebook: Rulebook): Option.Id {
    val caster = actors.getValue(asked.actor)
    val area = caster.areaSpell(asked.spell)
    val best = aimsFor(caster, area.spell, area.area, rulebook).firstOrNull()?.takeIf { it.score > 0 }
    return best?.square?.option ?: AimArea.BACK.id
}
