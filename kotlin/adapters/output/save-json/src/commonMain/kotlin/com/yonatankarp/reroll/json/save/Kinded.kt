package com.yonatankarp.reroll.json.save

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * One of a rule system's own frames, resumes, effects or events as it is saved: its [name] among its class's kinds,
 * a lower camel case word the save namespaces with the system's id, and its [fields], kept as they are now. The kind
 * is the save's to write, so the fields cannot hold one. Two alike are equal.
 */
@ConsistentCopyVisibility
data class Kinded private constructor(val name: String, val fields: JsonObject) {
    init {
        require(NAME.matches(name)) { "A kind's name is a lower camel case word, not \"$name\"" }
        require(KIND !in fields) { "The save writes the kind of $name: its fields can't hold one" }
    }

    companion object {
        private val NAME = Regex("[a-z][A-Za-z0-9]*")

        /** [name] with [fields], kept as they are now whatever becomes of the map given. */
        operator fun invoke(name: String, fields: Map<String, JsonElement>): Kinded =
            Kinded(name, JsonObject(fields.toMap()))
    }
}
