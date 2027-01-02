package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

/**
 * [result] with the Concentration of each creature its own events leave Incapacitated ended right after the event that
 * does, as the condition breaks it: Incapacitated itself, or Paralyzed, Petrified, Stunned or Unconscious.
 */
internal fun DndState.concentrationBroken(result: Stepped): Stepped {
    var state = this
    val events = result.events.flatMap { occurrence ->
        val event = (occurrence as? Occurrence.Own)?.event ?: return@flatMap listOf(occurrence)
        state = state.apply(event)
        val ended = state.actors.values.filter { it.concentratingOn != null && it.isIncapacitated }.map { DndEvent.ConcentrationEnded(it.id) }
        ended.forEach { state = state.apply(it) }
        listOf(occurrence) + ended.map { Occurrence.Own(it) }
    }
    return if (events.size == result.events.size) result else SystemResult(events, result.next)
}
