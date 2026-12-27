package com.yonatankarp.reroll.ui.print

/** A part of a sheet as printed pages lay it out, each piece's height measured. */
internal sealed interface Part {
    /** Across both columns and kept whole, as the sheet's head and a section of boxes, [height] tall. */
    data class Across(val height: Int) : Part

    /**
     * A section in a column: its heading, [heading] tall, kept with its first row, then its rows, each as tall as
     * [rows] says, broken between two rows where a column ends and the heading said again atop the rest.
     */
    data class Run(val heading: Int, val rows: List<Int>) : Part
}
