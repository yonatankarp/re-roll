package com.yonatankarp.reroll.bot

import com.yonatankarp.reroll.kernel.content.Issue

/** What came of the bot testing an adventure. */
sealed interface Tested {
    /** Its runs were played, and found as [report] says. */
    class Reported internal constructor(val report: Report) : Tested

    /** The adventure could not be opened, for each of [issues], and no run was played. */
    class Refused internal constructor(val issues: List<Issue>) : Tested
}
