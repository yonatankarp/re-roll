package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier

/**
 * What runs out as the turn of the creature whose turn it is ends, a halt apart ([haltsEnding]): each effect on it held
 * until the end of its own turn in this round or an earlier one, as a failed save's rider, ended by its source and its
 * caster, each once.
 */
internal fun DndState.endingWithTheTurn(): List<DndEvent> {
    val combat = combat ?: return emptyList()
    val actor = actors.getValue(combat.current)
    return actor.effects.filter { effect ->
        effect.what != ActiveEffect.What.Changes(Modifier.Halted) &&
            effect.runsOut?.let { it.atItsTurnEnd && combat.round >= it.round } ?: false
    }.map { DndEvent.EffectEnded(actor.id, it.source, it.caster) }.distinct()
}

/**
 * What ran out unseen as the turn now under way starts: each effect held until the end of its bearer's turn in a round
 * before this one, that turn having been passed over (its bearer dead or Stable). A halt ends as its own event
 * ([DndEvent.HaltEnded]), anything else by its source and its caster, each once, bearer by bearer.
 */
internal fun DndState.passedOverRunOuts(): List<DndEvent> {
    val combat = combat ?: return emptyList()
    return actors.values.flatMap { actor ->
        actor.effects.filter { effect -> effect.runsOut?.let { it.atItsTurnEnd && it.round < combat.round } ?: false }
            .map {
                if (it.what == ActiveEffect.What.Changes(Modifier.Halted)) {
                    DndEvent.HaltEnded(actor.id, it.caster)
                } else {
                    DndEvent.EffectEnded(actor.id, it.source, it.caster)
                }
            }
    }.distinct()
}
