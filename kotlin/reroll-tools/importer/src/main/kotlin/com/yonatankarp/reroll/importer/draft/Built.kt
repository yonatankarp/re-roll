package com.yonatankarp.reroll.importer.draft

import com.yonatankarp.reroll.importer.value.Value

/** An entry a rule system made of one source, with the [notes] on what it could not play, [reused] where its mechanics are a reviewed entry's. */
class Built(val entry: Value, notes: List<String>, val reused: Boolean = false) {
    val notes: List<String> = notes.toList()
}
