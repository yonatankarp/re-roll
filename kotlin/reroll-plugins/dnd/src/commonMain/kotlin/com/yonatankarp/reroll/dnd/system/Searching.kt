package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.fog.fogged
import com.yonatankarp.reroll.dnd.fog.partySight
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.grid.ground.Light
import com.yonatankarp.reroll.dnd.sight.blindedTo
import com.yonatankarp.reroll.dnd.sight.coverAgainst
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.sight.seenAs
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
 * that hid and that it may find, which finds each of them, in the order of the fight, whose total it reaches, ending
 * its Hide's effects. A party searcher finds none on a square it doesn't see, or while Blinded to it: the check relies
 * on sight, so a Search that sees none of them is told as blind. It rolls with Disadvantage when one it may find stands
 * where it sees only Dim Light, a Lightly Obscured square. A monster searcher may find every hero that hid, and rolls with Disadvantage only when each of them stands
 * where it sees only Dim Light, or doesn't see at all. No sense, Blindsight and Truesight included, sees a foe behind
 * Total Cover from the searcher: a party searcher neither finds it nor takes its DC, and a monster searcher counts it as
 * a hero it doesn't see.
 */
internal fun DndState.searched(searcher: ActorId, rulebook: Rulebook, dice: Dice): List<Occurrence<DndEvent>> {
    val actor = actors.getValue(searcher)
    val senses = rulebook.sensesOf(actor)
    // No sense, Blindsight and Truesight included, sees a foe behind Total Cover, so it is unseen, as on a square in Darkness.
    // shortcut: a monster finds a hero behind Total Cover by hearing, as an unseen hero, until the owner rules on Search
    // through walls.
    val sights = actor.hiddenFoes(this).map { (foe, stealth) ->
        val unseen = coverAgainst(actor, foe) == Cover.Total || blindedTo(actor, foe, rulebook)
        Triple(foe, stealth, if (unseen) null else seenAs(senses, feetBetween(actor, foe), squareOf(foe), squareOf(actor)))
    }
    val party = actor.side == Actor.Side.Party
    val sought = if (party) sights.filter { it.third != null } else sights
    // A Search with no foe in sight fails automatically, is told, and uses up a Help as a rolled one would.
    if (sought.isEmpty()) {
        val told: List<Occurrence<DndEvent>> =
            if (sights.isEmpty()) emptyList() else listOf(Occurrence.Own(DndEvent.SearchedBlind(searcher)))
        return told + actor.helpSpent()
    }
    // shortcut: for the party one roll hampers Bright-square foes too when any is in Dim Light, and for the monsters
    // a hero in Bright Light lifts the hampering for all; upgrade when per-foe search rolls land.
    // shortcut: a monster searches for a hero it doesn't see as in Dim Light, with Disadvantage, though a check that
    // needs sight fails there; upgrade when checks tell sight from hearing.
    val obscured = if (party) sought.any { it.third != Light.Bright } else sought.all { it.third != Light.Bright }
    val dc = sought.minOf { it.second.value }
    val rolled = checkedInAFight(actor, DndCheck.OfSkill(Skill.Perception, Dc.of(dc)), rulebook, dice, obscured = obscured)
    val found = sought.filter { rolled.total >= it.second.value }.map { (foe, _) ->
        Occurrence.Own(DndEvent.EffectEnded(foe.id, HIDE_SOURCE, null))
    }
    return rolled.events + found
}

/** The foes of [this] creature in the fight that hid, in the fight's order, each with the Stealth total it hid with. */
private fun Actor.hiddenFoes(state: DndState): List<Pair<Actor, Dc>> =
    state.combat?.order.orEmpty().map(state.actors::getValue).filter { it.side != side }.mapNotNull { foe ->
        foe.hiddenAt?.let { foe to it }
    }
