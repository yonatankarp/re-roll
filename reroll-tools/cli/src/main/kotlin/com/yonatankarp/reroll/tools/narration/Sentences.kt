package com.yonatankarp.reroll.tools.narration

// Where kokoro-js's TextSplitterStream ends a sentence, for the whole of one text at once: after a stop with space
// behind it, never inside quotes or brackets, after a title such as "Mr." or initials before a capital, before a
// lower-case word, after a list's number or on a lone ellipsis.

private const val STOPS = ".!?…。？！"
private const val AFTER_STOP = "\"')]}」』"
private val CLOSERS = mapOf(
    ')' to '(', ']' to '[', '}' to '{', '》' to '《', '〉' to '〈', '›' to '‹', '»' to '«', '」' to '「', '』' to '『',
    '〕' to '〔', '】' to '【',
)
private val OPENERS = CLOSERS.values.toSet()
private val TITLES = setOf(
    "mr", "mrs", "ms", "dr", "prof", "sr", "jr", "sgt", "col", "gen", "rep", "sen", "gov", "lt", "maj", "capt", "st",
    "mt", "etc", "co", "inc", "ltd", "dept", "vs", "p", "pg", "jan", "feb", "mar", "apr", "jun", "jul", "aug", "sep",
    "sept", "oct", "nov", "dec", "sun", "mon", "tu", "tue", "tues", "wed", "th", "thu", "thur", "thurs", "fri", "sat",
)
private val LIST_NUMBER = Regex("(^|\n)\\d+$")
private val INITIALS = Regex("^([A-Za-z]\\.)+$")
private val LINK = Regex("https?[,:]//")

private fun Char.ends(newline: Boolean = true) = this in STOPS || (newline && this == '\n')

private fun Char.asciiLetter() = this in 'A'..'Z' || this in 'a'..'z'

private fun isTitle(word: String) = word.replace(Regex("['’]s$", RegexOption.IGNORE_CASE), "").replace(Regex("\\.+$"), "")
    .lowercase() in TITLES

// The quotes and brackets open at [at], an apostrophe inside a word opening nothing.
private fun MutableList<Char>.track(text: String, at: Int) {
    val char = text[at]
    if (char == '"' || char == '\'') {
        if (char == '\'' && at > 0 && at < text.length - 1 && text[at - 1].asciiLetter() && text[at + 1].asciiLetter()) return
        if (lastOrNull() == char) removeLast() else add(char)
    } else if (char in OPENERS) {
        add(char)
    } else {
        val opener = CLOSERS[char]
        if (opener != null && lastOrNull() == opener) removeLast()
    }
}

/** [text]'s sentences, trimmed, as kokoro-js splits them. */
fun sentences(text: String): List<String> {
    val found = mutableListOf<String>()
    val open = mutableListOf<Char>()
    var start = 0
    var at = 0
    while (at < text.length) {
        val char = text[at]
        open.track(text, at)
        if (open.isNotEmpty() || !char.ends()) {
            at++
            continue
        }
        if (LIST_NUMBER.containsMatchIn(text.substring(start, at))) {
            at++
            continue
        }
        var end = at
        while (end + 1 < text.length && text[end + 1].ends(newline = false)) end++
        while (end + 1 < text.length && text[end + 1] in AFTER_STOP) end++
        var next = end + 1
        while (next < text.length && text[next].isWhitespace()) next++
        if (at == next - 1 && char != '\n') {
            at++
            continue
        }
        // The rest is the last sentence.
        if (next == text.length) break
        var wordStart = at - 1
        while (wordStart >= 0 && !text[wordStart].isWhitespace()) wordStart--
        wordStart = maxOf(start, wordStart + 1)
        val word = text.substring(wordStart).takeWhile { !it.isWhitespace() }
        when {
            word.isEmpty() -> at++
            (LINK.containsMatchIn(word) || '@' in word) && !word.last().ends() -> at = wordStart + word.length
            isTitle(word) -> at++
            INITIALS.matches(word) && text[next] in 'A'..'Z' -> at++
            char == '.' && text[next] in 'a'..'z' -> at++
            else -> {
                val sentence = text.substring(start, end + 1).trim()
                if (sentence == "..." || sentence == "…") {
                    at++
                } else {
                    if (sentence.isNotEmpty()) found += sentence
                    start = end + 1
                    at = start
                }
            }
        }
    }
    text.substring(start).trim().takeIf { it.isNotEmpty() }?.let { found += it }
    return found
}
