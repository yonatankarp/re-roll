package com.yonatankarp.reroll.yaml.plugin

// An SPDX licence id with an optional trailing `+`, or a LicenseRef, named from another document by a DocumentRef or
// not: letters, digits, dots and dashes.
private val ID = Regex("DocumentRef-[A-Za-z0-9.-]+:LicenseRef-[A-Za-z0-9.-]+|[A-Za-z0-9][A-Za-z0-9.-]*\\+?")

// The id of an exception to a licence, which WITH names: letters, digits, dots and dashes.
private val EXCEPTION = Regex("[A-Za-z0-9][A-Za-z0-9.-]*")
private val OPERATORS = setOf("AND", "OR", "WITH")

// What the next token of an expression may be: a licence or an opening parenthesis, an exception after WITH, any
// operator or a closing parenthesis after a licence's id, or only AND, OR or a closing parenthesis after an exception
// or a closing parenthesis, since WITH follows a licence's id alone.
private enum class Wanted { Licence, Exception, AfterId, AfterTerm }

/**
 * Whether [text] reads as an SPDX licence expression: ids joined by AND or OR, in balanced parentheses, an id followed
 * by WITH and the single id of its exception.
 * shortcut: checks the expression's shape, not that each id is on the SPDX licence or exception list; check the lists
 * once the game carries a copy of them.
 */
internal fun isSpdxExpression(text: String): Boolean {
    var depth = 0
    val tokens = text.replace("(", " ( ").replace(")", " ) ").split(Regex("\\s+")).filter { it.isNotEmpty() }
    var wanted = Wanted.Licence
    for (token in tokens) {
        wanted = when (wanted) {
            Wanted.Licence -> when {
                token == "(" -> Wanted.Licence.also { depth++ }
                ID.matches(token) && token !in OPERATORS -> Wanted.AfterId
                else -> return false
            }
            Wanted.Exception -> if (EXCEPTION.matches(token) && token !in OPERATORS) Wanted.AfterTerm else return false
            Wanted.AfterId, Wanted.AfterTerm -> when {
                token == ")" && depth > 0 -> Wanted.AfterTerm.also { depth-- }
                token == "WITH" && wanted == Wanted.AfterId -> Wanted.Exception
                token == "AND" || token == "OR" -> Wanted.Licence
                else -> return false
            }
        }
    }
    return tokens.isNotEmpty() && (wanted == Wanted.AfterId || wanted == Wanted.AfterTerm) && depth == 0
}
