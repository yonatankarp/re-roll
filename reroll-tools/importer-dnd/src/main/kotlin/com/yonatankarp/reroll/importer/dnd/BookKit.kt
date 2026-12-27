package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.dnd.yaml.DndWords
import com.yonatankarp.reroll.importer.page.JsRegex

/**
 * A heading of a saved page: its level ([tag], 1 to 6), its [attributes] and [id], its [title] as plain text, and
 * where it starts and ends in the page.
 */
data class BookHeading(val tag: Int, val attributes: String, val id: String, val title: String, val start: Int, val end: Int)

private val headingTag = JsRegex("""<h([1-6])\b([^>]*)>([\s\S]*?)<\/h\1>""", "g")
private val captionOpen = JsRegex("""<caption\b[^>]*>\s*$""")
private val idAttribute = JsRegex("""\bid="([^"]*)"""")

/** The page's headings, in order; a heading in a table's caption only labels that table, so it is none. */
fun headingsIn(html: String): List<BookHeading> = headingTag.findAll(html).mapNotNull { match ->
    val at = match.range.first
    if (captionOpen.test(html.substring(0, at).takeLast(60))) return@mapNotNull null
    val attributes = match.groupValues[2]
    BookHeading(
        match.groupValues[1].toInt(), attributes, idAttribute.find(attributes)?.groupValues?.get(1).orEmpty(),
        plainText(match.groupValues[3]), at, match.range.last + 1,
    )
}.toList()

/** The headings under [parent], up to the next heading of its level or above. */
fun headingsUnder(headings: List<BookHeading>, parent: BookHeading): List<BookHeading> =
    headings.filter { it.start > parent.start }.takeWhile { it.tag > parent.tag }

/** The page after [heading], up to the next heading that [endsIt] (by default, one of its level or above). */
fun bodyOf(html: String, headings: List<BookHeading>, heading: BookHeading, endsIt: (BookHeading) -> Boolean = { it.tag <= heading.tag }): String {
    val next = headings.firstOrNull { it.start > heading.start && endsIt(it) }
    return html.substring(heading.end, next?.start ?: html.length)
}

// A book can add its own styling to the class ("stat-block darklord-stat-block"). Older books mark a block with a
// background class instead (themed, "stat-block-background--space", or bare), or only a plain frame with a stat block
// title inside. The example that explains how to read a stat block is no creature.
private val statBlock =
    JsRegex("""<div class="(?:stat-block(?: (?!example-stat-block)[^"]*)?|[^"]*\bstat-block-background\b[^"]*|Basic-Text-Frame)"[^>]*>""", "g")
private val divTag = JsRegex("""<(\/?)div\b""", "g")

/** Each stat block's inside, the block closed by its own tag, found by depth since it holds other divs. */
fun statBlocksIn(html: String): List<String> = statBlock.findAll(html).mapNotNull { start ->
    val from = start.range.last + 1
    val rest = html.substring(from)
    var depth = 1
    var block = rest
    for (tag in divTag.findAll(rest)) {
        depth += if (tag.groupValues[1].isNotEmpty()) -1 else 1
        if (depth == 0) {
            block = rest.substring(0, tag.range.first)
            break
        }
    }
    block.takeIf { "\"Basic-Text-Frame\"" !in start.value || "Stat-Block-Title" in it }
}.toList()

private val fromCaster = JsRegex("""\b(?:your|spell|level|summoner)\b""", "i")
private val armorClassLine = JsRegex("""^(?:AC|Armor Class)\s""")
private val hitPointsLine = JsRegex("""^(?:HP|Hit Points)\s""")
private val attackWithoutBonus = JsRegex("""Attack(?: Roll)?:(?!\s*[+−–-]?\d)""")

/**
 * Whether a stat block's numbers come from whoever brings the creature, which makes it a companion: its armour class
 * or hit points, or an attack with no printed bonus, worded after the caster, the spell or its level.
 */
fun dependsOnCaster(lines: List<String>): Boolean {
    fun line(label: JsRegex) = lines.firstOrNull { label.test(it) }.orEmpty()
    return fromCaster.test(line(armorClassLine)) || fromCaster.test(line(hitPointsLine)) ||
        lines.any { attackWithoutBonus.test(it) && fromCaster.test(it) }
}

private val table = JsRegex("""<table\b[\s\S]*?<\/table>""", "g")
private val caption = JsRegex("""<caption\b[^>]*>([\s\S]*?)<\/caption>""")
private val row = JsRegex("""<tr\b[^>]*>([\s\S]*?)<\/tr>""", "g")
private val cell = JsRegex("""<t[dh]\b([^>]*)>([\s\S]*?)<\/t[dh]>""", "g")
private val colspan = JsRegex("""\bcolspan="(\d+)"""")
private val figure = JsRegex("""<figure\b[\s\S]*?<\/figure>""", "g")
private val textBlock = JsRegex("""<(h[1-6]|p|li|tr)\b[^>]*>([\s\S]*?)<\/\1>""", "g")

/** The page's tables, each as its HTML. */
fun tablesIn(html: String): List<String> = table.findAll(html).map { it.value }.toList()

/** A table's caption as plain text, or "". */
fun captionOf(table: String): String = plainText(caption.find(table)?.groupValues?.get(1).orEmpty())

/** Each row of [table] as the HTML of its cells, header and data cells alike, as some books mix them in a column. */
fun rowsOf(table: String): List<List<String>> =
    row.findAll(table).map { tr -> cell.findAll(tr.groupValues[1]).map { it.groupValues[2] }.toList() }.toList()

/**
 * Each row of [table] as the HTML of its cells, as [rowsOf] gives it, but a cell spanning columns followed by an empty
 * cell for each further column it spans, as a book's library writes it, so a label over several columns leaves the
 * row as wide as the rows under it.
 */
internal fun spannedRowsOf(table: String): List<List<String>> = row.findAll(table).map { tr ->
    cell.findAll(tr.groupValues[1]).flatMap { match ->
        val span = colspan.find(match.groupValues[1])?.groupValues?.get(1)?.toInt() ?: 1
        listOf(match.groupValues[2]) + List(maxOf(0, span - 1)) { "" }
    }.toList()
}.toList()

/** The printed text of part of a page, one line a block (a row's cells joined by `|`), art and its credits left out. */
fun blockText(html: String): String = textBlock.findAll(figure.replace(html, "")).map { block ->
    if (block.groupValues[1] == "tr") rowsOf(block.value).firstOrNull().orEmpty().joinToString(" | ") { plainText(it) } else plainText(block.groupValues[2])
}.filter { it.isNotEmpty() }.joinToString("\n")

// The six abilities as a book prints them, in the order the content lists their keys.
private val ABILITY_NAMES = listOf("Strength", "Dexterity", "Constitution", "Intelligence", "Wisdom", "Charisma")

/** Each ability's content key, by the name a book prints it under. */
internal val abilityByName = ABILITY_NAMES.zip(DndWords.abilities).toMap()
private val abilityName = JsRegex("Strength|Dexterity|Constitution|Intelligence|Wisdom|Charisma", "g")

/** The abilities [text] names, by their content keys (`str`, `dex`, …), in the order named. */
fun abilitiesIn(text: String): List<String> = abilityName.findAll(text).mapNotNull { abilityByName[it.value] }.toList()

/** The id among [knownIds] of something another plugin holds, by its kind's [prefix] and its [slug]. */
fun knownId(knownIds: List<String>, prefix: String, slug: String): String? = knownIds.firstOrNull { it.endsWith(":$prefix/$slug") }

private val notWord = JsRegex("[^A-Za-z0-9]+")

/** [text] as a camelCase name: its ASCII words, the first in lower case, each after it capitalized. */
fun camelCase(text: String): String = notWord.split(text).map { it.orEmpty() }.filter { it.isNotEmpty() }
    .mapIndexed { index, word -> if (index == 0) word.lowercase() else word.take(1).uppercase() + word.drop(1).lowercase() }
    .joinToString("")
