package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

/**
 * [result] with the Concentration of each creature its own events leave Incapacitated ended as the condition breaks it:
 * Incapacitated itself, or Paralyzed, Petrified, Stunned or Unconscious, or at 0 Hit Points, where it dies or falls
 * Unconscious, whatever the damage that put it there asked. The ending comes after the event and what is told of it, as
 * a creature downed; the Concentration save that damage asks runs as a later step, which finds it ended. Damage outside
 * a fight always leaves a Hit Point, so a fight's steps and its start are all that need it.
 */
internal fun DndState.concentrationBroken(result: Stepped): Stepped {
    var state = this
    val events = mutableListOf<Occurrence<DndEvent>>()
    var owed = emptyList<DndEvent.ConcentrationEnded>()
    for (occurrence in result.events) {
        val event = (occurrence as? Occurrence.Own)?.event
        if (event == null) {
            events += occurrence
            continue
        }
        events += owed.map { Occurrence.Own(it) }
        owed = emptyList()
        events += occurrence
        state = state.apply(event)
        owed = state.actors.values.filter { it.concentratingOn != null && (it.isIncapacitated || it.isDown) }.map { DndEvent.ConcentrationEnded(it.id) }
        owed.forEach { state = state.apply(it) }
    }
    events += owed.map { Occurrence.Own(it) }
    return if (events == result.events) result else SystemResult(events, result.next)
}
