package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit

/**
 * Type that wraps only between words: set at the first of [sizes], largest first, at which no word is split across two
 * lines, or at the last where none is, so a long name on a narrow tile steps down the type scale rather than break.
 */
internal data class WholeWords(private val sizes: List<TextUnit>) : TextAutoSize {
    override fun TextAutoSizeLayoutScope.getFontSize(constraints: Constraints, text: AnnotatedString): TextUnit =
        sizes.firstOrNull { size -> !performLayout(constraints, text, size).splitsAWord(text) } ?: sizes.last()
}

/** Whether a line of this layout of [text] ends inside a word, the word running on to the next line. */
internal fun TextLayoutResult.splitsAWord(text: CharSequence): Boolean = (0 until lineCount - 1).any { line ->
    val end = getLineEnd(line)
    end in 1 until text.length && text[end - 1].isLetterOrDigit() && text[end].isLetterOrDigit()
}
