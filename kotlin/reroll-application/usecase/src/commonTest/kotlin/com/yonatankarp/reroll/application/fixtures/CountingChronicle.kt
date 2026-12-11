package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.log.Telling
import com.yonatankarp.reroll.run.turn.Pending

/** The chronicle, counting how many times it has been [asked] for a line, the options, a roll or a tally. */
internal class CountingChronicle : SystemView<D6State, D6Frame, ChooseCost, LuckChanged> by Chronicle {
    var asked = 0
        private set

    override fun line(occurrence: Occurrence<LuckChanged>, before: D6State): String? =
        Chronicle.line(occurrence, before).also { asked++ }

    override fun choices(pending: Pending<D6Frame, ChooseCost>, state: D6State): List<ChoiceGroup> =
        Chronicle.choices(pending, state).also { asked++ }

    override fun roll(event: LuckChanged, before: D6State): Roll = Chronicle.roll(event, before).also { asked++ }

    override fun tally(said: List<Telling.Said<D6State, LuckChanged>>): List<String> = Chronicle.tally(said).also { asked++ }
}
