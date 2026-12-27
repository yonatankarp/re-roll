package com.yonatankarp.reroll.importer.page

/**
 * A match: its [value] and [range] in the text, its [groups] numbered as the pattern writes them (the whole match
 * first; a group that took no part null), and its [named] groups by name.
 */
class JsMatch(val value: String, val range: IntRange, val groups: List<String?>, val named: Map<String, String?>) {
    /** Each group's text, a group that took no part as the empty text. */
    val groupValues: List<String> get() = groups.map { it.orEmpty() }
}
