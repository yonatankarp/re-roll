package com.yonatankarp.reroll.importer.dnd

/** What a linked section is to the one it is linked from. */
enum class Rel { Family, Member, Lair, Owner }

/** A link from a section to another: in [book] where another book's, else this book's, its [file] and [heading], and what it is. */
data class LinkRef(val book: String?, val file: String, val heading: String, val rel: Rel)

/** Another book's section an entity is in. */
data class Elsewhere(val book: String, val file: String, val heading: String)

/**
 * For each section file, the sections its family, members, lair or owners are in, both ways; a family or a stat block
 * in another book ([elsewhere]) linked one way, from this book's section. Each link once by its book, file and kind.
 */
fun linksIndex(headings: List<Placed>, links: Map<String, List<String>>, elsewhere: (String) -> Elsewhere? = { null }): LinkedHashMap<String, MutableList<LinkRef>> {
    val index = LinkedHashMap<String, MutableList<LinkRef>>()
    fun add(file: String, ref: LinkRef) {
        val refs = index.getOrPut(file) { mutableListOf() }
        if (refs.none { it.book == ref.book && it.file == ref.file && it.rel == ref.rel }) refs += ref
    }

    // The first heading told as it after [from], as a book may name a stat block in an example before it, else the first
    // told as it anywhere, else one that states it beside what it is told as.
    fun find(id: String, from: Int = 0): Int {
        fun first(names: (Placed) -> Boolean) =
            headings.indices.firstOrNull { it >= from && names(headings[it]) } ?: headings.indexOfFirst(names).takeIf { it >= 0 }
        return first { it.entities.firstOrNull() == id } ?: first { id in it.entities } ?: -1
    }
    for ((id, others) in links) {
        val at = find(id)
        val home = headings.getOrNull(at)
        val lair = entityKind(id) == "lair"
        if (home == null) {
            val away = elsewhere(id) ?: continue
            for (other in others) {
                val there = headings.getOrNull(find(other)) ?: continue
                add(there.file, LinkRef(away.book, away.file, away.heading, if (lair) Rel.Lair else Rel.Family))
            }
            continue
        }
        for (other in others) {
            val there = headings.getOrNull(find(other, at))
            val away = if (there == null) elsewhere(other) else null
            if (away != null) add(home.file, LinkRef(away.book, away.file, away.heading, if (lair) Rel.Owner else Rel.Member))
            if (there == null || there.file == home.file) continue
            add(home.file, LinkRef(null, there.file, there.text, if (lair) Rel.Owner else Rel.Member))
            add(there.file, LinkRef(null, home.file, home.text, if (lair) Rel.Lair else Rel.Family))
        }
    }
    return index
}
