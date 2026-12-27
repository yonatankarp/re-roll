package com.yonatankarp.reroll.save.run

import com.yonatankarp.reroll.kernel.encounter.Encounter

/** How an encounter ended, as a save words it. */
internal val Encounter.Outcome.word: String
    get() = when (this) {
        Encounter.Outcome.Victory -> "victory"
        Encounter.Outcome.Defeat -> "defeat"
        Encounter.Outcome.Flee -> "flee"
    }

/** The outcome a save's [word] names, or none. */
internal fun outcome(word: String): Encounter.Outcome? = Encounter.Outcome.entries.find { it.word == word }
