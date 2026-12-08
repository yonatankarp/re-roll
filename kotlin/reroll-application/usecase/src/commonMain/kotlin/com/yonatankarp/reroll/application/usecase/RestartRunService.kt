package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.content.RestartRun
import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.run.turn.Input

/** [RestartRun] through [startRun], with the options the run's start chose. */
class RestartRunService(private val startRun: StartRun) : RestartRun {
    override operator fun invoke(session: Session): Started {
        val settings = when (val start = session.inputs.first()) {
            is Input.Start -> start.settings
            is Input.Answer -> error("A run's inputs begin with its start")
        }
        return startRun(session.adventure, settings)
    }
}
