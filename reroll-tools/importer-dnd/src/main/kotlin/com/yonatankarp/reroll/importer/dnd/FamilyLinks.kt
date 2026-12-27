package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.page.JsRegex

/** A heading of a book's library: the section [file] it starts in, its [level] and [text], what the book prints under it, and the entity it names. */
class Placed(val file: String, val level: Int, val text: String, val body: String = "", val entity: String? = null)

/**
 * What the family links look up in the book: whether a monster's stat block prints in-lair numbers, a stat block by
 * its name, and the book's monsters and people, by id and name, for a lair named for someone.
 */
class Look(val inLair: (String) -> Boolean, val named: (String) -> String?, val people: List<Pair<String, String>>)

private val kindPart = JsRegex("^[^:]+:([^/]+)/")
private val apostrophes = JsRegex("['’]", "g")
private val notWord = JsRegex("[^a-z0-9]+", "g")
private val outerSpaces = JsRegex("""^\s+|\s+$""", "g")
private val allOf = JsRegex("""^(.+?)\s*\(all\)$""", "i")
private val namedLair = JsRegex("""^(.+?)['’]s\s+Lairs?$""", "i")

/** The kind an entity's id names (`monster` in `book:monster/name`), or "" where it names none. */
internal fun entityKind(id: String?): String = id?.let { kindPart.find(it)?.groupValues?.get(1) }.orEmpty()

private fun key(text: String): String = outerSpaces.replace(notWord.replace(apostrophes.replace(text.lowercase(), ""), " "), "")

/**
 * A monster family's members and a lair's owners, by the entity's id, for [book]'s own families and lairs: a family
 * holds the stat blocks below it that no nearer family holds, or else those its text lists by name ("Balor", "Dretches
 * (all)"); a lair named for someone ("Name's Lair") is theirs, a monster before a person, else a family's or a
 * monster's it sits under, else the stat blocks below it, narrowed to those that print in-lair numbers where any do.
 */
fun familyLinks(book: String, headings: List<Placed>, look: Look): LinkedHashMap<String, List<String>> {
    fun level(at: Int) = headings.getOrNull(at)?.level ?: 0
    fun entity(at: Int) = headings.getOrNull(at)?.entity
    fun below(at: Int): List<Int> = ((at + 1) until headings.size).takeWhile { level(it) > level(at) }
    fun parentOf(at: Int): Int = (at - 1 downTo 0).firstOrNull { level(it) < level(at) } ?: -1

    // The nearest heading above that is a family, so a family inside a family holds its own stat blocks.
    fun familyOf(at: Int): Int = generateSequence(parentOf(at).takeIf { it >= 0 }) { parentOf(it).takeIf { next -> next >= 0 } }
        .firstOrNull { entityKind(entity(it)) == "monster-family" } ?: -1
    fun ids(at: List<Int>, kinds: List<String>) = LinkedHashSet(at.mapNotNull(::entity).filter { entityKind(it) in kinds }).toList()

    val out = LinkedHashMap<String, List<String>>()
    headings.forEachIndexed { at, heading ->
        val id = heading.entity ?: return@forEachIndexed
        if (!id.startsWith("$book:")) return@forEachIndexed
        when (entityKind(id)) {
            "monster-family" -> {
                val held = ids(below(at).filter { familyOf(it) == at }, listOf("monster", "monster-family"))
                // A group with no stat blocks of its own lists them by name.
                val listed = heading.body.split("\n").map { outerSpaces.replace(it, "") }.mapNotNull { line ->
                    val all = allOf.find(line)?.groupValues?.get(1) ?: return@mapNotNull look.named(line)
                    headings.firstOrNull { entityKind(it.entity) == "monster-family" && key(it.text) == key(all) }?.entity
                }
                out[id] = held.ifEmpty { LinkedHashSet(listed).toList() }
            }
            "lair" -> {
                val owner = namedLair.find(heading.text)?.groupValues?.get(1)
                val named = if (owner == null) emptyList() else look.people.filter { (_, name) -> " ${key(name)} ".contains(" ${key(owner)} ") }
                val monsters = named.filter { entityKind(it.first) == "monster" }
                val parent = parentOf(at)
                val scope = if (entityKind(entity(parent)) in listOf("monster-family", "monster")) listOf(parent) + below(parent) else below(at)
                val pool = if (named.isNotEmpty()) monsters.ifEmpty { named }.map { it.first } else ids(scope, listOf("monster"))
                out[id] = pool.filter(look.inLair).ifEmpty { pool }
            }
        }
    }
    return out
}
