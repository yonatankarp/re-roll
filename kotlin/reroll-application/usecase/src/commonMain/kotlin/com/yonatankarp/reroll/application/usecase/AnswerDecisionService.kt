package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Autosave
import com.yonatankarp.reroll.kernel.decision.Option

/**
 * [AnswerDecision] by the session itself, which knows its run, the run it carries on to kept by [autosave] where the
 * game keeps one, and what came of that told with it; an answer refused keeps nothing.
 */
class AnswerDecisionService(private val autosave: Autosave? = null) : AnswerDecision {
    override operator fun invoke(session: Session, option: Option.Id): Answered = when (val answered = session.answer(option)) {
        is Answered.Next -> Answered.Next(answered.session, autosave?.invoke(answered.session))
        is Answered.Refused -> answered
    }
}
