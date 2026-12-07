package com.yonatankarp.reroll.save.system

import com.yonatankarp.reroll.save.record.KIND
import com.yonatankarp.reroll.save.record.Stored

/**
 * One of a rule system's own frames, resumes, effects or events as it is saved: its [name] among its class's kinds,
 * a lower camel case word the save namespaces with the system's id, `system:name`, and its [fields]. The kind is the
 * save's to write, so the fields cannot hold one. Two alike are equal.
 */
@ConsistentCopyVisibility
data class Kinded private constructor(val name: String, val fields: Stored.Record) {
    init {
        require(NAME.matches(name)) { "A kind's name is a lower camel case word, not \"$name\"" }
        require(KIND !in fields.fields) { "The save writes the kind of $name: its fields can't hold one" }
    }

    companion object {
        private val NAME = Regex("[a-z][A-Za-z0-9]*")

        /** [name] with [fields], kept as they are now whatever becomes of the map given. */
        operator fun invoke(name: String, fields: Map<String, Stored>): Kinded = Kinded(name, Stored.Record(fields))
    }
}
