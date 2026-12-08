package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.sight.blindedTo
import com.yonatankarp.reroll.dnd.sight.coverAgainst
import com.yonatankarp.reroll.dnd.sight.sees
import com.yonatankarp.reroll.dnd.sight.squareOf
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
 * Whether [this] creature may Hide: not when it is hidden already, and only when each foe still standing is Blinded
 * to it, sees it only from behind at least Three-Quarters Cover, or doesn't see its square at all.
 */
internal fun Actor.mayHide(state: DndState, rulebook: Rulebook): Boolean {
    if (hiddenAt != null) return false
    val combat = state.combat ?: return false
    return combat.order.map(state.actors::getValue).filter { it.side != side && !it.isDown }.all { foe ->
        state.blindedTo(foe, this, rulebook) || state.coverAgainst(foe, this) in HIDING_COVER ||
            !state.sees(foe, state.squareOf(this), rulebook)
    }
}

/**
 * [hider]'s Stealth check against DC 15, and on a success the Invisible condition and the mark of having hidden with
 * the check's total, both lasting until something ends them.
 */
internal fun DndState.hidden(hider: Actor, rulebook: Rulebook, dice: Dice): List<Occurrence<DndEvent>> {
    val rolled = checkedInAFight(hider, DndCheck.OfSkill(Skill.Stealth, HIDE_DC), rulebook, dice)
    if (!rolled.success) return rolled.events
    val mark = ActiveEffect.What.Hidden(Dc.of(rolled.total))
    val hidden = listOf(ActiveEffect.What.Has(Condition.Invisible), mark).map {
        val effect = ActiveEffect(HIDE_SOURCE, hider.id, it, ActiveEffect.Lasts.UntilEnded)
        Occurrence.Own(DndEvent.EffectAdded(hider.id, effect))
    }
    return rolled.events + hidden
}

/** What giving [this] creature away ends: its Hide's effects, if it hid. */
internal fun Actor.givenAway(): List<DndEvent> =
    if (hiddenAt != null) listOf(DndEvent.EffectEnded(id, HIDE_SOURCE, null)) else emptyList()

private val HIDE_DC = Dc.of(15)

private val HIDING_COVER = setOf(Cover.ThreeQuarters, Cover.Total)
