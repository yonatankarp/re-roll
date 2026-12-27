package com.yonatankarp.reroll.importer.rulings

import com.yonatankarp.reroll.application.port.input.library.RulingRef
import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.yaml.library.Verdict

/** A ruling of a ruling book's [plugin]: the library headings it is printed under ([library]), and what it rules on ([about]). */
data class Ruling(val plugin: String, val library: List<String>, val about: List<String>)

/**
 * For each ruling book, the sections (`<book>/<file>`) its [rulings] rule on, in order, and those rulings in reading
 * order of every book's [verdicts]. A section describes every entity its heading is linked to and, for a copy of an
 * entity, such as the SRD's, the entities [same] gives for it too.
 */
fun rulingIndex(
    rulings: List<Ruling>,
    verdicts: List<Verdict>,
    same: (String) -> List<String> = { emptyList() },
): Map<String, Map<String, List<RulingRef>>> {
    val headings = verdicts.associate { it.heading.id to it.heading }
    val sections = mutableMapOf<String, MutableSet<String>>()
    // Not beside a ruling book's own headings, which group the rulings already.
    val own = rulings.map { it.plugin }.toSet()
    for (verdict in verdicts.filterIsInstance<Verdict.Linked>()) {
        val heading = verdict.heading
        if (heading.book in own) continue
        for (id in verdict.entities.flatMap { listOf(it.id) + same(it.id) }) {
            sections.getOrPut(id) { linkedSetOf() } += "${heading.book}/${heading.file}"
        }
    }
    // In reading order, so the index reads the same however the rulings were found.
    val order = verdicts.withIndex().associate { (at, item) -> item.heading.id to at }
    val out = linkedMapOf<String, MutableMap<String, MutableList<RulingRef>>>()
    for (ruling in rulings.sortedBy { it.library.firstOrNull()?.let(order::get) ?: Int.MAX_VALUE }) {
        val self = ruling.library.firstOrNull()?.let(headings::get) ?: continue
        val ref = RulingRef(self.book, self.file, self.text)
        val book = out.getOrPut(ruling.plugin) { linkedMapOf() }
        for (key in ruling.about.flatMapTo(linkedSetOf()) { sections[it].orEmpty() }) book.getOrPut(key) { mutableListOf() } += ref
    }
    // shortcut: code-unit order is the books' locale order only for lower-case ASCII section keys, which the library's
    // book ids and file names are; compare with a collator when a key may hold capitals or other letters.
    return out.mapValues { (_, book) -> book.toSortedMap().toMap() }
}

/** A ruling book's [sections] as its `rulings.json` holds them. */
fun rulingsJson(sections: Map<String, List<RulingRef>>): String = jsonText(
    Value.Mapping(
        listOf(
            "rulings" to Value.Mapping(
                sections.map { (section, refs) ->
                    section to Value.Sequence(
                        refs.map { Value.Mapping(listOf("book" to Value.Text(it.book), "file" to Value.Text(it.file), "heading" to Value.Text(it.heading))) },
                    )
                },
            ),
        ),
    ),
) + "\n"
