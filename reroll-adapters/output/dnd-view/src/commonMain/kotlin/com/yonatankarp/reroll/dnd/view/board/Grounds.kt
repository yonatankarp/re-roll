package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.dnd.grid.ground.Light
import com.yonatankarp.reroll.dnd.sight.lightAt
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.application.port.input.shown.Combat.Board.Ground.Kind as GroundKind
import com.yonatankarp.reroll.dnd.state.Combat as Fight

/**
 * The board a fight is fought on: its squares, the battle [map] it is drawn on, none for a bare grid, its walls, the
 * ground that is not plain open ground, each kind in reading order (its light as it falls now, a spell's among it, and
 * Bright Light a spell sheds where the ground has less marked lit, then the doors still standing, open, shut or
 * locked), the [risky] squares, the squares that answer the
 * decision asked, and, on a map cropped from a picture, the squares of it the party has ever seen, and of them those it
 * sees now ([seen]).
 */
internal object Grounds {
    fun of(
        fight: Fight,
        state: DndState,
        map: Combat.Board.BattleMap?,
        risky: Set<Square>,
        spots: List<Combat.Board.Spot>,
        seen: Set<Square>,
    ): Combat.Board {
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
            GroundKind.OpenDoor to doors(fight, MapObject.Door.Open),
            GroundKind.ClosedDoor to doors(fight, MapObject.Door.Closed),
            GroundKind.LockedDoor to doors(fight, MapObject.Door.Locked),
        ).flatMap { (kind, squares) -> squares.inReadingOrder().map { Combat.Board.Ground(it.shown, kind) } }
        return Combat.Board(
            columns = terrain.grid.width,
            rows = terrain.grid.height,
            map = map,
            walls = terrain.walls.squares.inReadingOrder().map { it.shown }.toSet(),
            ground = ground,
            risky = risky.inReadingOrder().map { it.shown }.toSet(),
            spots = spots,
            fog = fight.picture?.let { fogOf(it, fight, state, seen) },
        )
    }

    // The squares of the doors still standing [as] they stand.
    private fun doors(fight: Fight, standing: MapObject.Door): Set<Square> =
        fight.objects.filter { !it.destroyed && it.door == standing }.flatMapTo(mutableSetOf()) { it.of.at }

    private fun fogOf(picture: Picture, fight: Fight, state: DndState, seen: Set<Square>): Combat.Board.Fog {
        val revealed = state.revealed[picture.id].orEmpty()
            .map { (it.x - picture.corner.x) to (it.y - picture.corner.y) }
            .filter { (x, y) -> x >= 0 && y >= 0 && Square(x, y) in fight.terrain.grid }
            .map { (x, y) -> Square(x, y) }
        val onTheBoard = seen.filter { it in fight.terrain.grid }
        return Combat.Board.Fog(revealed.inReadingOrder().map { it.shown }.toSet(), onTheBoard.inReadingOrder().map { it.shown }.toSet())
    }
}

internal val Square.shown: Combat.Square get() = Combat.Square(x, y)

internal fun Collection<Square>.inReadingOrder(): List<Square> = sortedWith(compareBy({ it.y }, { it.x }))
