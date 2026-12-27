package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.page.JsRegex

private val header = JsRegex("""^(?:Level ([1-9]) ([A-Z][a-z]+)|([A-Z][a-z]+) Cantrip) \((.*)$""")
private val footer = JsRegex("""^(?:\d+|System Reference Document 5\.2)$""")
private val field = JsRegex("""^(Casting Time|Range|Components?|Duration):\s*(.*)$""")
private val lineBreak = JsRegex("""\r?\n""")
private val spaces = JsRegex("""\s+""", "g")
private val ritualWord = JsRegex("""\britual\b""", "i")
private val FIELDS = listOf("Casting Time", "Range", "Components", "Duration")

/**
 * A book's spell text cut into its spells, in reading order: each starts at a line giving its level and school
 * ("Level 3 Evocation (Wizard)", "Evocation Cantrip (…)"), named by the line before it, and runs to the line before the
 * next one's name. Blank lines and page footers (a page number, the SRD's title) are passed over. A header on the first
 * line names no spell and starts none.
 */
fun splitSpells(text: String): List<SpellSource> {
    val lines = lineBreak.split(text).map { it.orEmpty().trimmed() }.filter { it.isNotEmpty() && !footer.test(it) }
    val starts = lines.indices.filter { it > 0 && header.test(lines[it]) }
    return starts.mapIndexed { position, start ->
        val name = lines[start - 1]
        // The line before the next header is that spell's name, not this one's text.
        val end = starts.getOrNull(position + 1)?.let { it - 1 } ?: lines.size
        val body = lines.subList(start, maxOf(start, end))
        val (facts, problem) = parseEntry(name, body)
        SpellSource(name, slugOf(name), (listOf(name) + body).joinToString("\n"), facts, problem)
    }
}

// A spell's facts read from its header and lines, or why they cannot be.
private fun parseEntry(name: String, lines: List<String>): Pair<SpellFacts?, String?> {
    val match = header.find(lines.firstOrNull().orEmpty()) ?: return null to "unreadable header"
    val (level, levelSchool, cantripSchool, classStart) = match.groupValues.drop(1)
    val remaining = ArrayDeque(lines.drop(1))
    var classText = classStart
    while (")" !in classText && remaining.isNotEmpty()) classText = "$classText ${remaining.removeFirst()}"
    val classNames = classText.sliced(0, classText.indexOf(")")).split(",").map { it.trimmed() }.filter { it.isNotEmpty() }

    val fields = LinkedHashMap<String, String>()
    var current: String? = null
    val description = mutableListOf<String>()
    for (line in remaining) {
        val found = field.find(line)?.groupValues
        val label = found?.get(1)?.let { if (it == "Component") "Components" else it }
        if (found != null && label != null && label !in fields) {
            current = label
            fields[label] = found[2]
        } else if (current != null && current != "Duration") {
            // A field's value can wrap onto the next line, until the next field begins.
            fields[current] = "${fields[current]} $line"
        } else {
            current = null
            description += line
        }
    }

    FIELDS.firstOrNull { it !in fields }?.let { return null to "missing field: $it" }
    val text = spaces.replace(description.joinToString(" "), " ").trimmed()
    val duration = parseDuration(checkNotNull(fields["Duration"]), text) ?: return null to "duration can't be represented yet"
    val castingTime = checkNotNull(fields["Casting Time"]).trimmed()
    val facts = SpellFacts(
        name = name,
        level = level.toIntOrNull() ?: 0,
        school = levelSchool.ifEmpty { cantripSchool }.lowercase(),
        classNames = classNames,
        castingTime = castingTime,
        ritual = ritualWord.test(castingTime),
        range = checkNotNull(fields["Range"]).trimmed(),
        components = checkNotNull(fields["Components"]).trimmed(),
        duration = duration,
        description = text,
    )
    return facts to null
}
