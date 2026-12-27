package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.kernel.decision.Option

/** [run] as one whose page cannot be read: asking which of its choices end early throws [BROKEN], past what it tells. */
class Unreadable(run: Session) : Session by run {
    override val endsEarly: Set<Option.Id> get() = error(BROKEN)
}
