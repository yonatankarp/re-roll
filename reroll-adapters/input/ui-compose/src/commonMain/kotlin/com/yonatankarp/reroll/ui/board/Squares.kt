package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.Battle.coverEdge
import com.yonatankarp.reroll.ui.look.Battle.difficult
import com.yonatankarp.reroll.ui.look.Battle.grid
import com.yonatankarp.reroll.ui.look.Battle.ripple
import com.yonatankarp.reroll.ui.look.Battle.risky
import com.yonatankarp.reroll.ui.look.Battle.safe
import com.yonatankarp.reroll.ui.look.Battle.stippled
import com.yonatankarp.reroll.ui.look.Battle.wall
import com.yonatankarp.reroll.ui.look.Scheme
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * [board] as [view] places it, in [scheme]'s colours: its battle [map], cropped to the board, or bare parchment with
 * its walls filled in where it has none or its picture is not read yet; then its ground and the grid; over them its
 * [fog], where it has one, as [fogPicture] draws it; and over that the squares that give a foe an Opportunity Attack
 * hatched, unless the party has never seen them, or, where those are most of the squares in reach, the [safeSquares]
 * dotted instead.
 */
internal fun DrawScope.drawBoard(board: Combat.Board, map: Pair<Combat.Board.BattleMap, ImageBitmap?>?, view: Framing.View, scheme: Scheme, fog: ImageBitmap? = null) {
    val whole = Size(view.side * board.columns, view.side * board.rows)
    val picture = map?.second
    if (map != null && picture != null) {
        val crop = map.first.crop
        drawImage(
            picture,
            srcOffset = IntOffset(crop.x, crop.y), srcSize = IntSize(crop.width, crop.height),
            dstOffset = IntOffset(view.offset.x.roundToInt(), view.offset.y.roundToInt()),
            dstSize = IntSize(whole.width.roundToInt(), whole.height.roundToInt()),
        )
    } else {
        drawRect(scheme.parchment, view.offset, whole)
        // A battle map draws its own walls; a bare grid shows them filled in.
        board.walls.forEach { drawRect(scheme.wall, view.corner(it), view.square) }
    }
    board.ground.forEach { ground ->
        val corner = view.corner(ground.square)
        when (ground.kind) {
            Combat.Board.Ground.Kind.Difficult -> hatch(corner, view.side, scheme.difficult)
            Combat.Board.Ground.Kind.HalfCover -> edge(corner, view.side, scheme.coverEdge, Battle.markLine.toPx())
            Combat.Board.Ground.Kind.ThreeQuartersCover -> edge(corner, view.side, scheme.coverEdge, Battle.markLine.toPx() * 2)
            Combat.Board.Ground.Kind.Water -> {
                drawRect(Battle.water, corner, view.square)
                ripples(corner, view.side, view.offset.x, scheme.ripple)
            }
            Combat.Board.Ground.Kind.DeepWater -> drawRect(Battle.deepWater, corner, view.square)
            Combat.Board.Ground.Kind.Dim -> {
                drawRect(Battle.dim, corner, view.square)
                stipple(corner, view.side, scheme.stippled)
            }
            Combat.Board.Ground.Kind.Dark -> drawRect(Battle.dark, corner, view.square)
            Combat.Board.Ground.Kind.Lit -> drawRect(Battle.lit, corner, view.square)
            Combat.Board.Ground.Kind.OpenDoor, Combat.Board.Ground.Kind.ClosedDoor, Combat.Board.Ground.Kind.LockedDoor ->
                door(ground, board, corner, view.side, scheme)
        }
    }
    val line = Battle.gridLine.toPx()
    val colour = scheme.grid(onMap = picture != null)
    for (column in 0..board.columns) {
        val x = view.offset.x + column * view.side
        drawLine(colour, Offset(x, view.offset.y), Offset(x, view.offset.y + whole.height), line)
    }
    for (row in 0..board.rows) {
        val y = view.offset.y + row * view.side
        drawLine(colour, Offset(view.offset.x, y), Offset(view.offset.x + whole.width, y), line)
    }
    fog?.let { drawFog(it, view) }
    when (val safe = board.safeSquares) {
        null -> board.risky.filter(board::everSeen).forEach { hatch(view.corner(it), view.side, scheme.risky) }
        else -> safe.forEach { dot(view.corner(it), view.side, scheme.safe) }
    }
}

/**
 * The squares in reach that give no foe an Opportunity Attack, where most of those in reach would: a hero standing in
 * a foe's reach provokes it on nearly every step away, and a board hatched almost whole warns of nothing, so then the
 * few safe squares are marked instead. None where the risky ones are the few, or no square in reach is safe.
 */
internal val Combat.Board.safeSquares: List<Combat.Square>?
    get() {
        val walks = spots.filter { it.cost != null }.map { it.square }
        val safe = walks.filterNot { it in risky }
        return safe.takeIf { it.isNotEmpty() && (walks.size - it.size) * 2 > walks.size }
    }

/** Where [square]'s top left corner is drawn. */
internal fun Framing.View.corner(square: Combat.Square) = Offset(offset.x + square.x * side, offset.y + square.y * side)

/** One square, as drawn. */
private val Framing.View.square: Size get() = Size(side, side)

/** A square from [corner], [side] across, hatched with lines running up to the right in [colour]. */
internal fun DrawScope.hatch(corner: Offset, side: Float, colour: Color) {
    val gap = Battle.hatch.toPx()
    val line = Battle.markLine.toPx()
    clipRect(corner.x, corner.y, corner.x + side, corner.y + side) {
        var along = gap / 2
        while (along < side * 2) {
            drawLine(colour, Offset(corner.x + along, corner.y), Offset(corner.x + along - side, corner.y + side), line)
            along += gap
        }
    }
}

/**
 * A square of shallow water from [corner], [side] across, crossed by wavy ripples [Battle.hatch] apart, their waves
 * a hatch long in [colour] and in step from the board's left edge at [left], so a row of water squares ripples as one
 * and the waves stay put on the board as it is panned.
 */
private fun DrawScope.ripples(corner: Offset, side: Float, left: Float, colour: Color) {
    val gap = Battle.hatch.toPx()
    val height = Battle.rippleHeight.toPx()
    clipRect(corner.x, corner.y, corner.x + side, corner.y + side) {
        var along = gap / 2
        while (along < side) {
            val y = corner.y + along
            val ripple = Path()
            var x = corner.x
            ripple.moveTo(x, y + height * sin(2 * PI.toFloat() * (x - left) / gap))
            while (x < corner.x + side) {
                x += 1f
                ripple.lineTo(x, y + height * sin(2 * PI.toFloat() * (x - left) / gap))
            }
            drawPath(ripple, colour, style = Stroke(Battle.markLine.toPx()))
            along += gap
        }
    }
}

/** A square from [corner], [side] across, stippled with dots [Battle.stipple] apart in [colour], each row set off by half. */
private fun DrawScope.stipple(corner: Offset, side: Float, colour: Color) {
    val gap = Battle.stipple.toPx()
    val radius = Battle.dot.toPx()
    var row = 0
    var down = gap / 2
    while (down < side) {
        var across = if (row % 2 == 0) gap / 2 else gap
        while (across < side) {
            drawCircle(colour, radius, Offset(corner.x + across, corner.y + down))
            across += gap
        }
        down += gap
        row++
    }
}

/** A dot in the middle of the square from [corner], [side] across, in [colour]. */
internal fun DrawScope.dot(corner: Offset, side: Float, colour: Color) {
    drawCircle(colour, Battle.safeDot.toPx() / 2, corner + Offset(side / 2, side / 2))
}

/** A square from [corner], [side] across, edged inside in [colour], [width] thick. */
private fun DrawScope.edge(corner: Offset, side: Float, colour: Color, width: Float) {
    drawRect(colour, corner + Offset(width / 2, width / 2), Size(side - width, side - width), style = Stroke(width))
}
