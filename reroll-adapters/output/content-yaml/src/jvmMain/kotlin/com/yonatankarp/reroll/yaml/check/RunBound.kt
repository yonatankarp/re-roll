package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.yaml.adventure.SceneLinks

/** What the rule system makes of an adventure's run when the plugins are checked: bound, or refused. */
sealed interface RunBound<in C : Check> {
    /**
     * The run is bound: each of its scenes links the library headings [linked] gives, the system's own among them, and
     * its encounters field the [fighters], each by its id in a fight.
     */
    class Linking<in C : Check>(val fighters: Set<String> = emptySet(), val linked: (SceneLinks<C>) -> List<String>) : RunBound<C>

    /** The run cannot be played, for each of [issues], in the order found; never none. */
    class Refused(issues: List<Issue>) : RunBound<Check> {
        val issues: List<Issue> = issues.toList()

        init {
            require(this.issues.isNotEmpty()) { "A run is refused for something" }
        }
    }
}
