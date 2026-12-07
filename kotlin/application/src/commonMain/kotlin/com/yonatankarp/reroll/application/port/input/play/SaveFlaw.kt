package com.yonatankarp.reroll.application.port.input.play

import com.yonatankarp.reroll.kernel.plugin.PluginId

/** Why a text cannot be read as a save, said in the words a player is told. Two alike are equal. */
sealed interface SaveFlaw {
    /** The flaw in the words a player is told. */
    val said: String

    /** The text is not written the way any save is. */
    data object Garbled : SaveFlaw {
        override val said: String get() = "The save file isn't a save"
    }

    /** The save is written in the format [version], as the save writes it, newer than any this game reads. */
    data class NewerFormat(val version: String) : SaveFlaw {
        override val said: String
            get() = "Unknown save format $version: this save was made by a newer version of Re-roll"
    }

    /** The save is written in the format [version], as the save writes it, which no version of this game wrote. */
    data class UnknownFormat(val version: String) : SaveFlaw {
        override val said: String get() = "Unknown save format $version"
    }

    /**
     * The save is of a run played under the rule system it names [saved], as it writes it, whether or not that names
     * one, and its text is read for [reading].
     */
    data class AnotherSystem(val saved: String, val reading: PluginId) : SaveFlaw {
        init {
            require(saved != reading.toString()) { "A save of the system it is read for is of no other" }
        }

        override val said: String get() = "This save uses the \"$saved\" system, not \"$reading\""
    }

    /** What the save holds at the place [at] is not what belongs there. */
    data class Malformed(val at: String) : SaveFlaw {
        override val said: String get() = "Invalid save file: nothing readable at $at"
    }

    /** What the save holds at the place [at] is of [kind], which nothing there can be. */
    data class UnknownKind(val at: String, val kind: String) : SaveFlaw {
        override val said: String get() = "Invalid save file: unknown kind \"$kind\" at $at"
    }
}
