package com.yonatankarp.reroll.ui.shelf

import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle

/**
 * [style], set smaller, a step at a time down to half its size, until the longest word of [title] fits across [room]
 * pixels, so a line breaks only between words; as it is where every word fits.
 */
internal fun TextMeasurer.fitting(title: String, style: TextStyle, room: Int): TextStyle {
    val widest = { set: TextStyle -> title.split(' ').maxOf { measure(it, set).size.width } }
    val smallest = style.fontSize * SMALLEST
    var set = style
    while (widest(set) > room && set.fontSize > smallest) {
        val smaller = set.fontSize * SHRINK
        set = set.copy(fontSize = if (smaller < smallest) smallest else smaller)
    }
    return set
}

/** How much smaller each step sets a title, and the smallest it is set, of its size. */
private const val SHRINK = 0.9f
private const val SMALLEST = 0.5f
