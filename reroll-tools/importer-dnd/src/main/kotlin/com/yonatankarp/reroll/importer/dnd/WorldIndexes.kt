package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value

/** A section of a book that is one of the [SHOWN_KINDS]: its [heading] and the [kind] it is. */
internal data class ShownSection(val heading: String, val kind: String)

/** A book's `links.json`: for each section file, the sections its families, members, lairs and owners are in. */
internal fun linksJson(links: Map<String, List<LinkRef>>): String = jsonFile(
    "links",
    links.map { (file, refs) ->
        file to Value.Sequence(
            refs.map { ref ->
                Value.Mapping(
                    listOfNotNull(ref.book?.let { "book" to Value.Text(it) }) + listOf(
                        "file" to Value.Text(ref.file),
                        "heading" to Value.Text(ref.heading),
                        "rel" to Value.Text(ref.rel.name.lowercase()),
                    ),
                )
            },
        )
    },
)

/** A book's `kinds.json`: for each section file, its sections of the environment's, downtime's and options' kinds. */
internal fun kindsJson(kinds: Map<String, List<ShownSection>>): String = jsonFile(
    "kinds",
    kinds.map { (file, sections) ->
        file to Value.Sequence(sections.map { Value.Mapping(listOf("heading" to Value.Text(it.heading), "kind" to Value.Text(it.kind))) })
    },
)

// A JSON file of one [name]'s entries, two spaces deep and ending with a line break.
private fun jsonFile(name: String, entries: List<Pair<String, Value>>): String =
    jsonText(Value.Mapping(listOf(name to Value.Mapping(entries)))) + "\n"
