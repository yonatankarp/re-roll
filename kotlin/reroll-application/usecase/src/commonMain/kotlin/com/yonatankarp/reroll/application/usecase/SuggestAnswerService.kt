package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.play.SuggestAnswer
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice

/** [SuggestAnswer] by the session itself, which knows its run. */
object SuggestAnswerService : SuggestAnswer {
    override operator fun invoke(session: Session, dice: Dice): Option.Id? = session.suggested(dice)
}
