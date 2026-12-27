package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.Battle.door
import com.yonatankarp.reroll.ui.look.Scheme

/**
 * The door on [ground]'s square from [corner], [side] across, told apart by its shape: a shut one a slab across the
 * doorway, a locked one that slab with a lock ringed on it, an open one two leaves, one hung on each side of the doorway,
 * each swung a quarter turn back with the arc it swung through, all of it inside its own square so it covers no square
 * beside it. The slab runs along the wall it stands in: down where a wall is above or below it and none beside it, else
 * across.
 */
internal fun DrawScope.door(ground: Combat.Board.Ground, walls: Set<Combat.Square>, corner: Offset, side: Float, scheme: Scheme) {
    val (x, y) = ground.square
    fun wall(dx: Int, dy: Int) = x + dx >= 0 && y + dy >= 0 && Combat.Square(x + dx, y + dy) in walls
    val down = !(wall(-1, 0) || wall(1, 0)) && (wall(0, -1) || wall(0, 1))
    val slab = Battle.doorSlab.toPx()
    val line = Battle.markLine.toPx()
    val middle = corner + Offset(side / 2, side / 2)
    // The hinge is at the slab's start: its left end across, its top end down.
    val hinge = if (down) Offset(middle.x, corner.y) else Offset(corner.x, middle.y)
    val shut = if (down) Offset(middle.x, corner.y + side) else Offset(corner.x + side, middle.y)
    when (ground.kind) {
        Combat.Board.Ground.Kind.OpenDoor -> {
            // Across, each leaf swings up out of the doorway; down, out to the right. Each arc runs from the leaf as it
            // stands to where it shut, at the doorway's middle.
            val back = if (down) Offset(side / 2, 0f) else Offset(0f, -side / 2)
            val leaves = listOf(hinge to if (down) 0f else 270f, shut to if (down) 270f else 180f)
            leaves.forEach { (at, from) ->
                drawLine(scheme.door, at, at + back, slab, StrokeCap.Round)
                drawArc(
                    scheme.door, startAngle = from, sweepAngle = QUARTER_TURN, useCenter = false,
                    topLeft = at - Offset(side / 2, side / 2), size = Size(side, side), style = Stroke(line),
                )
            }
        }
        Combat.Board.Ground.Kind.ClosedDoor -> drawLine(scheme.door, hinge, shut, slab)
        Combat.Board.Ground.Kind.LockedDoor -> {
            drawLine(scheme.door, hinge, shut, slab)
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
