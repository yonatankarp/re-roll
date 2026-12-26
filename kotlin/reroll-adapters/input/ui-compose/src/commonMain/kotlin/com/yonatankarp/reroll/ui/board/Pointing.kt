package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.Battle.area
import com.yonatankarp.reroll.ui.look.Battle.areaEdge
import com.yonatankarp.reroll.ui.look.Battle.pointed
import com.yonatankarp.reroll.ui.look.Battle.reach
import com.yonatankarp.reroll.ui.look.Battle.reachEdge
import com.yonatankarp.reroll.ui.look.Battle.riskyRoute
import com.yonatankarp.reroll.ui.look.Battle.route
import com.yonatankarp.reroll.ui.look.Battle.routeHalo
import com.yonatankarp.reroll.ui.look.Battle.spot
import com.yonatankarp.reroll.ui.look.Battle.spotEdge
import com.yonatankarp.reroll.ui.look.Scheme
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * What the board shows of what the player could do, as [view] places it, in [scheme]'s colours: each of [board]'s
 * squares that answers what is asked washed faintly, unless the party has never seen it, the one [pointed] at stronger with the route walked there from
 * where the player stands ([from]) dashed over it, red where it gives a foe an Opportunity Attack, and the shorter way
 * there that gives one, where there is one, dotted in red beside it; or the squares an
 * area aimed there lands on, washed and edged; and the squares the melee of the fighter [looked] at reaches, edged in
 * dashes.
 */
internal fun DrawScope.drawPointing(
    board: Combat.Board,
    view: Framing.View,
    pointed: Combat.Square?,
    from: Combat.Square?,
    looked: Combat.Fighter?,
    scheme: Scheme,
) {
    val square = Size(view.side, view.side)
    val edge = Stroke(Battle.gridLine.toPx())
    val spots = board.shownSpots
    spots.forEach { spot ->
        val corner = view.corner(spot.square)
        drawRect(if (spot.square == pointed) scheme.pointed else scheme.spot, corner, square)
        drawRect(scheme.spotEdge, corner, square, style = edge)
    }
    val walked = spots.firstOrNull { it.square == pointed }
    walked?.area?.forEach { landed ->
        val corner = view.corner(landed)
        drawRect(scheme.area, corner, square)
        drawRect(scheme.areaEdge, corner, square, style = edge)
    }
    if (walked != null && from != null) {
        // The shorter way first, so the default one is drawn over it where they share squares.
        walked.shorter?.let { way -> drawRoute((listOf(from) + way.route).map(view::middleOf), scheme.riskyRoute, shorter = true, halo = scheme.routeHalo) }
        if (walked.route.isNotEmpty()) {
            drawRoute((listOf(from) + walked.route).map(view::middleOf), if (walked.square in board.risky) scheme.riskyRoute else scheme.route, shorter = false)
        }
    }
    val reached = looked?.square ?: return
    val squares = looked.reach ?: return
    // As far as the board goes: the reach is drawn on the squares there are.
    val left = maxOf(0, reached.x - squares)
    val top = maxOf(0, reached.y - squares)
    val right = minOf(board.columns, reached.x + squares + 1)
    val bottom = minOf(board.rows, reached.y + squares + 1)
    val corner = view.corner(Combat.Square(left, top))
    val size = Size((right - left) * view.side, (bottom - top) * view.side)
    drawRect(scheme.reach, corner, size)
    val dash = Battle.dash.toPx()
    drawRect(scheme.reachEdge, corner, size, style = Stroke(Battle.markLine.toPx() * 2, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))))
}

/**
 * The attack the player is asked whether to react to, among [fighters], as [view] places it: dashed from the middle of the
 * square of the one making it to the middle of the one it hits, in [scheme]'s colour for a walk that gives a foe an
 * Opportunity Attack; nothing while no attack is asked about, or either is off the board.
 */
internal fun DrawScope.drawStrike(fighters: List<Combat.Fighter>, view: Framing.View, scheme: Scheme) {
    val from = fighters.firstOrNull { it.strike == Combat.Fighter.Strike.Attacker }?.square ?: return
    val to = fighters.firstOrNull { it.strike == Combat.Fighter.Strike.Target }?.square ?: return
    val dash = Battle.dash.toPx()
    drawLine(
        scheme.riskyRoute, view.middleOf(from), view.middleOf(to), Battle.routeLine.toPx(),
        cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
    )
}

/** The keyboard's cursor on [square], as [view] places it: a ring of [scheme]'s focus colour inside the square's edge. */
internal fun DrawScope.drawCursor(view: Framing.View, square: Combat.Square, scheme: Scheme) {
    val ring = Sizes.ring.toPx()
    drawRect(scheme.focus, view.corner(square) + Offset(ring / 2, ring / 2), Size(view.side - ring, view.side - ring), style = Stroke(ring))
}

/**
 * A route through [points] in [colour]: dashed, or, for the [shorter] way that gives a foe an Opportunity Attack, dotted,
 * so the two read apart without their colours, each dot ringed in [halo] where there is one.
 */
internal fun DrawScope.drawRoute(points: List<Offset>, colour: Color, shorter: Boolean, halo: Color? = null) {
    val line = Path().apply {
        points.forEachIndexed { at, middle -> if (at == 0) moveTo(middle.x, middle.y) else lineTo(middle.x, middle.y) }
    }
    val width = Battle.routeLine.toPx()
    val dash = Battle.dash.toPx()
    // A dot is a dash of no length, which the round cap draws as wide as the line.
    val gap = width * DOT_GAP
    if (shorter && halo != null) {
        drawPath(line, halo, style = Stroke(width * HALO, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0f, gap))))
    }
    val intervals = if (shorter) floatArrayOf(0f, gap) else floatArrayOf(dash, dash)
    drawPath(line, colour, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = PathEffect.dashPathEffect(intervals)))
}

/** How far apart a shorter way's dots stand, in lines' widths, and how wide the ring round each is. */
private const val DOT_GAP = 3f
private const val HALO = 2f

/** Where [square]'s middle is drawn. */
private fun Framing.View.middleOf(square: Combat.Square) = Offset(offset.x + (square.x + 0.5f) * side, offset.y + (square.y + 0.5f) * side)
