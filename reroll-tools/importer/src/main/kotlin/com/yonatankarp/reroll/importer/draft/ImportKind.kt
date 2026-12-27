package com.yonatankarp.reroll.importer.draft

import com.yonatankarp.reroll.importer.value.Value

/**
 * How a rule system turns one kind of book text into entries: it cuts the text into its sources, checks an encoding
 * written ahead of time for one, says what a model is asked for one where none is, tells whether a reviewed entry has
 * the same text, so its mechanics are reused, and builds the entry. The ids of its entries hold `<idPrefix>/<slug>`.
 */
interface ImportKind<S : ImportSource> {
    val idPrefix: String

    fun split(text: String): List<S>

    fun validateProvided(encoding: Value, source: S): Checked

    /** What a model is asked for [source]'s encoding, and how its answer is checked. */
    fun job(source: S): ModelJob

    fun matchesReference(source: S, reference: Value): Boolean

    /** The entry of [source] for [plugin], from the [draft] encoding and the [reference] entry where there are, naming the [knownIds]. */
    fun build(source: S, draft: Value?, reference: Value?, plugin: String, knownIds: List<String>): Built
}
