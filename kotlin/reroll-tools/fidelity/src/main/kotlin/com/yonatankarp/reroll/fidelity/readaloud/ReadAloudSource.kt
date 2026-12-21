package com.yonatankarp.reroll.fidelity.readaloud

/**
 * Where a scene's read-aloud text is on the book's saved page: the [heading]'s id attribute, the read-aloud [boxes]
 * under it by index, and of those boxes' paragraphs taken together the [paragraphs] by index, or all where null.
 */
data class ReadAloudSource(val heading: String, val boxes: List<Int>, val paragraphs: List<Int>?)
