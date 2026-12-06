package com.yonatankarp.reroll.application.content

import com.yonatankarp.reroll.application.play.Table
import com.yonatankarp.reroll.kernel.content.Issue

/** What came of opening an adventure. */
sealed interface Opened {
    /** The adventure is set out on [table]. */
    class Ready(val table: Table) : Opened

    /** The adventure cannot be played, for each of [issues], kept as they are now whatever becomes of the list. */
    class Refused(issues: List<Issue>) : Opened {
        val issues: List<Issue> = issues.toList()

        init {
            require(this.issues.isNotEmpty()) { "An adventure is refused for something" }
        }
    }
}
