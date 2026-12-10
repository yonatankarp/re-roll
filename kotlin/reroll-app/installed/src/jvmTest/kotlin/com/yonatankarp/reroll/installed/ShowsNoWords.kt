package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.turn.Pending

/** A view of D&D with no words, choices or sheets of its own, and a hero who never dies, for what is counted beside it. */
internal object ShowsNoWords : SystemView<DndState, DndFrame, DndResume, DndEvent> {
    override fun line(occurrence: Occurrence<DndEvent>, before: DndState): String? = null

    override fun choices(pending: Pending<DndFrame, DndResume>, state: DndState): List<ChoiceGroup> = emptyList()

    override fun party(state: DndState): List<Sheet> = emptyList()

    override fun playerDied(state: DndState): Boolean = false
}
