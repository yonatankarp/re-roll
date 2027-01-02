package com.yonatankarp.reroll.dnd.view.words

/**
 * The charges a charged item's copies have left, out of its [most], put after its name: " (2 of 7 charges)", a count
 * for each copy; nothing for an item with no charges.
 */
internal fun charges(left: List<Int>, most: Int?): String =
    if (most == null || left.isEmpty()) "" else " (${left.joinToString(", ") { "$it" }} of $most charges)"
