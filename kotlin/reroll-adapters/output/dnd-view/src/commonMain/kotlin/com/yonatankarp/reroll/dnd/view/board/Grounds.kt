package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.dnd.grid.ground.Light
import com.yonatankarp.reroll.dnd.sight.lightAt
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.application.port.input.shown.Combat.Board.Ground.Kind as GroundKind
import com.yonatankarp.reroll.dnd.state.Combat as Fight

/**
 * The board a fight is fought on: its squares, its walls, the ground that is not plain open ground, each kind in
 * reading order (its light as it falls now, a spell's among it, and Bright Light a spell sheds where the ground has
 * less marked lit), the squares that answer the decision asked, and, on a map cropped from a picture, the squares of it the party has ever seen, each as seen now.
 */
internal object Grounds {
    // shortcut: no battle map or risky squares: the map's picture and crop are not kept (#284 R2), and the walks'
    // Opportunity Attacks are the rules' own (#284 R1).
    fun of(fight: Fight, state: DndState, spots: List<Combat.Board.Spot>): Combat.Board {
        val terrain = fight.terrain
        val squares = (0 until terrain.grid.height).flatMap { y -> (0 until terrain.grid.width).map { x -> Square(x, y) } }
        val light = squares.associateWith(state::lightAt)
        fun lit(shown: Light) = squares.filterTo(mutableSetOf()) { light.getValue(it) == shown }
        val ground = listOf(
            GroundKind.Difficult to terrain.difficult,
            GroundKind.HalfCover to terrain.half,
            GroundKind.ThreeQuartersCover to terrain.threeQuarters,
            GroundKind.Water to terrain.shallow,
            GroundKind.DeepWater to terrain.deep,
            GroundKind.Dim to lit(Light.Dim),
            GroundKind.Dark to lit(Light.Dark),
            GroundKind.Lit to lit(Light.Bright).filterTo(mutableSetOf()) { terrain.light(it) != Light.Bright },
        ).flatMap { (kind, squares) -> squares.inReadingOrder().map { Combat.Board.Ground(it.shown, kind) } }
        return Combat.Board(
            columns = terrain.grid.width,
            rows = terrain.grid.height,
            map = null,
            walls = terrain.walls.squares.inReadingOrder().map { it.shown }.toSet(),
            ground = ground,
            risky = emptySet(),
            spots = spots,
            fog = fight.picture?.let { fogOf(it, fight, state) },
        )
    }

    // shortcut: every square seen once counts as seen now, as what the party sees now is the rules' own; read it once
    // the rules show it (#284 R1).
    private fun fogOf(picture: Picture, fight: Fight, state: DndState): Combat.Board.Fog {
        val revealed = state.revealed[picture.id].orEmpty()
            .map { (it.x - picture.corner.x) to (it.y - picture.corner.y) }
            .filter { (x, y) -> x >= 0 && y >= 0 && Square(x, y) in fight.terrain.grid }
            .map { (x, y) -> Square(x, y) }
        val shown = revealed.inReadingOrder().map { it.shown }.toSet()
        return Combat.Board.Fog(shown, shown)
    }
}

private val Square.shown: Combat.Square get() = Combat.Square(x, y)

private fun Collection<Square>.inReadingOrder(): List<Square> = sortedWith(compareBy({ it.y }, { it.x }))
