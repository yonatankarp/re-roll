package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier

/**
 * The halts ending as the turn of the creature whose turn it is ends: each one on it held until the end of its turn in
 * this round or an earlier one, its turn then having been passed over. The halt alone ends, so what else the same
 * command left, as Prone, stays.
 */
internal fun DndState.haltsEnding(): List<DndEvent> {
    val combat = combat ?: return emptyList()
    val actor = actors.getValue(combat.current)
    return actor.effects.filter { effect ->
        effect.what == ActiveEffect.What.Changes(Modifier.Halted) && effect.runsOut?.let { combat.round >= it.round } ?: false
    }.map { DndEvent.HaltEnded(actor.id, it.caster) }
}
