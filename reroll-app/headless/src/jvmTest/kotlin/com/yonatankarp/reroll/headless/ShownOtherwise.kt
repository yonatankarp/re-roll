package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup

/** The very run [run] is, kept as the same text, but showing it with no choices to make. */
internal class ShownOtherwise(run: Session) : Session by run {
    override val choices: List<ChoiceGroup> = emptyList()
}
