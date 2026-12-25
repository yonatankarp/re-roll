package com.yonatankarp.reroll.yaml.plugin

// An SPDX licence id or LicenseRef, with an optional trailing `+`: letters, digits, dots and dashes.
private val ID = Regex("[A-Za-z0-9][A-Za-z0-9.-]*\\+?")
private val OPERATORS = setOf("AND", "OR", "WITH")

/**
 * Whether [text] reads as an SPDX licence expression: ids joined by AND, OR or WITH, in balanced parentheses.
 * shortcut: checks the expression's shape, not that each id is on the SPDX licence list; check the list once the game
 * carries a copy of it.
 */
internal fun isSpdxExpression(text: String): Boolean {
    var depth = 0
    val tokens = text.replace("(", " ( ").replace(")", " ) ").split(Regex("\\s+")).filter { it.isNotEmpty() }
    var wantId = true
    for (token in tokens) {
        when {
            token == "(" -> if (wantId) depth++ else return false
            token == ")" -> if (!wantId && depth > 0) depth-- else return false
            wantId -> if (ID.matches(token) && token !in OPERATORS) wantId = false else return false
            token in OPERATORS -> wantId = true
            else -> return false
        }
    }
    return tokens.isNotEmpty() && !wantId && depth == 0
}
