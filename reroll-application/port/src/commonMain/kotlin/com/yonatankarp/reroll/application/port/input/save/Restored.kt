package com.yonatankarp.reroll.application.port.input.save

import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.kernel.content.Issue

/** What came of loading the run saved under a name. */
sealed interface Restored {
    /**
     * The run is taken up again, at [session], where it stood when it was saved, under content [changed] since, kept as
     * they are now whatever becomes of the list.
     */
    class Playing(val session: Session, changed: List<Loaded.Changed> = emptyList()) : Restored {
        val changed: List<Loaded.Changed> = changed.toList()
    }

    /** Nothing is saved under the name. */
    data object NoSuchSave : Restored

    /** What is saved under the name cannot be read, as the saves [said]. */
    data class NotRead(val said: String) : Restored

    /**
     * The adventure the save is of cannot be opened, for each of [issues], kept as they are now whatever becomes of
     * the list.
     */
    class Unplayable(issues: List<Issue>) : Restored {
        val issues: List<Issue> = issues.toList()

        init {
            require(this.issues.isNotEmpty()) { "An adventure is refused for something" }
        }
    }

    /** The save cannot be played, for each of [findings], kept as they are now whatever becomes of the list. */
    class Refused(findings: List<Loaded.Finding>) : Restored {
        val findings: List<Loaded.Finding> = findings.toList()

        init {
            require(this.findings.isNotEmpty()) { "A save is refused for something" }
        }
    }
}
