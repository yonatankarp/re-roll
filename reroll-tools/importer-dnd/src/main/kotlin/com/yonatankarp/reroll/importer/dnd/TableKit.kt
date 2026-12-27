package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.draft.ParsedEntry
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// What the table parsers share: a page's title, a table's cells as plain text, names kept unique within a book,
// where a table sits, a labelled line and the DCs printed.

internal val commas = JsRegex(",", "g")
private val titleTag = JsRegex("""<title>([\s\S]*?)<\/title>""")
internal val tableTag = JsRegex("""<table\b[\s\S]*?<\/table>""", "g")

internal fun bookTitle(html: String): String = plainText(titleTag.find(html)?.groupValues?.get(1).orEmpty()).ifEmpty { "book" }

internal fun cellsOf(table: String): List<List<String>> = spannedRowsOf(table).map { row -> row.map(::plainText) }

private val startsWithDigit = JsRegex("""^\d""")

/**
 * [rows] without the footnotes under a table [width] columns wide: the last rows that start with no number and are
 * short or hold nothing past a first cell spanning the row.
 */
internal fun withoutFootnotes(rows: List<List<String>>, width: Int): List<List<String>> {
    fun isFootnote(row: List<String>) =
        (row.size < width || row.drop(1).all { it.isEmpty() }) && !startsWithDigit.test(row.firstOrNull().orEmpty())
    return rows.dropLastWhile(::isFootnote)
}

private val noteMark = JsRegex("""^[*†‡§]""")
private val nextNote = JsRegex("""(?<=[.!?)”"’']) (?=[*†‡§])""")

/**
 * The footnotes in the rows [withoutFootnotes] leaves out of [rows], each as printed, its mark first: a row may print
 * several, one after another. A row that opens with no mark is a ragged one, and none.
 */
internal fun footnotesOf(rows: List<List<String>>, width: Int): List<String> =
    rows.drop(withoutFootnotes(rows, width).size).map { row -> row.filter { it.isNotEmpty() }.joinToString(" ") }
        .filter(noteMark::test).flatMap { nextNote.split(it).filterNotNull() }

// Names that stay unique within one book, so same-named tables don't overwrite each other.
internal fun uniqueSlugs(): (String) -> String {
    val seen = mutableMapOf<String, Int>()
    return { name ->
        val base = slugOf(name).ifEmpty { "table" }
        val count = (seen[base] ?: 0) + 1
        seen[base] = count
        if (count == 1) base else "$base-$count"
    }
}

internal fun parsed(slug: String, entry: Value.Mapping) = ParsedEntry(slug, entry, emptyList())

internal fun headingBefore(headings: List<BookHeading>, at: Int): BookHeading? = headings.lastOrNull { it.start < at }

internal fun sourceOf(title: String, before: BookHeading?) = (if (before != null) "$title: ${before.title}" else title).text

// The value printed after "<name>:" on the first line that starts so, trimmed.
internal fun labelled(lines: List<String>, name: String): String? =
    lines.firstOrNull { it.startsWith("$name:") }?.substring(name.length + 1)?.trimmed()

private val dc = JsRegex("""\bDC (\d+)""", "g")

/** Every DC [lines] print, in order. */
internal fun dcsIn(lines: List<String>): List<Double> = lines.flatMap { line -> dc.findAll(line).map { jsNumber(it.groupValues[1]) }.toList() }
