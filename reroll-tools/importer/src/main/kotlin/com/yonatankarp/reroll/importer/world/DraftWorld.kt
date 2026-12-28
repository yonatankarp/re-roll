package com.yonatankarp.reroll.importer.world

import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.yaml.library.Verdict
import com.yonatankarp.reroll.yaml.library.WORLD_KINDS
import com.yonatankarp.reroll.yaml.library.slug
import java.text.Normalizer

/** A world entity's draft: its [file], `<folder>/<id's name>.yaml`, in the book's world plugin for lore, else its rules plugin, and its [entry]. */
data class WorldDraft(val file: String, val entry: WorldEntry)

/** A book's world drafts, and the keyed areas with no place above them, by heading id ([homeless]). */
data class WorldDrafts(val drafts: List<WorldDraft>, val homeless: List<String>)

// The world kinds' folders by id kind.
private val WORLD_FOLDERS = WORLD_KINDS.entries.associate { (folder, kind) -> kind to folder }

// A text kind's heading can wrap its name in a label saying its kind or its price, which the id and name leave out.
private val LABELS = listOf(
    JsRegex("""\s*\[[^\]]*\]$"""),
    JsRegex("""^(?:variant|option):\s*""", "i"),
    JsRegex("""\s*\((?:free|[\d,]+\s*[cesgp]p\b[^)]*)\)$""", "i"),
)
private val MARKS = JsRegex("""\p{M}""", "gu")
private val LAST_WORD = JsRegex("-[^-]*$")
private val KIND_OF_ID = JsRegex(":([^/]+)/")

/** Whether a world plugin's [folder] holds lore: every world kind but rulings, which stay in the book's rules plugin. */
fun isLore(folder: String): Boolean = folder in WORLD_KINDS && folder != "rulings"

private fun unlabelled(text: String): String = LABELS.fold(text) { name, label -> label.replace(name, "") }.ifEmpty { text }
private fun kindOf(id: String): String = KIND_OF_ID.find(id)?.groupValues?.get(1).orEmpty()
private fun tailOf(id: String): String = id.substring(id.indexOf('/') + 1)

/**
 * The world entities a [book] titled [source] should have, one for each heading of its [verdicts] (in reading order)
 * missing one of a world kind or of a system's text kinds ([more]: id kind to folder), or linked only to another
 * book's: named for its heading, its label left out for a text kind, its text what the book prints under it and its
 * parts', and linked to the place, pantheon or faction it sits in. Its file is never one of [taken]; lore goes in the
 * book's [world] plugin. An area with no place above it is left out, as homeless.
 */
fun draftWorld(
    book: String,
    source: Value,
    verdicts: List<Verdict>,
    taken: Set<String>,
    more: Map<String, String> = emptyMap(),
    world: String = book,
): WorldDrafts {
    val folders = WORLD_FOLDERS + more
    val used = taken.toMutableSet()
    val ids = verdicts.map { verdict ->
        (verdict as? Verdict.Linked)?.entities.orEmpty().filter { it.kind in folders }.map { it.id }
    }.toMutableList()
    fun level(at: Int) = verdicts.getOrNull(at)?.heading?.level ?: 0

    // The nearest heading above this one, at a shallower level, that is an entity of the kind.
    fun above(at: Int, kind: String): String? {
        var depth = level(at)
        var i = at - 1
        while (i >= 0 && depth > 1) {
            if (level(i) < depth) {
                depth = level(i)
                ids[i].firstOrNull { kindOf(it) == kind }?.let { return it }
            }
            i -= 1
        }
        return null
    }

    // Its own words, and those of the parts below it (Features, History), but not of entities below it.
    fun textOf(at: Int): String {
        val parts = mutableListOf(verdicts[at].heading.body)
        var skip = Int.MAX_VALUE
        var i = at + 1
        while (i < verdicts.size && level(i) > level(at)) {
            val verdict = verdicts[i]
            if (level(i) <= skip) {
                skip = Int.MAX_VALUE
                if (verdict !is Verdict.Structural) {
                    skip = level(i)
                } else {
                    parts += "${"#".repeat(verdict.heading.level)} ${verdict.heading.text}"
                    parts += verdict.heading.body
                }
            }
            i += 1
        }
        return parts.filter { it.isNotEmpty() }.joinToString("\n\n")
    }

    val drafts = mutableListOf<WorldDraft>()
    val homeless = mutableListOf<String>()
    verdicts.forEachIndexed { at, verdict ->
        val folder = folders[verdict.kind] ?: return@forEachIndexed
        val owner = if (isLore(folder)) world else book
        // Each book's lore is its own entity, even where another book's has the same name or is linked beside it.
        val elsewhere = verdict is Verdict.Linked && verdict.entities.none { it.kind == verdict.kind && it.id.startsWith("$owner:") }
        if (verdict !is Verdict.Missing && !elsewhere) return@forEachIndexed
        val heading = verdict.heading
        val kind = verdict.kind
        val place = above(at, "place")
        if (kind == "area" && place == null) {
            homeless += heading.id
            return@forEachIndexed
        }
        // An area's id starts with its place's, since many places have a "1. Entrance".
        val shown = if (kind in more) unlabelled(heading.text) else heading.text
        val full = slug(MARKS.replace(Normalizer.normalize(shown, Normalizer.Form.NFD), "")).ifEmpty { "untitled" }
        // A ruling's heading is a whole question, so its name stops at a word near 60 letters.
        val name = if (full.length > 60) LAST_WORD.replace(full.take(61), "") else full
        val base = if (kind == "area" && place != null) "${tailOf(place)}-$name" else name
        var tail = base
        var n = 2
        while ("$folder/$tail.yaml" in used) tail = "$base-${n++}"
        val file = "$folder/$tail.yaml"
        used += file
        val id = "$owner:$kind/$tail"
        ids[at] = listOf(id)
        drafts += WorldDraft(
            file,
            WorldEntry(
                id = id,
                name = shown,
                source = source,
                text = textOf(at),
                library = listOf(heading.id),
                place = place.takeIf { kind in PLACED },
                pantheon = if (kind == "deity") above(at, "pantheon") else null,
                faction = if (kind == "npc") above(at, "faction") else null,
            ),
        )
    }
    return WorldDrafts(drafts, homeless)
}

// The kinds that sit in a place.
private val PLACED = setOf("place", "area", "npc")
