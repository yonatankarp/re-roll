package com.yonatankarp.reroll.importer.draft

import com.yonatankarp.reroll.importer.value.Value

/** An entry a rule system made of one source, with the [notes] on what it could not play. */
class Built(val entry: Value, notes: List<String>) {
    val notes: List<String> = notes.toList()
}
