package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.draft.ParsedEntry
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// A book's traps and hazards: a heading whose first line names the danger and the levels it is for.

private val range = JsRegex("""(\d+)\s*[–-]\s*(\d+)""", "g")
private val number = JsRegex("""\d+""")
private val dcColumn = JsRegex("""\bDC\b""")
private val damageColumn = JsRegex("damage", "i")

// The level bands [text] prints: each range, or else its one number.
private fun bands(text: String): List<Value.Mapping> {
    val ranges = range.findAll(text).map { mapping("min" to jsNumber(it.groupValues[1]).number, "max" to jsNumber(it.groupValues[2]).number) }.toList()
    if (ranges.isNotEmpty()) return ranges
    val single = number.find(text)?.value ?: return emptyList()
    return listOf(mapping("min" to jsNumber(single).number, "max" to jsNumber(single).number))
}

private fun parseDangers(html: String, pluginId: String, noun: String): List<ParsedEntry> {
    val headings = headingsIn(html)
    val slug = uniqueSlugs()
    val first = JsRegex("""^(Nuisance|Deadly) $noun \((.*?)\)""", "i")
    val every = JsRegex("""\b(Nuisance|Deadly) $noun \((.*?)\)""", "gi")
    return headings.mapNotNull { heading ->
        val body = bodyOf(html, headings, heading)
        // The scaling table becomes rows of its own; any other table, as a d20 table of effects, stays in the text.
        val withoutTables = tableTag.replace(body) { if (cellsOf(it.value).firstOrNull()?.firstOrNull() == "Levels") "" else it.value }
        val all = blockText(withoutTables).split("\n")
        val label = all[0]
        val lines = all.drop(1)
        val head = first.find(label)
        // "Deadly Trap (Levels 11–16) or Nuisance Trap (Levels 17–20)" is one band of each.
        val pairs = every.findAll(label).toList()
        val levels = if (pairs.size > 1) {
            pairs.flatMap { pair -> bands(pair.groupValues[2]).map { it.with("severity" to pair.groupValues[1].lowercase().text) } }
        } else {
            bands(head?.groups?.get(2).orEmpty())
        }
        if (head == null || levels.isEmpty() || lines.isEmpty()) return@mapNotNull null
        val scaling = tablesIn(body).flatMap { table ->
            val rows = cellsOf(table)
            val header = rows.firstOrNull().orEmpty()
            if (header.firstOrNull() != "Levels") return@flatMap emptyList()
            val dcAt = header.indexOfFirst { dcColumn.test(it) }
            val damageAt = header.indexOfFirst { damageColumn.test(it) }
            rows.drop(1).mapNotNull { row ->
                val band = bands(row.firstOrNull().orEmpty()).firstOrNull() ?: return@mapNotNull null
                val printedDc = if (dcAt < 0) null else number.find(row.getOrNull(dcAt).orEmpty())?.value
                val damage = if (damageAt < 0) null else row.getOrNull(damageAt)
                mapping(
                    "levels" to band,
                    printedDc?.let { "dc" to jsNumber(it).number },
                    damage?.takeIf { it.isNotEmpty() }?.let { "damage" to it.text },
                    "values" to Value.Mapping(header.drop(1).mapIndexed { index, name -> name to row.getOrNull(index + 1).orEmpty().text }),
                )
            }
        }
        val id = slug(heading.title)
        val trigger = labelled(lines, "Trigger")
        val duration = labelled(lines, "Duration")
        parsed(
            id,
            mapping(
                "id" to "$pluginId:${noun.lowercase()}/$id".text,
                "name" to heading.title.text,
                "severity" to head.groupValues[1].lowercase().text,
                "levels" to Value.Sequence(levels),
                trigger?.takeIf { it.isNotEmpty() }?.let { "trigger" to it.text },
                duration?.takeIf { it.isNotEmpty() }?.let { "duration" to it.text },
                "scaling" to Value.Sequence(scaling),
                "dcs" to Value.Sequence(dcsIn(lines).map { it.number }),
                "text" to lines.joinToString("\n").text,
            ),
        )
    }
}

/** The page's traps, each under a heading its first line names a Nuisance or Deadly Trap with its levels, ids under [pluginId]. */
fun parseTrapsFromHtml(html: String, pluginId: String): List<ParsedEntry> = parseDangers(html, pluginId, "Trap")

/** The page's hazards, read as its traps are, ids under [pluginId]. */
fun parseHazardsFromHtml(html: String, pluginId: String): List<ParsedEntry> = parseDangers(html, pluginId, "Hazard")
