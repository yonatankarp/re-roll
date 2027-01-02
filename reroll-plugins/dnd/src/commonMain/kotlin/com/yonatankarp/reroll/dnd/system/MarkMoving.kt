package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Automatic
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.Refusal
import com.yonatankarp.reroll.kernel.system.SystemResult

// Moving a mark, as Hunter's Mark and Hex let their caster: once no creature still standing bears it, the caster moves
// it with its Bonus Action to another creature in range, still under the same Concentration.

/**
 * The moves of [spell]'s mark [this] creature can choose: one to each foe in the spell's range, while it keeps the
 * spell up with Concentration, cast with a slot or without one, has its Bonus Action left, and no creature but itself
 * still standing bears an effect of that Concentration; none for a spell whose mark does not move, nor, for one that
 * moves on a later turn, on the turn its bearer dropped on.
 */
internal fun Actor.markMoves(spell: Spell, state: DndState, rulebook: Rulebook): List<TurnChoice.MoveMark> {
    val held = concentratingOn ?: return emptyList()
    val sources = setOf(ActiveEffect.Source.ofSpell(spell.id), ActiveEffect.Source.ofSpell(spell.id, free = true))
    val mark = spell.mark
    if (mark?.moves != true || held !in sources || !budget.bonusAction) return emptyList()
    if (mark.laterTurn && Actor.TurnMark.MARK_DROPPED in usedThisTurn) return emptyList()
    val borne = state.actors.values.any { it.id != id && it.hp > 0 && it.effects.any { effect -> effect.source == held && effect.caster == id } }
    if (borne) return emptyList()
    return state.inReachOf(this, spell, Spell.Side.Foes, rulebook).map { TurnChoice.MoveMark(spell.id, it.id, it.looks(rulebook)) }
}

/**
 * [mover] moves its mark to [move]'s target: the mark lands there from the Concentration it keeps, for the spell's
 * minutes from now, its dice those a higher slot gave it while the
 * creature that bore it is still in the fight ([markCarried]); a mark that hinders an ability asks which, as casting it does.
 */
internal fun DndState.markMoved(mover: Actor, move: TurnChoice.MoveMark, rulebook: Rulebook): SystemResult<DndEvent, DndFrame, DndResume> {
    val spell = mover.spells(rulebook).find { it.id == move.spell } ?: throw Refusal("${mover.id.value} knows no spell ${move.spell}")
    val mark = markCarried(mover, checkNotNull(spell.mark) { "${move.spell} leaves no mark" })
    val source = checkNotNull(mover.concentratingOn) { "${mover.id.value} keeps no mark up" }
    val moved = DndEvent.EffectAdded(move.target, markOf(mover.id, source, mark, runsOutAfter(mover, spell)))
    val asked = if (mark.hinders.isEmpty()) emptyList() else listOf(Next.Ask(hindranceToChoose(mover.id, source, move.target, mark.hinders)))
    return SystemResult(events = listOf(Occurrence.Own(moved)), next = asked)
}

/**
 * [mark] as [mover] holds it up now: with the dice it was laid with, which a higher slot may have added to, read off the
 * creature that bears it. shortcut: once that creature has left the fight, fled or surrendered, nothing tells the slot, so
 * the mark moves with the spell's own dice (weaker); upgrade when what a caster concentrates on holds its slot.
 */
internal fun DndState.markCarried(mover: Actor, mark: Automatic.Mark): Automatic.Mark =
    actors.values.flatMap { it.effects }.filter { it.source == mover.concentratingOn && it.caster == mover.id }
        .firstNotNullOfOrNull { it.modifier as? Modifier.Marked }?.let { mark.copy(dice = it.dice) } ?: mark

/** The mark [this] spell gives the creature it strikes, if it gives one. */
internal val Spell.mark: Automatic.Mark?
    get() = ((resolves as? Automatic.Gives)?.gift as? Automatic.Mark)
