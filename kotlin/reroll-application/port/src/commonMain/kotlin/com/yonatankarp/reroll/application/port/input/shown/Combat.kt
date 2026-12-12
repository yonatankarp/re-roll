package com.yonatankarp.reroll.application.port.input.shown

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * A fight going on, as the rule system shows it: its [title], such as the round it is in, the [fighters] in the order
 * they take their turns, and the [board] they stand on, none for a fight fought without one. Every fighter's square is
 * on the board. Its lists are kept as they are now whatever becomes of those given.
 */
@ConsistentCopyVisibility
data class Combat private constructor(val title: String, val fighters: List<Fighter>, val board: Board?) {
    init {
        val off = fighters.mapNotNull { it.square }.filterNot { board != null && board.holds(it) }
        require(off.isEmpty()) { "Fighters stand off the board: $off" }
    }

    /**
     * One of those in the fight: its [id], its [name], the [side] it fights on, whether it is the one whose turn it is
     * ([acting]), the rule system's words for how it stands ([details], such as its hit points or a condition), the
     * [square] it stands on, none while it is off the board, and its token's [picture], none to draw its initials.
     */
    @ConsistentCopyVisibility
    data class Fighter private constructor(
        val id: ActorId,
        val name: String,
        val side: Side,
        val acting: Boolean,
        val details: List<String>,
        val square: Square?,
        val picture: PicturePath?,
    ) {
        companion object {
            operator fun invoke(
                id: ActorId,
                name: String,
                side: Side,
                acting: Boolean,
                details: List<String>,
                square: Square?,
                picture: PicturePath?,
            ): Fighter = Fighter(id, name, side, acting, details.toList(), square, picture)
        }
    }

    /** The side a fighter is on, as the player sees it. */
    enum class Side {
        /** The player's, or with them. */
        Ally,

        /** Against the player. */
        Enemy,
    }

    /** A square of a board, counted from 0 at its top left, across ([x]) and down ([y]). */
    data class Square(val x: Int, val y: Int) {
        init {
            require(x >= 0 && y >= 0) { "A square is counted from 0, not ($x, $y)" }
        }
    }

    /**
     * The squares a fight is fought on, [columns] across and [rows] down, drawn on a battle [map] or else as a bare
     * grid: the squares no one can enter ([walls]), the [ground] that is not plain open ground, and the squares the player
     * could walk to only by giving a foe an Opportunity Attack ([risky]). Every square named is on the board.
     */
    @ConsistentCopyVisibility
    data class Board private constructor(
        val columns: Int,
        val rows: Int,
        val map: BattleMap?,
        val walls: Set<Square>,
        val ground: List<Ground>,
        val risky: Set<Square>,
    ) {
        init {
            require(columns > 0 && rows > 0) { "A board is at least one square, not $columns by $rows" }
            val off = (walls + ground.map { it.square } + risky).filterNot(::holds)
            require(off.isEmpty()) { "Squares off a board of $columns by $rows: $off" }
        }

        /** Whether [square] is one of the board's. */
        fun holds(square: Square): Boolean = square.x < columns && square.y < rows

        /** A square whose ground is of a [kind] that is not plain open ground. */
        data class Ground(val square: Square, val kind: Kind) {
            /** What a square's ground is. */
            enum class Kind {
                /** Costing double to walk over. */
                Difficult,

                /** Giving half cover. */
                HalfCover,

                /** Giving three-quarters cover. */
                ThreeQuartersCover,

                /** Water to swim in. */
                Water,

                /** In dim light. */
                Dim,

                /** In darkness. */
                Dark,

                /** In bright light some source casts, such as a torch or a spell. */
                Lit,
            }
        }

        /** The [picture] a board is drawn on, cropped to the part its squares cover ([crop], in the picture's pixels). */
        data class BattleMap(val picture: PicturePath, val crop: Crop) {
            /** A part of a picture: [width] by [height] pixels from [x] across and [y] down. */
            data class Crop(val x: Int, val y: Int, val width: Int, val height: Int) {
                init {
                    require(x >= 0 && y >= 0 && width > 0 && height > 0) { "Not a part of a picture: $width by $height at ($x, $y)" }
                }
            }
        }

        companion object {
            operator fun invoke(
                columns: Int,
                rows: Int,
                map: BattleMap?,
                walls: Set<Square>,
                ground: List<Ground>,
                risky: Set<Square>,
            ): Board = Board(columns, rows, map, walls.toSet(), ground.toList(), risky.toSet())
        }
    }

    companion object {
        operator fun invoke(title: String, fighters: List<Fighter>, board: Board?): Combat = Combat(title, fighters.toList(), board)
    }
}
