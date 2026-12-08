package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.content.RestartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Session

/** Runs started again on the old road, each from the seed "again" and how many came before; every run asked is kept. */
class WatchedRestarts : RestartRun {
    val asked = mutableListOf<Session>()

    override fun invoke(session: Session): Started {
        asked += session
        return Started.Playing(aWalkOnTheOldRoad(seed = "again ${asked.size}"))
    }
}
