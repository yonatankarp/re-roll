package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier

/**
 * What runs out as the turn of the creature whose turn it is ends, a halt apart ([haltsEnding]): each effect on it held
 * until the end of its own turn in this round or an earlier one, as a failed save's rider, ended by its source and its
 * caster.
 */
internal fun DndState.endingWithTheTurn(): List<DndEvent> {
    val combat = combat ?: return emptyList()
    val actor = actors.getValue(combat.current)
    return actor.effects.filter { effect ->
        effect.what != ActiveEffect.What.Changes(Modifier.Halted) &&
            effect.runsOut?.let { it.atItsTurnEnd && combat.round >= it.round } ?: false
    }.map { DndEvent.EffectEnded(actor.id, it.source, it.caster) }
}
