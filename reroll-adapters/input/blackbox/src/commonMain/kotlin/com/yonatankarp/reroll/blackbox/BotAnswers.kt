package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.run.turn.Input

/** What came of the bot's run a case is recorded from. */
sealed interface BotAnswers {
    /** The run ended, having given [answers], each with the decision it answered, in turn after the start. */
    class Given(answers: List<Input.Answer>) : BotAnswers {
        val answers: List<Input.Answer> = answers.toList()
    }

    /** The run could not be played to its end, for [said]. */
    data class Unfinished(val said: String) : BotAnswers
}
