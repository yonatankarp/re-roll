package com.yonatankarp.reroll.ui.print

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign

/** Where the words of a printed page are told as they land on it, each line as its [Ink]. */
internal val LocalInk = staticCompositionLocalOf<(Ink) -> Unit> { {} }

/**
 * Printed [text] in [style], each of its lines told to [LocalInk] where it lands on the page, once the page is laid out.
 */
@Composable
internal fun PrintedText(text: String, style: TextStyle, modifier: Modifier = Modifier, textAlign: TextAlign? = null) {
    val ink = LocalInk.current
    // The lines' layout, kept from measuring until the text is placed; nothing is drawn again for it.
    val laid = remember { arrayOfNulls<TextLayoutResult>(1) }
    Text(
        text,
        modifier.onGloballyPositioned { placed ->
            val lines = laid[0] ?: return@onGloballyPositioned
            val corner = placed.positionInRoot()
            (0 until lines.lineCount).forEach { line ->
                val words = text.substring(lines.getLineStart(line), lines.getLineEnd(line, visibleEnd = true)).trim()
                if (words.isNotEmpty()) {
                    val left = lines.getLineLeft(line)
                    val top = lines.getLineTop(line)
                    ink(Ink(words, corner.x + left, corner.y + top, lines.getLineRight(line) - left, lines.getLineBottom(line) - top))
                }
            }
        },
        style = style,
        textAlign = textAlign,
        onTextLayout = { laid[0] = it },
    )
}
