package com.yonatankarp.reroll.importer.library

import com.yonatankarp.reroll.yaml.library.Heading
import com.yonatankarp.reroll.yaml.library.SectionIds
import kotlin.math.abs

/**
 * The record of section ids a save writes ([ids]); the old ids it matched to no heading ([unmatched]), which get no
 * alias; and the old ids a heading still has though their own heading moved on ([reused]), which now read another.
 */
class SectionRecord(val ids: SectionIds, val unmatched: List<String>, val reused: List<String>)

/**
 * The record of a library's section ids after a save: the ids of its [after] headings, and an alias for every id of
 * its [before] headings, or that its [earlier] record's aliases led from, that no heading has now, to the heading it
 * became. An alias a file's alias already gives, by the same anchor, is left out. An old heading matched to none is
 * told in [SectionRecord.unmatched] and gets no alias, so a link to it is refused rather than sent to a guess.
 */
fun sectionIds(before: List<Heading>, earlier: SectionIds?, after: List<Heading>): SectionRecord {
    val old = before.map { it.id.substringAfter('/') }
    val now = after.map { it.id.substringAfter('/') }
    val present = now.toSet()
    val match = matchOf(before, after)
    // Each old id's heading now: itself while a heading has it, else its match, else none.
    val place = mutableMapOf<String, String>()
    old.forEachIndexed { at, id -> (if (id in present) id else match[at]?.let(now::get))?.let { place[id] = it } }
    val moved = sortedMapOf<String, String>()
    val lost = sortedSetOf<String>()
    old.filter { it !in present }.forEach { id -> place[id]?.let { moved[id] = it } ?: lost.add(id) }
    // The earlier aliases, those a file's alias gave by its anchor written out, each led on to where its heading is now.
    earlier?.aliases?.forEach { (from, to) ->
        val implied = if ('#' in from) emptyList() else old.filter { it.startsWith("$to#") }.map { "$from#${it.substringAfter('#')}" }
        (listOf(from) + implied).filter { it !in present && it !in moved }.forEach { id ->
            earlier.resolve(id)?.let(place::get)?.let { moved[id] = it } ?: lost.add(id)
        }
    }
    val aliases = moved.filter { (from, to) ->
        val file = moved[from.substringBefore('#')]
        '#' !in from || file == null || "$file#${from.substringAfter('#')}" != to
    }
    val reused = old.filterIndexed { at, id -> id in present && match[at]?.let(now::get).let { it != null && it != id } }
    return SectionRecord(SectionIds(now, aliases), lost.toList(), reused)
}

// For each [before] heading, the [after] heading it became, or null: the longest run of headings kept in order with the
// same name, anchor and text, then by name and anchor, by text, and by the words of the name, the nearest number first.
private fun matchOf(before: List<Heading>, after: List<Heading>): List<Int?> {
    val oldKeys = before.map(::keyOf)
    val newKeys = after.map(::keyOf)
    val match = arrayOfNulls<Int>(before.size)
    val used = mutableSetOf<Int>()
    val codes = mutableMapOf<Pair<String, String>, Int>()
    fun coded(headings: List<Heading>, keys: List<String>) = headings.mapIndexed { at, it -> codes.getOrPut(keys[at] to it.body) { codes.size } }
    for ((x, y) in longestCommon(coded(before, oldKeys), coded(after, newKeys))) {
        match[x] = y
        used += y
    }
    fun nearest(at: Int, candidates: List<Int>): Int? =
        candidates.minWithOrNull(compareBy<Int> { abs(numberOf(after[it]) - numberOf(before[at])) }.thenBy { it })
    for (x in before.indices) {
        if (match[x] != null) continue
        val named = after.indices.filter { newKeys[it] == oldKeys[x] }
        // Of one name, the same text first: a second copy a save dropped goes to the copy kept, however far it moved.
        val found = nearest(x, named.filter { after[it].body == before[x].body }.ifEmpty { named.filter { it !in used } }.ifEmpty { named })
            ?: nearest(x, after.indices.filter { before[x].body.isNotEmpty() && after[it].body == before[x].body })
            ?: alike(x, oldKeys, newKeys, used, ::nearest)
        if (found != null) used += found
        match[x] = found
    }
    return match.toList()
}

// The free [after] heading whose name and anchor share the most words with the [x]th old one's, nearest first, or null.
private fun alike(x: Int, oldKeys: List<String>, newKeys: List<String>, used: Set<Int>, nearest: (Int, List<Int>) -> Int?): Int? {
    fun words(key: String) = key.split('-', '#').filter { it.isNotEmpty() }.toSet()
    val mine = words(oldKeys[x])
    val scores = newKeys.indices.filter { it !in used }.associateWith { y ->
        val theirs = words(newKeys[y])
        (mine intersect theirs).size.toDouble() / (mine union theirs).size.coerceAtLeast(1)
    }
    val best = scores.values.maxOrNull()?.takeIf { it > 0 } ?: return null
    return nearest(x, scores.filterValues { it == best }.keys.toList())
}

// The pairs of positions of one longest common subsequence of [a] and [b], in order.
private fun longestCommon(a: List<Int>, b: List<Int>): List<Pair<Int, Int>> {
    val width = b.size + 1
    val lengths = IntArray((a.size + 1) * width)
    for (x in a.indices.reversed()) {
        for (y in b.indices.reversed()) {
            lengths[x * width + y] = if (a[x] == b[y]) lengths[(x + 1) * width + y + 1] + 1 else maxOf(lengths[(x + 1) * width + y], lengths[x * width + y + 1])
        }
    }
    val pairs = mutableListOf<Pair<Int, Int>>()
    var x = 0
    var y = 0
    while (x < a.size && y < b.size) {
        when {
            a[x] == b[y] -> pairs += (x++ to y++)
            lengths[(x + 1) * width + y] >= lengths[x * width + y + 1] -> x++
            else -> y++
        }
    }
    return pairs
}

// A heading's id without its book and its file's number: the name of its file, and its anchor.
private fun keyOf(heading: Heading): String = heading.id.substringAfter('/').replaceFirst(NUMBER, "")

private val NUMBER = Regex("^\\d+-")

private fun numberOf(heading: Heading): Int = heading.file.take(4).toIntOrNull() ?: 0
