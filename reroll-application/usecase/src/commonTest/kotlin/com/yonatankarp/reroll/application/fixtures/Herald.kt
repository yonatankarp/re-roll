package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.turn.Pending

/** The herald, who cries each bearing taken up with the die rolled for it, and shows nothing else. */
internal object Herald : SystemView<Arms, Bear, Asked, Borne> {
    override fun line(occurrence: Occurrence<Borne>, before: Arms): String? = when (occurrence) {
        is Occurrence.Own -> "${occurrence.event.bearing}: ${occurrence.event.option}, ${occurrence.event.roll}"
        is Occurrence.Told -> null
    }

    override fun choices(pending: Pending<Bear, Asked>, state: Arms): List<ChoiceGroup> = emptyList()

    override fun party(state: Arms): List<Sheet> = emptyList()

    override fun playerDied(state: Arms): Boolean = false
}
