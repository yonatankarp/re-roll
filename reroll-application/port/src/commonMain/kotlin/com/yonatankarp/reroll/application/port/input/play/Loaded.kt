package com.yonatankarp.reroll.application.port.input.play

import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.log.Resumption

/** What came of loading a saved run at a table. */
sealed interface Loaded {
    /**
     * The run is taken up again, at [session], where it stood when it was saved, under content [changed] since, each
     * plugin once, kept as they are now whatever becomes of the list.
     */
    class Playing(val session: Session, changed: List<Changed> = emptyList()) : Loaded {
        val changed: List<Changed> = changed.toList()
    }

    /** The [plugin] a save was played with has changed since: the run goes on, under the content as it is now. */
    data class Changed(val plugin: PluginId) {
        /** The change, in the words a player is told. */
        val said: String get() = "\"$plugin\" has changed since this game was saved, so some of it may play differently now."
    }

    /** The save cannot be played, for each of [findings], kept as they are now whatever becomes of the list. */
    class Refused(findings: List<Finding>) : Loaded {
        val findings: List<Finding> = findings.toList()

        init {
            require(this.findings.isNotEmpty()) { "A save is refused for something" }
        }
    }

    /** What is wrong with a save. */
    sealed interface Finding {
        /** What is wrong, in the words a player is told. */
        val said: String

        /** The text cannot be read as a save, for [flaw]. */
        data class Unreadable(val flaw: SaveFlaw) : Finding {
            override val said: String get() = flaw.said
        }

        /** The save is of a run of the adventure [saved], and the table has [playing] set out. */
        data class AnotherAdventure(val saved: PluginId, val playing: PluginId) : Finding {
            init {
                require(saved != playing) { "A save of the adventure being played is of no other" }
            }

            override val said: String get() = "This save is of the adventure \"$saved\", not \"$playing\""
        }

        /** The save was played with the [plugin], which is not among those the adventure is played with now. */
        data class MissingPlugin(val plugin: PluginId) : Finding {
            override val said: String get() = "This save needs the plugin \"$plugin\", which isn't loaded"
        }

        /** The run the save holds cannot be taken up again, for [finding]. */
        data class Unresumable(val finding: Resumption.Finding) : Finding {
            override val said: String
                get() = when (finding) {
                    is Resumption.Finding.AnotherSystem -> "This save uses the \"${finding.saved}\" system, not \"${finding.playing}\""
                    Resumption.Finding.NoRunStart -> "The save has no run start"
                    Resumption.Finding.StartedTwice -> "The save starts its run more than once"
                    Resumption.Finding.AnotherSeed -> "The save's run did not start from the seed it names"
                    Resumption.Finding.AnsweredUnasked -> "The save answers a decision its run was not waiting on"
                    Resumption.Finding.Damaged -> "The save is damaged: what it holds cannot happen under the rules and the adventure as they are"
                    Resumption.Finding.Unsettled -> "The save leaves its run before it settled"
                }
        }
    }
}
