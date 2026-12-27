package com.yonatankarp.reroll.ui.look

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * How a thrown die is drawn: its size, and the size of a die rolled beside it and set aside, drawn faint; the light it
 * is lit by; and the colours of its body, the cover's dark with gold numbers, gilt for the highest face and dark leather for the
 * lowest; and the pill under it that says how the roll came out, coloured by its outcome.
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

    /**
     * The pill under a die at rest, on the treasure card's and the letter's paper: its [rim], and the colour of its
     * [words] and of the [mark] beside them, as the journal's roll rows colour the same outcome; a [halo] round a
     * celebrated one, none elsewhere.
     */
    data class Pill(val rim: Color, val words: Color, val mark: Color, val halo: Halo? = null)

    /** The halo round a celebrated pill: a gilt [ring] at its rim and a [glow] round that. */
    data class Halo(val ring: Color, val glow: Color)

    /** A roll that went the player's way: the gold rule round it and a gold mark, its words in ink. */
    val Scheme.gained: Pill get() = Pill(edge, ink, edge)

    /** A Critical Hit: a gilt rim, a gold mark, and a gilt ring and glow round it, as the treasure card's fanfare. */
    val Scheme.perfect: Pill get() = Pill(gilt, ink, edge, Halo(giltLight, glow))

    /** A roll that went nowhere: a vellum slip's edge, muted words and mark, as the journal's failures. */
    val Scheme.lost: Pill get() = Pill(cardEdge, muted, muted)

    /** A roll that went against the party: danger's red rim, words and mark, as the journal's foe's success. */
    val Scheme.harm: Pill get() = Pill(danger, danger, danger)

    /** A roll with nothing to reach: a vellum slip's edge and ink. */
    val Scheme.told: Pill get() = Pill(cardEdge, ink, ink)

    /** How wide the glow round a celebrated pill is drawn, and its gilt ring. */
    val glowWidth = 8.dp
    val ringWidth = 3.dp

    /** How far above and behind the die what was added starts its flight onto it. */
    val flight = 40.dp

    /** The widest the pill grows before its words wrap. */
    val pillWidth = 440.dp
}
