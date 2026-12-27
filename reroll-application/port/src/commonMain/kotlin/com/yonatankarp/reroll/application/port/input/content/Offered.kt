package com.yonatankarp.reroll.application.port.input.content

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.system.SystemSetting

/** What the player is offered before a run of an adventure starts. */
sealed interface Offered {
    /**
     * The adventure opened and its rule system asks for [settings], in the order it asks, possibly none. They are
     * kept as they are now whatever becomes of the list.
     */
    class Settings(settings: List<SystemSetting>) : Offered {
        val settings: List<SystemSetting> = settings.toList()
    }

    /**
     * The adventure could not be opened, for each of [issues], so nothing can be offered. The issues are kept as they
     * are now whatever becomes of the list.
     */
    class Refused(issues: List<Issue>) : Offered {
        val issues: List<Issue> = issues.toList()

        init {
            require(this.issues.isNotEmpty()) { "An adventure is refused for something" }
        }
    }
}
