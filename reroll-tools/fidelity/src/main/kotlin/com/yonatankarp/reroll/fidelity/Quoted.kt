package com.yonatankarp.reroll.fidelity

/**
 * [text] as a JSON string: the quote, the backslash and the controls escaped, the short forms where there are, and a
 * surrogate with no partner as its code; everything else as it is.
 */
fun quoted(text: String): String = buildString {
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

// Whether the unit at [index] is a surrogate with no partner beside it.
private fun String.unpairedAt(index: Int): Boolean {
    val char = this[index]
    return when {
        char.isHighSurrogate() -> getOrNull(index + 1)?.isLowSurrogate() != true
        char.isLowSurrogate() -> getOrNull(index - 1)?.isHighSurrogate() != true
        else -> false
    }
}
