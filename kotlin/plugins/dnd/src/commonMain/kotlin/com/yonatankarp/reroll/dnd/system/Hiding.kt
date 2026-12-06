package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Cover
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

// Hiding in a fight: who may try, the Stealth check, and giving oneself away.

/** What the Hide's effects come from, whether it was taken with the action or the Bonus Action. */
internal val HIDE_SOURCE: ActiveEffect.Source = ActiveEffect.Source.of("tactic:hide")

/**
 * Whether [this] creature may Hide: not when it is hidden already, and only when each foe still standing either is
 * Blinded or sees it from behind at least Three-Quarters Cover.
 */
internal fun Actor.mayHide(state: DndState): Boolean {
    if (took(Tactic.Hide) > 0) return false
    val combat = state.combat ?: return false
    return combat.order.map(state.actors::getValue).filter { it.side != side && !it.isDown }.all { foe ->
        foe.has(Condition.Blinded) || state.coverAgainst(foe, this) in HIDING_COVER
    }
}

/**
 * [hider]'s Stealth check against DC 15, and on a success the Invisible condition and the mark of having hidden, both
 * lasting until something ends them.
 */
internal fun DndState.hidden(hider: Actor, rulebook: Rulebook, dice: Dice): List<Occurrence<DndEvent>> {
    val rolled = checkedInAFight(hider, DndCheck.OfSkill(Skill.Stealth, HIDE_DC), rulebook, dice)
    if (!rolled.success) return rolled.events
    val hidden = listOf(ActiveEffect.What.Has(Condition.Invisible), ActiveEffect.What.Took(Tactic.Hide)).map {
        val effect = ActiveEffect(HIDE_SOURCE, hider.id, it, ActiveEffect.Lasts.UntilEnded)
        Occurrence.Own(DndEvent.EffectAdded(hider.id, effect))
    }
    return rolled.events + hidden
}

/** What giving [this] creature away ends: its Hide's effects, if it hid. */
internal fun Actor.givenAway(): List<DndEvent> =
    if (took(Tactic.Hide) > 0) listOf(DndEvent.EffectEnded(id, HIDE_SOURCE, null)) else emptyList()

private val HIDE_DC = Dc.of(15)

private val HIDING_COVER = setOf(Cover.ThreeQuarters, Cover.Total)
