package com.yonatankarp.reroll.application.port.input.content

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.kernel.content.Issue

/** What came of starting a run of an adventure. */
sealed interface Started {
    /** The run is under way, at [session]. */
    class Playing(val session: Session) : Started

    /**
     * The adventure could not be opened, for each of [issues], and no run was started. The issues are kept as they
     * are now whatever becomes of the list.
     */
    class Refused(issues: List<Issue>) : Started {
        val issues: List<Issue> = issues.toList()

        init {
            require(this.issues.isNotEmpty()) { "A run is refused for something" }
        }
    }
}
