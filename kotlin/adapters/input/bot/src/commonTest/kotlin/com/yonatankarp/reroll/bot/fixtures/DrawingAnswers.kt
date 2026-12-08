package com.yonatankarp.reroll.bot.fixtures

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.play.SuggestAnswer
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice

/** Tactics that answer each decision with an option drawn on the dice they are handed, so the answers show whose dice. */
internal object DrawingAnswers : SuggestAnswer {
    override fun invoke(session: Session, dice: Dice): Option.Id? =
        session.pending?.options?.let { options -> options[dice.below(options.size)].id }
}
