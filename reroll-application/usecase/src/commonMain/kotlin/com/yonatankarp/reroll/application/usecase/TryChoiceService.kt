package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.play.Trial
import com.yonatankarp.reroll.application.port.input.play.TryChoice
import com.yonatankarp.reroll.kernel.decision.Option

object TryChoiceService : TryChoice {
    @OptIn(PlaysTheRun::class)
    override operator fun invoke(session: Session, option: Option.Id): Trial? = session.tried(option)
}
