package com.yonatankarp.reroll.ui.look

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * How a fight's board is drawn: the least a square may be on a screen a finger plays on, the share of a square a token
 * fills, the lines of the grid and of a mark, how far apart a mark's hatching runs, the most a battle map zooms in from
 * its fitted size and each notch of zooming, and the colours a board's squares and tokens are marked in over the page's
 * own: the side a token fights on, its turn, and the ground under it.
 */
object Battle {
    /** The least a square is drawn where it is played by touch, so a finger can take it. */
    val leastSquare = Sizes.fingertip

    /** How much of its square a token fills, leaving the grid line and its neighbour's ring clear. */
    const val TOKEN_SHARE = 0.84f

    /** How tall a fight's turn order and board stand across the top of one page, in place of the painting. */
    val banner = 420.dp

    /** How tall a token's initial is beside the token. */
    const val INITIAL_SHARE = 0.4f

    /** The most room one fighter takes in the turn order, its name and how it stands wrapping under its token. */
    val orderEntry = 120.dp

    /** A token's ring, the colour of its side. */
    val tokenRing = 3.dp

    /** The gilt ring around the token whose turn it is, outside its side's ring. */
    val actingRing = 3.dp

    /** A grid line. */
    val gridLine = 1.dp

    /** A line of a mark: a hatch, the edge of cover. */
    val markLine = 1.5.dp

    /** The space between the lines of a hatched square. */
    val hatch = 8.dp

    /** The turn order's tokens. */
    val orderToken = 40.dp

    /** How faint a board's button is drawn while it does nothing, as fully zoomed in. */
    const val UNOFFERED = 0.5f

    /** The most a board zooms in from its fitted size, unless its least square needs more. */
    const val MOST_ZOOM = 4f

    /** How much one press of zoom in grows the board, and zoom out shrinks it. */
    const val ZOOM_STEP = 1.25f

    /** An ally's ring: the deep blue of the party's tokens. */
    val ally = Color(0xFF2F4A6B)

    /** The grid's lines over the page or a map. */
    fun Scheme.grid(onMap: Boolean): Color = ink.copy(alpha = if (onMap) 0.18f else 0.3f)

    /** A wall's square on a bare grid. */
    val Scheme.wall: Color get() = ink.copy(alpha = 0.55f)

    /** The hatching of a square that gives a foe an Opportunity Attack. */
    val Scheme.risky: Color get() = danger.copy(alpha = 0.6f)

    /** The hatching of difficult ground. */
    val Scheme.difficult: Color get() = brassDeep.copy(alpha = 0.55f)

    /** The edge of a square of cover. */
    val Scheme.cover: Color get() = brassDeep

    /** Water's wash. */
    val water: Color = ally.copy(alpha = 0.3f)

    /** The shade of dim light. */
    val dim: Color = Color.Black.copy(alpha = 0.22f)

    /** The shade of darkness. */
    val dark: Color = Color.Black.copy(alpha = 0.5f)

    /** The warm glow of a lit square, lamplight over the map. */
    val lit: Color = Color(0xFFF2A93B).copy(alpha = 0.38f)
}
