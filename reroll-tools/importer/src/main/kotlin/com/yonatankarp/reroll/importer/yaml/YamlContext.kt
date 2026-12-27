package com.yonatankarp.reroll.importer.yaml

/**
 * Where a value is being written: the [lineWidth] folded to, the [indent] its lines start with, whether it is a
 * mapping's name ([implicitKey]), how far in its first line starts where that is known ([indentAtStart]), and whether a
 * block at the top must be indented all the same ([forceBlockIndent]). A nested value is written in a copy; a value
 * with an anchor moves [indentAtStart] on in the context it is written in, which the values after it there inherit.
 */
internal class YamlContext(
    val lineWidth: Int,
    var indent: String,
    var implicitKey: Boolean,
    var indentAtStart: Int?,
    var forceBlockIndent: Boolean,
) {
    val indentStep = "  "

    fun copy(indent: String = this.indent): YamlContext = YamlContext(lineWidth, indent, implicitKey, indentAtStart, forceBlockIndent)

    /** The widths a plain or quoted scalar is folded to here. */
    fun flowWidths(): FoldWidths = FoldWidths(lineWidth, indentAtStart)
}
