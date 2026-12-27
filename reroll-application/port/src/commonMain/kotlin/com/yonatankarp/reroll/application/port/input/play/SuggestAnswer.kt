package com.yonatankarp.reroll.application.port.input.play

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice

/**
 * The answer the rule system's own tactics suggest to the decision a session waits on, drawing on the asker's [dice]
 * and never the run's; null where they suggest none. It only asks: the run is played on by answering through
 * [AnswerDecision].
 */
interface SuggestAnswer {
    operator fun invoke(session: Session, dice: Dice): Option.Id?
}
