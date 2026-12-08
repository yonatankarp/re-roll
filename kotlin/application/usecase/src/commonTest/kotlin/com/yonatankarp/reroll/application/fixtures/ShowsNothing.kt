package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.turn.Pending

/** A view of a rule system that shows nothing at all: no words, no options, no sheets, and nobody dead. */
internal class ShowsNothing<S : SystemState, F : SystemFrame, R : Resume<F>, V : SystemEvent> : SystemView<S, F, R, V> {
    override fun line(occurrence: Occurrence<V>, before: S): String? = null

    override fun choices(pending: Pending<F, R>, state: S): List<ChoiceGroup> = emptyList()

    override fun party(state: S): List<Sheet> = emptyList()

    override fun playerDied(state: S): Boolean = false
}
