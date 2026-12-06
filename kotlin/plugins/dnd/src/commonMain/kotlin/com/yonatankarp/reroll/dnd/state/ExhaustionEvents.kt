package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.kernel.system.SystemEvent
import com.yonatankarp.reroll.kernel.system.NarrativeEvent

/**
 * What gaining [levels] of Exhaustion (losing them when below 0) comes to: the change, and when it reaches the sixth
 * level from below it while alive, death and the actor's defeat.
 */
fun Actor.exhaustionEvents(levels: Int): List<SystemEvent> {
    val changed = DndEvent.ExhaustionChanged(id, levels)
    // A creature already at the sixth level is dead, so only one reaching it from below can die of it.
    return if ((exhaustion + levels).isDeadly && !isDead) {
        listOf(changed, DndEvent.ExhaustedToDeath(id), NarrativeEvent.ActorDefeated(id))
    } else {
        listOf(changed)
    }
}
