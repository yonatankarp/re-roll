package com.yonatankarp.reroll.json.fixtures

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.turn.Pending

/** The bout shown as nothing: what is saved of it is all its tests read. */
internal object BoutUnseen : SystemView<Corner, Exchange, Bell, Winded> {
    override fun line(occurrence: Occurrence<Winded>, before: Corner): String? = null

    override fun choices(pending: Pending<Exchange, Bell>, state: Corner): List<ChoiceGroup> = emptyList()

    override fun party(state: Corner): List<Sheet> = emptyList()

    override fun playerDied(state: Corner): Boolean = false
}
