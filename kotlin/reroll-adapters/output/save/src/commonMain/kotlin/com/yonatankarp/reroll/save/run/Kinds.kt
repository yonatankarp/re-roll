package com.yonatankarp.reroll.save.run

import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.save.record.KIND
import com.yonatankarp.reroll.save.record.Stored

/** A record of the save's own [kind], holding [fields] after it, in their order. */
internal fun kind(kind: String, vararg fields: Pair<String, Stored>): Stored.Record =
    Stored.Record(mapOf(KIND to Stored.Text(kind), *fields))

/** How an encounter ended, as a save words it. */
internal val Encounter.Outcome.word: String
    get() = when (this) {
        Encounter.Outcome.Victory -> "victory"
        Encounter.Outcome.Defeat -> "defeat"
        Encounter.Outcome.Flee -> "flee"
    }

/** The outcome a save's [word] names, or none. */
internal fun outcome(word: String): Encounter.Outcome? = Encounter.Outcome.entries.find { it.word == word }
