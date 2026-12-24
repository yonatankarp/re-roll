package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.draft.ParsedEntry
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// A book's Bastion facilities and events.

private val specialFacilities = JsRegex("^Special Facilities$")
private val digits = JsRegex("""^\d+$""")
private val noPrerequisite = JsRegex("^(?:None|—|)$")
private val noneLabelled = JsRegex("^(?:None|—)$")
private val facilityLevel = JsRegex("""^Level (\d+) Bastion Facility$""")

/**
 * A Bastion chapter's facilities and events, each id under [pluginId]: a facility under its own heading with its facts
 * from the chapter's table, one printed on its own with its facts in its first lines, and each event described.
 */
fun parseBastionsFromHtml(html: String, pluginId: String): List<ParsedEntry> {
    val headings = headingsIn(html)
    val facts = tablesIn(html).filter { specialFacilities.test(captionOf(it)) }.flatMap { table ->
        val all = cellsOf(table)
        val header = all.firstOrNull().orEmpty()
        fun at(row: List<String>, name: String) = row.getOrNull(header.indexOf(name)).orEmpty()
        all.drop(1).map { row ->
            slugOf(at(row, "Special Facility")) to listOfNotNull(
                at(row, "Level").takeIf { digits.test(it) }?.let { "level" to jsNumber(it).number },
                at(row, "Prerequisite").takeUnless { noPrerequisite.test(it) }?.let { "prerequisite" to it.text },
                at(row, "Order").takeIf { it.isNotEmpty() }?.let { "order" to it.text },
            )
        }
    }.toMap()
    val chapters = headings.filter { it.tag == 1 && "Bastion" in it.title }.flatMap { headingsUnder(headings, it) }
    fun entry(heading: BookHeading, type: String): ParsedEntry {
        val id = slugOf(heading.title)
        val own = if (type == "facility") facts[id].orEmpty() else emptyList()
        return parsed(
            id,
            Value.Mapping(
                listOf("id" to "$pluginId:bastion/$id".text, "name" to heading.title.text, "type" to type.text) + own +
                    ("text" to blockText(bodyOf(html, headings, heading)).text),
            ),
        )
    }
    val listed = chapters.filter { it.tag == 3 && slugOf(it.title) in facts }
    // A book can also print a facility on its own, as a faction's, with its facts as the first lines under its name.
    val alone = headings.mapNotNull { heading ->
        if (heading in listed) return@mapNotNull null
        val lines = blockText(bodyOf(html, headings, heading)).split("\n")
        val level = facilityLevel.find(lines[0])?.groupValues?.get(1) ?: return@mapNotNull null
        val prerequisite = labelled(lines, "Prerequisite")
        val order = labelled(lines, "Order")
        val id = slugOf(heading.title)
        parsed(
            id,
            mapping(
                "id" to "$pluginId:bastion/$id".text,
                "name" to heading.title.text,
                "type" to "facility".text,
                "level" to jsNumber(level).number,
                prerequisite?.takeIf { it.isNotEmpty() && !noneLabelled.test(it) }?.let { "prerequisite" to it.text },
                order?.takeIf { it.isNotEmpty() }?.let { "order" to it.text },
                "text" to lines.joinToString("\n").text,
            ),
        )
    }
    val events = headings.filter { it.title == "Event Descriptions" }.flatMap { headingsUnder(headings, it) }
        .filter { it.tag == 4 }.map { entry(it, "event") }
    return listed.map { entry(it, "facility") } + alone + events
}
