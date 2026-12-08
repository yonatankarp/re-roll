package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.LuckChanged

/** A view of d6 that shows the party as the one [sheet] given, and everything else as the chronicle does. */
internal class Portrait(private val sheet: Sheet) : SystemView<D6State, D6Frame, ChooseCost, LuckChanged> by Chronicle {
    override fun party(state: D6State): List<Sheet> = listOf(sheet)
}
