package com.yonatankarp.reroll.ui.print

/**
 * A line of words as it lands on a printed page: its [text], and the box it is drawn in, [left] and [top] from the
 * page's corner and [width] by [height], in the page's pixels; so a PDF of the page's picture can carry the words too,
 * to be found, copied and read out.
 */
data class Ink(val text: String, val left: Float, val top: Float, val width: Float, val height: Float)
