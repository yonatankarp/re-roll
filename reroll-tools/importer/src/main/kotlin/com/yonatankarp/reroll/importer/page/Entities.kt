package com.yonatankarp.reroll.importer.page

// The named entities a saved page uses, by name in lower case.
private val NAMED = mapOf(
    "amp" to "&",
    "lt" to "<",
    "gt" to ">",
    "quot" to "\"",
    "apos" to "'",
    "nbsp" to "\u00A0",
    "rsquo" to "\u2019",
    "lsquo" to "\u2018",
    "rdquo" to "\u201D",
    "ldquo" to "\u201C",
    "ndash" to "\u2013",
    "mdash" to "\u2014",
    "hellip" to "\u2026",
    "times" to "\u00D7",
    "minus" to "\u2212",
)

private val entity = JsRegex("""&(#x[0-9a-f]+|#\d+|[a-z]+);""", "gi")

/**
 * [text] with its character references read: a number in decimal or hexadecimal that names a character, and the named
 * entities a saved page uses, in any case. A reference that names no character, or a name not among those, stays as
 * written.
 */
fun decodeEntities(text: String): String = entity.replace(text) { match ->
    val body = match.groupValues[1]
    if (body.startsWith("#")) {
        val hex = body.getOrNull(1)?.lowercaseChar() == 'x'
        val code = (if (hex) body.drop(2).toBigInteger(16) else body.drop(1).toBigInteger())
        if (code > java.math.BigInteger.ZERO && code < 0x110000.toBigInteger()) String(Character.toChars(code.toInt())) else match.value
    } else {
        NAMED[body.lowercase()] ?: match.value
    }
}
