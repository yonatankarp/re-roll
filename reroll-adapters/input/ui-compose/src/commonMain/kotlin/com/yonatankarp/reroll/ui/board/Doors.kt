package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.Battle.door
import com.yonatankarp.reroll.ui.look.Battle.doorEdge
import com.yonatankarp.reroll.ui.look.Battle.doorSwing
import com.yonatankarp.reroll.ui.look.Scheme

/**
 * The door on [ground]'s square of [board] from [corner], [side] across, told apart by its shape: a shut one a thick slab
 * of wood across the doorway, outlined dark so it reads at any zoom, a locked one that slab with a lock ringed on it, and
 * an open one a leaf hung at each end of the doorway that meets no other square of the door, turned a quarter turn back
 * on its hinge with the faint arc it swung through, all of it inside its own square so it covers no square beside it.
 * The doorway runs along the wall it stands in: down where a wall is above or below it and none beside it, else across.
 */
internal fun DrawScope.door(ground: Combat.Board.Ground, board: Combat.Board, corner: Offset, side: Float, scheme: Scheme) {
    val (x, y) = ground.square
    fun beside(dx: Int, dy: Int) = if (x + dx >= 0 && y + dy >= 0) Combat.Square(x + dx, y + dy) else null
    fun wall(dx: Int, dy: Int) = beside(dx, dy) in board.walls
    val down = !(wall(-1, 0) || wall(1, 0)) && (wall(0, -1) || wall(0, 1))
    val line = Battle.markLine.toPx()
    val thick = side * Battle.DOOR_SHARE
    val half = side / 2
    val middle = corner + Offset(half, half)
    fun slab(topLeft: Offset, size: Size) {
        drawRect(scheme.door, topLeft, size)
        drawRect(scheme.doorEdge, topLeft, size, style = Stroke(line))
    }
    val shut = if (down) Offset(middle.x - thick / 2, corner.y) to Size(thick, side) else Offset(corner.x, middle.y - thick / 2) to Size(side, thick)
    when (ground.kind) {
        Combat.Board.Ground.Kind.OpenDoor -> {
            // Each end's hinge, the leaf turned back from it, and where its swing starts; across the leaves swing up, down
            // they swing out to the right.
            val doors = board.doors.toSet()
            val ends = if (down) {
                listOf(
                    beside(0, -1) to Triple(Offset(middle.x, corner.y), Offset(middle.x, corner.y), 0f),
                    beside(0, 1) to Triple(Offset(middle.x, corner.y + side), Offset(middle.x, corner.y + side - thick), 270f),
                )
            } else {
                listOf(
                    beside(-1, 0) to Triple(Offset(corner.x, middle.y), Offset(corner.x, middle.y - half), 270f),
                    beside(1, 0) to Triple(Offset(corner.x + side, middle.y), Offset(corner.x + side - thick, middle.y - half), 180f),
                )
            }
            ends.filter { (next, _) -> next !in doors }.forEach { (_, end) ->
                val (hinge, leaf, swing) = end
                drawArc(
                    scheme.doorSwing, startAngle = swing, sweepAngle = QUARTER_TURN, useCenter = false,
                    topLeft = hinge - Offset(half, half), size = Size(side, side), style = Stroke(line),
                )
                slab(leaf, if (down) Size(half, thick) else Size(thick, half))
            }
        }
        Combat.Board.Ground.Kind.ClosedDoor -> slab(shut.first, shut.second)
        Combat.Board.Ground.Kind.LockedDoor -> {
            slab(shut.first, shut.second)
            drawCircle(scheme.parchment, side * LOCK_SHARE, middle)
            drawCircle(scheme.ink, side * LOCK_SHARE, middle, style = Stroke(line))
        }
        Combat.Board.Ground.Kind.Difficult, Combat.Board.Ground.Kind.HalfCover, Combat.Board.Ground.Kind.ThreeQuartersCover,
        Combat.Board.Ground.Kind.Water, Combat.Board.Ground.Kind.DeepWater, Combat.Board.Ground.Kind.Dim,
        Combat.Board.Ground.Kind.Dark, Combat.Board.Ground.Kind.Lit,
        -> Unit
    }
}

/** The squares of [this] board's doors, open, shut or locked. */
internal val Combat.Board.doors: List<Combat.Square>
    get() = ground.filter { it.kind in DOORS }.map { it.square }

private val DOORS = setOf(Combat.Board.Ground.Kind.OpenDoor, Combat.Board.Ground.Kind.ClosedDoor, Combat.Board.Ground.Kind.LockedDoor)

private const val QUARTER_TURN = 90f

/** The lock's ring, as a share of the square. */
private const val LOCK_SHARE = 0.14f
