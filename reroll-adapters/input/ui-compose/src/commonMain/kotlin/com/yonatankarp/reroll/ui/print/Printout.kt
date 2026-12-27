package com.yonatankarp.reroll.ui.print

import com.yonatankarp.reroll.application.port.input.shown.Sheet

/**
 * A hero's sheet laid out for paper, as a rule system's printed sheet arranges it: the hero's [name] heading the first
 * page with the [fields] beside it, each a label over its value; under them a band of the [abilities] down a column of
 * their own, the [boxes] three to a line beside them, the [tallies] under the boxes and the [beside] blocks under
 * those, and the [aside] blocks in a column of their own; and then the [rest] of the sheet flowing down two columns
 * and on to the pages after.
 */
data class Printout(
    val name: String,
    val fields: List<Field>,
    val abilities: List<Sheet.Row>,
    val boxes: List<Sheet.Row>,
    val tallies: List<Tally>,
    val beside: List<Block>,
    val aside: List<Block>,
    val rest: List<Block>,
) {
    /** A word of the head, its [label] over its [value]. */
    data class Field(val label: String, val value: String)
}
