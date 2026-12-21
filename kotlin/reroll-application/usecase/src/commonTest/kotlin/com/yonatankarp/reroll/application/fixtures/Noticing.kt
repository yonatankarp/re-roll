package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.LuckChanged

/** The chronicle's view of d6 with words for a clue found: what the party noticed. */
internal object Noticing : SystemView<D6State, D6Frame, ChooseCost, LuckChanged> by Chronicle {
    override fun clue(text: String): String = "You notice: $text"
}
