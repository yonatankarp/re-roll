package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.fog.fogged
import com.yonatankarp.reroll.dnd.fog.partySight
import com.yonatankarp.reroll.dnd.grid.ground.Light
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.sight.lightAt
import com.yonatankarp.reroll.dnd.sight.squareOf
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

// Searching in a fight for the foes that hid.

/**
 * Whether [this] creature has a foe in the fight that hid, standing or not, to search for: in fog, a party member only
 * for one that hid where the party sees its square, not one it never knew of.
 */
internal fun Actor.maySearch(state: DndState, rulebook: Rulebook): Boolean {
    val hidden = hiddenFoes(state)
    if (side != Actor.Side.Party || !state.fogged || hidden.isEmpty()) return hidden.isNotEmpty()
    val seen = state.partySight(rulebook).squares
    return hidden.any { (foe, _) -> state.squareOf(foe) in seen }
}

/**
 * [searcher] searches with its action: one Wisdom (Perception) check against the lowest Stealth total among the foes
 * that hid, which finds each of them, in the order of the fight, whose total it reaches, ending its Hide's effects.
 * The check has Disadvantage when any of them stands where the searcher sees only Dim Light, a Lightly Obscured square,
 * or doesn't see at all: one roll looks for them all, so the worst square decides.
 */
internal fun DndState.searched(searcher: ActorId, rulebook: Rulebook, dice: Dice): List<Occurrence<DndEvent>> {
    val actor = actors.getValue(searcher)
    val hidden = actor.hiddenFoes(this)
    val dc = hidden.minOf { it.second.value }
    val senses = rulebook.sensesOf(actor)
    // shortcut: a foe on a square the searcher doesn't see is searched for as in Dim Light, with Disadvantage, though a
    // check that needs sight fails there; upgrade when checks tell sight from hearing.
    // shortcut: one roll hampers Bright-square foes too, upgrade when per-foe search rolls land.
    val obscured = hidden.any { (foe, _) -> senses.seenAs(feetBetween(actor, foe), lightAt(squareOf(foe))) != Light.Bright }
    val rolled = checkedInAFight(actor, DndCheck.OfSkill(Skill.Perception, Dc.of(dc)), rulebook, dice, obscured = obscured)
    val found = hidden.filter { (_, stealth) -> rolled.total >= stealth.value }.map { (foe, _) ->
        Occurrence.Own(DndEvent.EffectEnded(foe.id, HIDE_SOURCE, null))
    }
    return rolled.events + found
}

/** The foes of [this] creature in the fight that hid, in the fight's order, each with the Stealth total it hid with. */
private fun Actor.hiddenFoes(state: DndState): List<Pair<Actor, Dc>> =
    state.combat?.order.orEmpty().map(state.actors::getValue).filter { it.side != side }.mapNotNull { foe ->
        foe.hiddenAt?.let { foe to it }
    }
