package com.yonatankarp.reroll.json.save

import com.yonatankarp.reroll.kernel.encounter.Encounter
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** The key every saved object of several kinds names its kind under. */
internal const val KIND = "kind"

/** An object of the save's own [kind], with the fields [fields] puts in it. */
internal fun kind(kind: String, fields: JsonObjectBuilder.() -> Unit): JsonObject = buildJsonObject {
    put(KIND, kind)
    fields()
}

/** How an encounter ended, as a save words it. */
internal val Encounter.Outcome.word: String
    get() = when (this) {
        Encounter.Outcome.Victory -> "victory"
        Encounter.Outcome.Defeat -> "defeat"
        Encounter.Outcome.Flee -> "flee"
    }
