package com.yonatankarp.reroll.application.port.input.content

import com.yonatankarp.reroll.application.port.input.play.Session

/**
 * The adventure of [a run][invoke] begun again: a new run, from the next seed, with the options its start chose for
 * the rule system's settings, the adventure opened as it is now.
 */
interface RestartRun {
    operator fun invoke(session: Session): Started
}
