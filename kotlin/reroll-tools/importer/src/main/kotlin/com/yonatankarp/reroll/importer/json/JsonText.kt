package com.yonatankarp.reroll.importer.json

import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.value.numberText

/**
 * [value] as JSON, each member of a sequence or a mapping on a line of its own, indented by two spaces a level; an
 * empty one is `[]` or `{}`. A number that is not finite is `null`.
 */
fun jsonText(value: Value): String = StringBuilder().also { it.write(value, "") }.toString()

/** [value] as JSON on one line, with no space between its parts. */
fun jsonLine(value: Value): String = StringBuilder().also { it.write(value, null) }.toString()

// [indent] is null where the value is written on one line.
private fun StringBuilder.write(value: Value, indent: String?) {
    when (value) {
        is Value.Text -> quoted(value.text)
        is Value.Number -> append(if (value.number.isFinite()) numberText(value.number) else "null")
        is Value.Flag -> append(value.flag)
        Value.Null -> append("null")
        is Value.Sequence -> members('[', ']', value.items, indent) { item, inner -> write(item, inner) }
        is Value.Mapping -> members('{', '}', value.entries, indent) { (name, item), inner ->
            quoted(name)
            append(if (inner == null) ":" else ": ")
            write(item, inner)
        }
    }
}

private fun <T> StringBuilder.members(open: Char, close: Char, members: List<T>, indent: String?, member: StringBuilder.(T, String?) -> Unit) {
    append(open)
    if (indent == null) {
        members.forEachIndexed { index, item ->
            if (index > 0) append(',')
            member(item, null)
        }
    } else if (members.isNotEmpty()) {
        val inner = "$indent  "
        members.forEachIndexed { index, item ->
            append(if (index == 0) "\n" else ",\n").append(inner)
            member(item, inner)
        }
        append('\n').append(indent)
    }
    append(close)
}

// A quoted string: the quote, the backslash and the controls escaped, the short forms where there are, and a
// surrogate with no partner as its code; everything else as it is.
internal fun StringBuilder.quoted(text: String) {
    append('"')
    text.forEachIndexed { index, char ->
        when {
            char == '"' -> append("\\\"")
            char == '\\' -> append("\\\\")
            char == '\b' -> append("\\b")
            char == '\u000C' -> append("\\f")
            char == '\n' -> append("\\n")
            char == '\r' -> append("\\r")
            char == '\t' -> append("\\t")
            char < ' ' || text.unpairedAt(index) -> append("\\u").append(char.code.toString(16).padStart(4, '0'))
            else -> append(char)
        }
    }
    append('"')
}

/** Whether the unit at [index] is a surrogate with no partner beside it. */
internal fun String.unpairedAt(index: Int): Boolean {
    val char = this[index]
    return when {
        char.isHighSurrogate() -> getOrNull(index + 1)?.isLowSurrogate() != true
        char.isLowSurrogate() -> getOrNull(index - 1)?.isHighSurrogate() != true
        else -> false
    }
}
