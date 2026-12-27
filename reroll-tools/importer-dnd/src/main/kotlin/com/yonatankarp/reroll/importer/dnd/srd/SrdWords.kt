package com.yonatankarp.reroll.importer.dnd.srd

/** What a sentence or a paragraph of the SRD's text can end with. */
private const val ENDS = ".!?:”)"

/** Whether [text] ends as a sentence does. */
internal fun ended(text: String): Boolean = text.isNotEmpty() && text.last() in ENDS

/** The words of [text], split at white space. */
internal fun wordsOf(text: String): List<String> = text.trim().split(WHITE).filter { it.isNotEmpty() }

/** Whether [text] starts with a lower-case letter, as a sentence going on from another does. */
internal fun lowerStart(text: String): Boolean = text.firstOrNull()?.isLowerCase() == true

/** Whether [text] starts with an upper-case letter. */
internal fun upperStart(text: String): Boolean = text.firstOrNull()?.isUpperCase() == true

/** Whether [text] reads as a title: at most eight words, each capitalized or a number, but the short ones after the first. */
internal fun titleCase(text: String): Boolean {
    val words = wordsOf(text)
    if (words.isEmpty() || words.size > 8) return false
    return words.withIndex().all { (at, raw) ->
        val word = raw.trim(*TITLE_MARKS)
        word.isEmpty() || word[0].isDigit() || word[0].isUpperCase() || (at > 0 && word in SMALL)
    }
}

/** Two pieces of one paragraph joined: a word broken by a hyphen made whole, a dash joined close, a space otherwise. */
internal fun join(before: String, after: String): String = when {
    BROKEN.containsMatchIn(before) && lowerStart(after) -> before.dropLast(1) + after
    before.endsWith("—") || after.startsWith("—") -> before + after
    else -> "$before $after"
}

private val WHITE = Regex("""\s+""")
private val BROKEN = Regex("[A-Za-z]-$")
private val TITLE_MARKS = charArrayOf('“', '”', '"', '(', ')', '[', ']', ',', ':')
private val SMALL = setOf("of", "the", "and", "a", "an", "to", "in", "or", "with", "for", "on", "by", "at", "from", "into", "vs.", "as", "per")
