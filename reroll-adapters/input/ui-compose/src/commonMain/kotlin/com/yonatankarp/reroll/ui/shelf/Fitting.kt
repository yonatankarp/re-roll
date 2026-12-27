package com.yonatankarp.reroll.ui.shelf

import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

/**
 * [style], set smaller, a step at a time down to half its size, until the longest word of [title] fits across [room]
 * pixels, so a line breaks only between words, and its lines fit down [tall] pixels; as it is where it fits so.
 */
internal fun TextMeasurer.fitting(title: String, style: TextStyle, room: Int, tall: Int = Constraints.Infinity): TextStyle {
    val smallest = style.fontSize * SMALLEST
    var set = style
    while (!fits(title, set, room, tall) && set.fontSize > smallest) {
        val smaller = (set.fontSize * SHRINK).let { if (it < smallest) smallest else it }
        // Its lines close up as it is set smaller.
        set = set.copy(fontSize = smaller, lineHeight = if (set.lineHeight.isSp) set.lineHeight * (smaller.value / set.fontSize.value) else set.lineHeight)
    }
    return set
}

/** Whether [title], set in [style], fits across [room] pixels with no word broken, and down [tall]. */
internal fun TextMeasurer.fits(title: String, style: TextStyle, room: Int, tall: Int): Boolean =
    title.split(' ').maxOf { measure(it, style).size.width } <= room &&
        measure(title, style, constraints = Constraints(maxWidth = room.coerceAtLeast(0))).size.height <= tall

/** This style as it is at the book's own text size, whatever the player's text size in [density]. */
internal fun TextStyle.atTheBooksSize(density: Density): TextStyle =
    with(density) { copy(fontSize = fontSize.value.dp.toSp(), lineHeight = lineHeight.value.dp.toSp()) }

/** How much smaller each step sets a title, and the smallest it is set, of its size. */
private const val SHRINK = 0.9f
private const val SMALLEST = 0.5f
