package com.yonatankarp.reroll.kernel.decision

/**
 * An answer the player may type instead of picking an option, as a name: [label] says what is typed, and the text is
 * [maxLength] characters at most. A typed answer is stored as it was entered, so it is taken only already trimmed,
 * never empty, and with no control, format, private-use, surrogate or unassigned character in it.
 */
data class TextAnswer(val label: String, val maxLength: Int) {
    init {
        require(label.isNotBlank()) { "A typed answer needs a label" }
        require(maxLength >= 1) { "A typed answer takes 1 character or more, not $maxLength" }
    }

    /** Whether [text] may be typed as the answer. */
    fun takes(text: String): Boolean =
        text.isNotEmpty() && text.length <= maxLength && text == text.trim() && !UNPRINTABLE.containsMatchIn(text)

    private companion object {
        // Unicode's "Other" category, read by code point, so a pair of surrogates is the character it makes.
        val UNPRINTABLE = Regex("\\p{C}")
    }
}
