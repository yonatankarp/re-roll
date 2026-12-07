package com.yonatankarp.reroll.application.port.input.play

import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.log.Resumption

/** What came of loading a saved run at a table. */
sealed interface Loaded {
    /** The run is taken up again, at [session], where it stood when it was saved. */
    class Playing(val session: Session) : Loaded

    /** The save cannot be played, for each of [findings], kept as they are now whatever becomes of the list. */
    class Refused(findings: List<Finding>) : Loaded {
        val findings: List<Finding> = findings.toList()

        init {
            require(this.findings.isNotEmpty()) { "A save is refused for something" }
        }
    }

    /** What is wrong with a save. */
    sealed interface Finding {
        /** The text cannot be read as a save, for [flaw]. */
        data class Unreadable(val flaw: SaveFlaw) : Finding

        /** The save is of a run of the adventure [saved], and the table has [playing] set out. */
        data class AnotherAdventure(val saved: PluginId, val playing: PluginId) : Finding {
            init {
                require(saved != playing) { "A save of the adventure being played is of no other" }
            }
        }

        /** The run the save holds cannot be taken up again, for [finding]. */
        data class Unresumable(val finding: Resumption.Finding) : Finding
    }
}
