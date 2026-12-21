package com.yonatankarp.reroll.yaml.adventure

// Every character a text's words may be parted by, run together into one space before a text is hashed: the
// ASCII spaces and breaks, the no-break and other Unicode spaces, the line and paragraph separators and the byte
// order mark.
private val SPACES = Regex("[\\t\\n\\u000B\\f\\r \\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000\\uFEFF]+")

/**
 * The name a recorded reading of [text] is kept under: a 53-bit hash (cyrb53) of the text with its spaces run
 * together and none at either end, in lower-case hexadecimal, so a text changed is a new recording and an unchanged
 * one is found by its text alone.
 */
internal fun textHash(text: String): String {
    val input = text.replace(SPACES, " ").trim(' ')
    var h1 = 0xDEADBEEF.toInt()
    var h2 = 0x41C6CE57
    for (unit in input) {
        h1 = (h1 xor unit.code) * 2654435761L.toInt()
        h2 = (h2 xor unit.code) * 1597334677
    }
    h1 = (h1 xor (h1 ushr 16)) * 2246822507L.toInt()
    h1 = h1 xor (h2 xor (h2 ushr 13)) * 3266489909L.toInt()
    h2 = (h2 xor (h2 ushr 16)) * 2246822507L.toInt()
    h2 = h2 xor (h1 xor (h1 ushr 13)) * 3266489909L.toInt()
    return (((h2 and 0x1FFFFF).toLong() shl 32) + (h1.toLong() and 0xFFFFFFFFL)).toString(16)
}
