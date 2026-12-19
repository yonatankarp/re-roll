package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence

/**
 * What gaining [levels] of Exhaustion (losing them when below 0) comes to: the change, and when it reaches the sixth
 * level while the creature is alive, its death and its defeat.
 */
fun Actor.exhaustionEvents(levels: Int): List<Occurrence<DndEvent>> {
    val changed = Occurrence.Own(DndEvent.ExhaustionChanged(id, levels))
    // A creature already at the sixth level is dead, so only one reaching it from below can die of it.
    return if ((exhaustion + levels).isDeadly && !isDead) {
        val died = Occurrence.Own(DndEvent.ExhaustedToDeath(id))
        listOf(changed, died, Occurrence.Told(NarrativeEvent.ActorDefeated(id)))
    } else {
        listOf(changed)
    }
}
