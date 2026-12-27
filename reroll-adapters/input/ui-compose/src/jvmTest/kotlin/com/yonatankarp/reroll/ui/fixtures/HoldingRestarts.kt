package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.content.RestartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Session

/** Runs started again on the old road that hold [worker] once started, so the game is kept at work on the new run's page. */
class HoldingRestarts(private val worker: HeldWorker) : RestartRun {
    override fun invoke(session: Session): Started {
        worker.hold()
        return Started.Playing(aWalkOnTheOldRoad(seed = "again"))
    }
}
