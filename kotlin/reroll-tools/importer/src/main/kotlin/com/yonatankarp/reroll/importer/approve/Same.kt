package com.yonatankarp.reroll.importer.approve

import com.yonatankarp.reroll.importer.value.Value

/**
 * Whether [a] and [b] hold the same: both absent, equal text, flags or nulls, numbers equal as numbers (zero and
 * negative zero alike, a number that is not one equal to nothing), sequences the same item by item, and mappings with
 * the same names each holding the same, whatever their order.
 */
fun same(a: Value?, b: Value?): Boolean = when (a) {
    null -> b == null
    is Value.Text, is Value.Flag, Value.Null -> a == b
    is Value.Number -> b is Value.Number && a.number == b.number
    is Value.Sequence -> b is Value.Sequence && a.items.size == b.items.size && a.items.indices.all { same(a.items[it], b.items[it]) }
    is Value.Mapping -> b is Value.Mapping && a.entries.size == b.entries.size &&
        a.entries.all { (name, value) -> b.entries.any { it.first == name } && same(value, b[name]) }
}

/** The value under [name], or null when the mapping has none. */
internal operator fun Value.Mapping.get(name: String): Value? = entries.firstOrNull { it.first == name }?.second
