package com.yonatankarp.reroll.bot.fixtures

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.play.Trial
import com.yonatankarp.reroll.application.port.input.play.TryChoice
import com.yonatankarp.reroll.kernel.decision.Option

/** Tries each choice as ending the adventure where its id starts with `end`, and going on elsewhere; it counts each try. */
internal class TriesEndings : TryChoice {
    var tried = 0
        private set

    override fun invoke(session: Session, option: Option.Id): Trial? {
        tried++
        return if (option.value.startsWith("end")) Trial.Ends else Trial.GoesOn
    }
}
