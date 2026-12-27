package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.page.JsRegex

// The named entities a spell's text uses, by name.
private val ENTITIES = mapOf("amp" to "&", "apos" to "'", "gt" to ">", "lt" to "<", "nbsp" to " ", "quot" to "\"")

private val tag = JsRegex("<[^>]*>", "g")
private val lineBreak = JsRegex("""<br\b[^>]*>""", "gi")
private val decimalEntity = JsRegex("""&#(\d+);""", "g")
private val namedEntity = JsRegex("&([a-z]+);", "g")
private val spaces = JsRegex("""\s+""", "g")
private val outerSpaces = JsRegex("""^\s+|\s+$""", "g")
private val notSlug = JsRegex("[^a-z0-9]+", "g")
private val outerDashes = JsRegex("^-+|-+$", "g")
private val heading = JsRegex("""<h([1-6])\b[^>]*>([\s\S]*?)<\/h\1>""", "g")
private val textLine = JsRegex(
    """<(?:p|li|tr)\b[^>]*>([\s\S]*?)<\/(?:p|li|tr)>|(?:<\/(?:ul|ol|table)>|(?<=<\/p>))((?:[^<]|<\/?(?:a|b|em|i|strong)\b[^>]*>)+)""",
    "g",
)
private val cellEnd = JsRegex("""<\/t[dh]>""", "g")
private val statBlockOpening = JsRegex("""<div class="[^"]*stat-block[^"]*"[^>]*>\s*$""")
private val olderHeader = JsRegex("""^(?:(\d)(?:st|nd|rd|th)-level (\w+)|(\w+) cantrip)( \(ritual\))?$""", "i")
private val spellListClass = JsRegex("^(?:Artificer|Bard|Cleric|Druid|Paladin|Ranger|Sorcerer|Warlock|Wizard)$")
private val classSpells = JsRegex("""^(\w+) Spells$""")
private val link = JsRegex("""<a\b[^>]*>([\s\S]*?)<\/a>""", "g")
private val listLine = JsRegex("""<(p|li)\b[^>]*>([\s\S]*?)<\/\1>""", "g")
private val boldLabel = JsRegex("""^\s*<strong>[\s\S]*?<\/strong>""")
private val labelEnd = JsRegex("""^[\s:.]+""")
private val levelNote = JsRegex("""\s*\([^)]*\)""", "g")
private val spellListsTitle = JsRegex("^Spell Lists$", "i")
private val table = JsRegex("""<table\b[\s\S]*?<\/table>""", "g")
private val row = JsRegex("""<tr\b[^>]*>([\s\S]*?)<\/tr>""", "g")
private val cell = JsRegex("""<t[dh]\b[^>]*>([\s\S]*?)<\/t[dh]>""", "g")
private val listSeparator = JsRegex(""",\s*""")
private val spellBlock = JsRegex(
    """<div class="(?:spell-components|condensed-group)"[^>]*>\s*(?:<p\b(?:(?!<\/p>)[\s\S])*<\/p>\s*)?<p\b[^>]*>\s*<strong>Casting Time:""",
    "g",
)

/** The text of a piece of a page: a line break a space, its other tags taken out, its entities read, its spaces run together and trimmed. */
fun plainText(html: String): String {
    val decoded = namedEntity.replace(decimalEntity.replace(tag.replace(lineBreak.replace(html, " "), "")) { String(Character.toChars(it.groupValues[1].toInt())) }) {
        ENTITIES[it.groupValues[1]] ?: it.value
    }
    return outerSpaces.replace(spaces.replace(decoded, " "), "")
}

/** A spell's or a name's slug: lower case, each run of anything but ASCII letters and digits one dash, none at the ends. */
fun slugOf(name: String): String = outerDashes.replace(notSlug.replace(name.lowercase(), "-"), "")

/** Whether the heading at [start] titles a stat block, which sits inside the spell or feature that grants it. */
fun isStatBlockTitle(html: String, start: Int): Boolean = statBlockOpening.test(slice(html, maxOf(0, start - 300), start))

private class Heading(val start: Int, val end: Int, val level: Int, val name: String)

// The lines of a piece of a page: each paragraph, list item and table row, a row's cells kept apart by a space, and
// the words left loose right after a list, a table or a paragraph (links and emphasis among them), which a book prints
// as the paragraph closing a spell.
private fun linesOf(html: String): List<String> = textLine.findAll(html).mapNotNull { match ->
    if (match.groups[1] != null) plainText(cellEnd.replace(match.groupValues[1], "$& ")) else plainText(match.groupValues[2]).ifEmpty { null }
}.toList()

/**
 * A saved book page as the plain text spells are split from, from the page's spell blocks: each spell its name, then
 * its block's lines and the lines after it to the next heading as high (a stat block's title inside it is no such
 * heading), or to the end of the part of the page holding its block and the heading above its title, the end of the
 * chapter it is printed in. A block counts where its first lines hold a Casting Time: a Bastion facility's block is
 * styled as a spell's but holds none. A
 * 2014 book's spells, headed "3rd-level enchantment", follow, their classes gathered from the page's spell lists.
 */
fun spellTextFromHtml(html: String): String {
    val headings = heading.findAll(html).map { match ->
        Heading(match.range.first, match.range.last + 1, match.groupValues[1].toInt(), plainText(match.groupValues[2]))
    }.toList()
    val parts = PageParts(html)
    val blocks = spellBlock.findAll(html).mapNotNull { match ->
        val at = match.range.first
        val title = headings.lastOrNull { it.start < at } ?: return@mapNotNull null
        val next = headings.firstOrNull { it.start > at && it.level <= title.level && !isStatBlockTitle(html, it.start) }
        // A part holding only this spell's own heading and block is no chapter, so the one wide enough to hold the
        // heading above it is: a sibling spell's heading may sit in a column of its own.
        val earlier = headings.lastOrNull { it.start < title.start && it.level < title.level }?.start ?: 0
        val end = minOf(next?.start ?: html.length, parts.endAround(earlier, at))
        val close = minOf(html.indexOf("</div>", at), end)
        fun lines(from: Int, to: Int) = linesOf(slice(html, from, to))
        (listOf(title.name) + lines(title.end, close) + lines(close, end)).joinToString("\n")
    }.toList()
    return (blocks + olderSpellText(html, headings)).joinToString("\n")
}

private fun capitalized(word: String): String = word.take(1).uppercase() + word.drop(1).lowercase()

// 2014 books print "3rd-level enchantment" and keep each class's spell list in a section of its own. The classes from
// those lists go into the header as a newer book prints them, and the last line says where the spell came from.
private fun olderSpellText(html: String, headings: List<Heading>): List<String> {
    val onLists = LinkedHashMap<String, MutableList<String>>()
    headings.forEachIndexed { index, heading ->
        // Under a "Spell Lists" heading, a class's list can be headed by the class's name alone.
        val underLists = headings.take(index).lastOrNull { it.level < heading.level }?.name?.let(spellListsTitle::test) == true
        val className = classSpells.find(heading.name)?.groupValues?.get(1)
            ?: heading.name.takeIf { underLists && spellListClass.test(it) } ?: return@forEachIndexed
        val body = slice(html, heading.end, headings.getOrNull(index + 1)?.start)
        // A list in lines runs over the class's own subheadings (a level each) to the next heading as high as its own.
        val whole = slice(html, heading.end, headings.drop(index + 1).firstOrNull { it.level <= heading.level }?.start)
        val names = when {
            "compendium-spell-lists" in body -> link.findAll(body).map { plainText(it.groupValues[1]) }.toList()
            // A page made again from the library has no links: a class's list is one spell a line, under bold level labels.
            spellListClass.test(className) -> listLine.findAll(whole).flatMap { namesOnLine(it.groupValues[2]) }.toList()
            else -> emptyList()
        }
        for (name in names) onLists.getOrPut(slugOf(name)) { mutableListOf() } += className
    }
    // Tasha's lists its spells in one table instead, with a column of the classes that have each.
    for (found in table.findAll(html)) {
        val rows = row.findAll(found.value).map { tr -> cell.findAll(tr.groupValues[1]).map { plainText(it.groupValues[1]) }.toList() }.toList()
        val header = rows.firstOrNull().orEmpty()
        val spell = header.indexOf("Spell")
        val classes = header.indexOf("Class")
        if (spell < 0 || classes < 0) continue
        for (line in rows.drop(1)) {
            val slug = slugOf(line.getOrElse(spell) { "" })
            for (className in listSeparator.split(line.getOrElse(classes) { "" }).map { it.orEmpty() }) {
                if (spellListClass.test(className)) onLists.getOrPut(slug) { mutableListOf() } += className
            }
        }
    }
    return headings.flatMapIndexed { index, heading ->
        val next = headings.drop(index + 1).firstOrNull { it.level <= heading.level }
        val lines = linesOf(slice(html, heading.end, next?.start ?: html.length)).filter { it.isNotEmpty() }
        val casting = lines.getOrElse(1) { "" }
        // Checked against the text right under the heading, because a heading can also hold other spells under it.
        val direct = linesOf(slice(html, heading.end, headings.getOrNull(index + 1)?.start)).firstOrNull { it.isNotEmpty() }
        val header = olderHeader.find(direct.orEmpty())
        if (header == null || !casting.startsWith("Casting Time:")) return@flatMapIndexed emptyList()
        val (level, levelSchool, cantripSchool, ritual) = header.groupValues.drop(1)
        val lists = onLists[slugOf(heading.name)].orEmpty().joinToString(", ")
        listOf(
            (
                listOf(
                    heading.name,
                    if (level.isNotEmpty()) "Level $level ${capitalized(levelSchool)} ($lists)" else "${capitalized(cantripSchool)} Cantrip ($lists)",
                    if (ritual.isNotEmpty()) "$casting or Ritual" else casting,
                ) + lines.drop(2) + "2014 rules."
                ).joinToString("\n"),
        )
    }
}

// The spells a list's line names: a line that is only a bold level label names none, one led by such a label names those
// after it, and names on one line are parted by commas, each without a note such as "(4th level)" or "(school, ritual)",
// taken out first since its own comma parts no names.
private fun namesOnLine(line: String): List<String> {
    val label = boldLabel.find(line)
    val rest = labelEnd.replace(plainText(if (label == null) line else line.substring(label.range.last + 1)), "")
    return listSeparator.split(levelNote.replace(rest, "")).map { it.orEmpty().trimmed() }.filter { it.isNotEmpty() }
}

// [text] from [from] to [to] (the end where null) as JavaScript slices it: a negative place counts from the end, and
// both are kept within the text.
private fun slice(text: String, from: Int, to: Int?): String {
    fun place(at: Int) = if (at < 0) maxOf(0, text.length + at) else minOf(at, text.length)
    val start = place(from)
    val end = place(to ?: text.length)
    return if (start < end) text.substring(start, end) else ""
}
