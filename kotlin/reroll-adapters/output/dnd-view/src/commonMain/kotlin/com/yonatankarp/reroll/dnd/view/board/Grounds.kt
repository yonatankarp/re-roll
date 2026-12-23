package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.application.port.input.shown.Combat.Board.Ground.Kind as GroundKind
import com.yonatankarp.reroll.dnd.state.Combat as Fight

/**
 * The board a fight is fought on: its squares, its walls, the ground that is not plain open ground, each kind in
 * reading order, and, on a map cropped from a picture, the squares of it the party has ever seen.
 */
internal object Grounds {
    // shortcut: no battle map, risky squares or spots: the map's picture and crop are not kept (#284 R2), the walks'
    // Opportunity Attacks are the rules' own (#284 R1), and the spots answer a decision the view is not given (#284 S0, S3).
    fun of(fight: Fight, state: DndState): Combat.Board {
        val terrain = fight.terrain
        val ground = listOf(
            GroundKind.Difficult to terrain.difficult,
            GroundKind.HalfCover to terrain.half,
            GroundKind.ThreeQuartersCover to terrain.threeQuarters,
            GroundKind.Dim to terrain.dim,
            GroundKind.Dark to terrain.dark,
        ).flatMap { (kind, squares) -> squares.inReadingOrder().map { Combat.Board.Ground(it.shown, kind) } }
        return Combat.Board(
            columns = terrain.grid.width,
            rows = terrain.grid.height,
            map = null,
            walls = terrain.walls.squares.inReadingOrder().map { it.shown }.toSet(),
            ground = ground,
            risky = emptySet(),
            fog = fight.picture?.let { fogOf(it, fight, state) },
        )
    }

    // shortcut: nothing seen now, as what the party sees is the rules' own (#284 R1); every square seen once shows as it was.
    private fun fogOf(picture: Picture, fight: Fight, state: DndState): Combat.Board.Fog {
        val revealed = state.revealed[picture.id].orEmpty()
            .map { (it.x - picture.corner.x) to (it.y - picture.corner.y) }
            .filter { (x, y) -> x >= 0 && y >= 0 && Square(x, y) in fight.terrain.grid }
            .map { (x, y) -> Square(x, y) }
        return Combat.Board.Fog(revealed.inReadingOrder().map { it.shown }.toSet(), emptySet())
    }
}

private val Square.shown: Combat.Square get() = Combat.Square(x, y)

private fun Collection<Square>.inReadingOrder(): List<Square> = sortedWith(compareBy({ it.y }, { it.x }))
