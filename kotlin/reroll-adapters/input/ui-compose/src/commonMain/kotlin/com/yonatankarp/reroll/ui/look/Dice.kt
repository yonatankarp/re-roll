package com.yonatankarp.reroll.ui.look

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * How a thrown die is drawn: its size, and the size of a die rolled beside it and set aside, drawn faint; the light it
 * is lit by; and the colours of its body, the cover's dark with gold numbers, gilt for the highest face and dark leather for the
 * lowest.
 */
object Dice {
    /** A die thrown on the table. */
    val thrown = 96.dp

    /** A die rolled beside the one that counted and set aside. */
    val setAside = 64.dp

    /** How faint a die set aside is drawn. */
    const val SET_ASIDE_ALPHA = 0.75f

    /** How far the faces' edges are drawn, as a share of the die's size. */
    const val EDGE_SHARE = 0.012f

    /** How large a face's number is drawn, as a share of the die's size, on the face turned straight at the eye. */
    const val NUMBER_SHARE = 0.3f

    /** A face turned less than this towards the eye shows no number. */
    const val NUMBER_FROM = 0.5f

    /** How fast a number shrinks and fades as its face turns from the eye: the power its facing is raised to. */
    const val NUMBER_FALL = 4f

    /** A die's colours: its faces in full [light] and in [shade], the lines of its [edge]s, and its [numbers]. */
    data class Body(val light: Color, val shade: Color, val edge: Color, val numbers: Color)

    /** An ordinary roll's die, the cover's dark leather, its numbers in gold foil. */
    val Scheme.plain: Body get() = Body(cover, coverDeep, tooling, foil)

    /** The die showing its highest face, gilt. */
    val Scheme.highest: Body get() = Body(giltLight, giltDeep, giltDeep, leatherDeep)

    /** The die showing its lowest face, dark leather. */
    val Scheme.lowest: Body get() = Body(leatherRaised, leatherDeep, leatherDeep, leatherInk)
}
