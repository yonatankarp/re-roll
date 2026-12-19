package com.yonatankarp.reroll.importer.approve

import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.value.same

/** A merged entry: its [value], and the [conflicts], by path, where both the draft and a person changed a value. */
class EntryMerge(val value: Value?, val conflicts: List<String>)

/**
 * A re-imported entry merged three ways: the [base] is the draft the approved entry came from (null where there is
 * none), the [draft] the new one, and [current] what the book holds now, hand edits included. What the draft changed
 * since the base comes in, what a person changed stays, and where both changed the same value the person's stays and
 * its path (`.speed.walk`, `.actions[Bite]`, `.dice[1]`, or `.` for the whole) is a conflict. Mappings are merged name
 * by name; lists of named items by name, the nth of a name with the nth, a new item going after the one before it in
 * the draft; other lists of one length item by item, and the rest as sets.
 */
fun mergeEntry(base: Value?, draft: Value?, current: Value?): EntryMerge {
    val conflicts = mutableListOf<String>()
    return EntryMerge(merge(base, draft, current, "", conflicts), conflicts)
}

private fun merge(base: Value?, draft: Value?, current: Value?, path: String, conflicts: MutableList<String>): Value? {
    if (same(base, draft)) return current
    if (same(base, current)) return draft
    if (same(draft, current)) return current
    if (draft is Value.Mapping && current is Value.Mapping && (base is Value.Mapping || base == null)) {
        val from = base
        val names = LinkedHashSet(current.entries.map { it.first } + draft.entries.map { it.first })
        return Value.Mapping(
            names.mapNotNull { name -> merge(from?.get(name), draft[name], current[name], "$path.$name", conflicts)?.let { name to it } },
        )
    }
    if (base is Value.Sequence && draft is Value.Sequence && current is Value.Sequence) {
        return Value.Sequence(mergeList(base.items, draft.items, current.items, path, conflicts))
    }
    conflicts += path.ifEmpty { "." }
    return current
}

private fun nameOf(item: Value): String? = ((item as? Value.Mapping)?.get("name") as? Value.Text)?.text

private fun mergeList(base: List<Value>, draft: List<Value>, current: List<Value>, path: String, conflicts: MutableList<String>): List<Value> {
    // Actions, traits and the like are matched by name, the nth of a name with the nth.
    if ((base + draft + current).all { nameOf(it) != null }) return mergeNamed(base, draft, current, path, conflicts)
    if (base.size == draft.size && draft.size == current.size) {
        return current.mapIndexed { index, item ->
            checkNotNull(merge(base[index], draft[index], item, "$path[$index]", conflicts)) { "An item merged to nothing at $path[$index]" }
        }
    }
    // Otherwise a set, as passives: what the draft took away goes, what it added comes, the rest stays.
    val dropped = base.filter { item -> draft.none { same(item, it) } }
    val out = current.filter { item -> dropped.none { same(item, it) } }.toMutableList()
    for (item in draft) {
        if (base.any { same(item, it) }) continue
        if (out.none { same(item, it) }) out += item
    }
    return out
}

private fun mergeNamed(base: List<Value>, draft: List<Value>, current: List<Value>, path: String, conflicts: MutableList<String>): List<Value> {
    fun nth(list: List<Value>, name: String?, n: Int): Value? = list.filter { nameOf(it) == name }.getOrNull(n)
    val seen = mutableMapOf<String?, Int>()
    val out = mutableListOf<Value>()
    for (item in current) {
        val name = nameOf(item)
        val n = seen[name] ?: 0
        seen[name] = n + 1
        val was = nth(base, name, n)
        val now = nth(draft, name, n)
        if (was != null && now == null) {
            // The draft dropped it: gone if nobody had touched it, else kept as a conflict.
            if (same(was, item)) continue
            conflicts += "$path[$name]"
            out += item
            continue
        }
        out += if (was == null && now == null) {
            item
        } else {
            checkNotNull(merge(was, now, item, "$path[$name]", conflicts)) { "An item merged to nothing at $path[$name]" }
        }
    }
    // What the draft added goes after its predecessor in the draft, or at the end.
    val counts = mutableMapOf<String?, Int>()
    draft.forEachIndexed { index, item ->
        val name = nameOf(item)
        val n = counts[name] ?: 0
        counts[name] = n + 1
        if (nth(base, name, n) != null || nth(current, name, n) != null) return@forEachIndexed
        val before = draft.getOrNull(index - 1)
        val at = if (before == null) -1 else out.indexOfFirst { nameOf(it) == nameOf(before) }
        out.add(if (at < 0) out.size else at + 1, item)
    }
    return out
}
