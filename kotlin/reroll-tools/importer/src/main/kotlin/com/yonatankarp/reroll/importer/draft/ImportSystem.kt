package com.yonatankarp.reroll.importer.draft

import com.yonatankarp.reroll.importer.value.Value

/** An entry a parser read from a book's page: its file's [slug], the [entry] and the [notes] on what it could not play. */
class ParsedEntry(val slug: String, val entry: Value, val notes: List<String>)

/** Reads the entries of one content folder from a book's page, for the plugin named. */
fun interface HtmlParser {
    fun parse(html: String, plugin: String): List<ParsedEntry>
}

/**
 * What a rule system brings to the importer: its [id], its page [parsers] and its [importKinds], each by content
 * folder, and its check of an entry.
 */
interface ImportSystem {
    val id: String

    val parsers: Map<String, HtmlParser>

    val importKinds: Map<String, ImportKind<*>>

    /** Why the system does not read [entry] as an entry of [folder], each thing wrong in a line; none where it does. */
    fun refusals(folder: String, entry: Value): List<String>
}
