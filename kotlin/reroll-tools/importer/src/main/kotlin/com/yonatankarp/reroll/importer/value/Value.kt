package com.yonatankarp.reroll.importer.value

/**
 * A value the importer writes to a file: text, a number, a flag, null, a sequence or a mapping, nested as the file
 * holds them. A [Sequence] or a [Mapping] is one value however often it is placed: the YAML writer prints it in full
 * where it is first met and refers back to it after, so two placed alike but made apart are two values.
 */
sealed interface Value {
    data class Text(val text: String) : Value

    data class Number(val number: Double) : Value

    data class Flag(val flag: Boolean) : Value

    data object Null : Value

    class Sequence(items: List<Value>) : Value {
        val items: List<Value> = items.toList()
    }

    /**
     * Named values, each name once (a name given again keeps its first place and takes the later value), listed with
     * the names that are array indexes first, in number order, then the rest in the order given.
     */
    class Mapping(entries: List<Pair<String, Value>>) : Value {
        val entries: List<Pair<String, Value>> = LinkedHashMap<String, Value>().apply { entries.forEach { (name, value) -> put(name, value) } }
            .toList().let { all -> all.filter { it.first.isIndex() }.sortedBy { it.first.toLong() } + all.filterNot { it.first.isIndex() } }

        /** The value under [name], or null where the mapping has none. */
        operator fun get(name: String): Value? = entries.firstOrNull { it.first == name }?.second
    }
}

// A name that is an array index: 0, or digits not starting with 0, under 2^32 - 1.
private fun String.isIndex(): Boolean =
    (this == "0" || (isNotEmpty() && this[0] in '1'..'9' && all { it in '0'..'9' })) && length <= 10 && toLong() < 4294967295L
