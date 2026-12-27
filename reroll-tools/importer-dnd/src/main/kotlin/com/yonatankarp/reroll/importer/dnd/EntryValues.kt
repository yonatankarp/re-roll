package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// The parsers build an entry's values a piece at a time, a name given only where the book prints what it holds, and
// read their own pieces back: these keep that short.

/** A mapping of the entries given, an entry that is null left out. */
internal fun mapping(vararg entries: Pair<String, Value>?): Value.Mapping = Value.Mapping(entries.filterNotNull())

/** A sequence of [items]. */
internal fun sequence(vararg items: Value): Value.Sequence = Value.Sequence(items.toList())

internal val String.text: Value.Text get() = Value.Text(this)

internal val Int.number: Value.Number get() = Value.Number(toDouble())

internal val Double.number: Value.Number get() = Value.Number(this)

internal val Boolean.flag: Value.Flag get() = Value.Flag(this)

/** This mapping with [entries] after it: a name it holds keeps its place and takes the new value, a new one goes last. */
internal fun Value.Mapping.with(vararg entries: Pair<String, Value>?): Value.Mapping =
    Value.Mapping(this.entries + entries.filterNotNull())

/** The text under [name], or null where there is none or it is not text. */
internal fun Value.Mapping.textAt(name: String): String? = (this[name] as? Value.Text)?.text

/** The number under [name], or null where there is none or it is not a number. */
internal fun Value.Mapping.numberAt(name: String): Double? = (this[name] as? Value.Number)?.number

/** The items under [name], none where there is no sequence. */
internal fun Value.Mapping.itemsAt(name: String): List<Value> = (this[name] as? Value.Sequence)?.items.orEmpty()

/** Whether the value under [name] counts as set where an entry is read: present, and not false, zero, empty or null. */
internal fun Value.Mapping.isSet(name: String): Boolean = truthy(this[name])

/** Whether [value] counts as set: present, and not false, zero, empty or null. */
internal fun truthy(value: Value?): Boolean = when (value) {
    null, Value.Null -> false
    is Value.Flag -> value.flag
    is Value.Number -> value.number != 0.0 && !value.number.isNaN()
    is Value.Text -> value.text.isNotEmpty()
    is Value.Sequence, is Value.Mapping -> true
}

/** The kind an effect or a resolution names. */
internal val Value.kind: String? get() = (this as? Value.Mapping)?.textAt("kind")

private val outerSpace = JsRegex("""^\s+|\s+$""", "g")

/** This text without the white space at either end, as the book's own pages count white space. */
internal fun String.trimmed(): String = outerSpace.replace(this, "")

/** The text from [start] to [end], a negative index counted back from the end, as the parsers cut a line. */
internal fun String.sliced(start: Int, end: Int = length): String {
    fun at(index: Int) = if (index < 0) maxOf(0, length + index) else minOf(index, length)
    val from = at(start)
    return substring(from, maxOf(from, at(end)))
}

private val regexSpecial = JsRegex("""[.*+?^${'$'}{}()|\[\]\\/]""", "g")

/**
 * This text with the first place [search] stands replaced by [replacement], as a page's script replaces a text: its
 * `$&`, `` $` ``, `$'` and `$$` stand for the text found, the text before it, the text after it and a dollar sign.
 */
internal fun String.replacedOnce(search: String, replacement: String): String =
    JsRegex(regexSpecial.replace(search, "\\$&")).replace(this, replacement)
