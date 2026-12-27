package com.yonatankarp.reroll.ui.look

import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.style.TextDecoration

/**
 * A link among words: in the words' own ink, underlined, and with the keyboard's focus on a wash of the focus ring's
 * colour, so a keyboard player sees which link Enter opens.
 */
val Scheme.link: TextLinkStyles
    get() = TextLinkStyles(
        style = SpanStyle(textDecoration = TextDecoration.Underline),
        focusedStyle = SpanStyle(textDecoration = TextDecoration.Underline, background = focus.copy(alpha = 0.18f)),
    )
