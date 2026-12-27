package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.play.ReplayRun
import com.yonatankarp.reroll.application.port.input.play.Replayed
import com.yonatankarp.reroll.application.port.input.play.Session

/** [ReplayRun] by the session itself, which knows its seed and inputs. */
object ReplayRunService : ReplayRun {
    override operator fun invoke(session: Session): Replayed = session.replayed()
}
