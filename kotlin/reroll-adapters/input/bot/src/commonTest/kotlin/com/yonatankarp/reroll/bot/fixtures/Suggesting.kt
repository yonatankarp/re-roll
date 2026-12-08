package com.yonatankarp.reroll.bot.fixtures

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.play.SuggestAnswer
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice

/** Tactics that suggest [answers], an option for each decision by its id, and nothing elsewhere; it counts each ask. */
internal class Suggesting(private val answers: Map<String, String>) : SuggestAnswer {
    var asked = 0
        private set

    override fun invoke(session: Session, dice: Dice): Option.Id? {
        asked++
        return session.pending?.id?.let(answers::get)?.let(Option::Id)
    }
}
