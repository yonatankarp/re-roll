package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.content.RestartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.kernel.content.Issue

/**
 * Runs started again whose first [refusals] restarts are refused, as an adventure changed since it was begun is, and
 * every restart after them throws [BROKEN], past what a restart tells.
 */
class BrokenRestarts(private val refusals: Int = 0) : RestartRun {
    private var asked = 0

    override fun invoke(session: Session): Started {
        asked += 1
        if (asked > refusals) error(BROKEN)
        return Started.Refused(listOf(Issue(session.adventure.value, "scenes.yaml", "unknown scene \"attic\"")))
    }
}
