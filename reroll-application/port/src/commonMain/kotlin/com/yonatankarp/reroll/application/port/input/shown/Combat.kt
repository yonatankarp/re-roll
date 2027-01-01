package com.yonatankarp.reroll.application.port.input.shown

import com.yonatankarp.reroll.application.port.input.picture.Likeness
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

/**
 * A fight going on, as the rule system shows it: its [title], such as the round it is in, the [fighters] in the order
 * they take their turns, the [board] they stand on, none for a fight fought without one, and, while the player picks
 * targets one at a time or aims an area, what [picking] shows of it; while it is the player's turn, what the [turn] has
 * left, and the option that ends it ([endTurn]), none where the decision offers none. Every fighter's square is on the
 * board. Its lists are kept as they are now whatever becomes of those given.
 */
@ConsistentCopyVisibility
data class Combat private constructor(
    val title: String,
    val fighters: List<Fighter>,
    val board: Board?,
    val picking: Picking?,
    val turn: Turn?,
    val endTurn: Option.Id?,
) {
    init {
        val off = fighters.mapNotNull { it.square }.filterNot { board != null && board.holds(it) }
        require(off.isEmpty()) { "Fighters stand off the board: $off" }
    }

    /**
     * One of those in the fight: its [id], its [name], the [side] it fights on, whether it is the one whose turn it is
     * ([acting]), the rule system's words for how it stands ([details], such as its hit points or a condition), the
     * [square] it stands on, none while it is off the board, and its token's [picture], with the face in it to show,
     * none to draw its initials. While the player is asked what to do, the options of the decision aimed at it
     * ([aimedAt]; for the player's own token, those aimed at no one in particular), how many squares round it its melee
     * reaches ([reach], none where it has none to show), the [cover] it has against the player, none where it has none,
     * and, where nothing can be aimed at it now, the system's words for why ([whyNot], such as its being out of reach),
     * none where it has none to say; while the player picks targets, how many times it is [chosen] so far, 0 where it
     * is not; how much of its hit points it has left ([health], from 0 to 1, none where it has none to show), the
     * [conditions] it is under, and the [kind] of creature it is as the party first sees it, none where it has no
     * picture of its own; whether it is [dying], down with none of its hit points left and not yet dead or stable, as
     * one making death saves; and, while the player is asked whether to react to an attack that hits, such as by
     * casting Shield, the part it has in that attack ([strike]), none where it has none; and whether its token draws a
     * plain figure in place of its initials ([silhouette]), as someone whose looks no picture shows, so never beside a
     * [picture].
     */
    @ConsistentCopyVisibility
    data class Fighter private constructor(
        val id: ActorId,
        val name: String,
        val side: Side,
        val acting: Boolean,
        val details: List<String>,
        val square: Square?,
        val picture: Likeness?,
        val aimedAt: List<Option.Id>,
        val reach: Int?,
        val cover: Cover?,
        val whyNot: String?,
        val chosen: Int,
        val health: Float?,
        val conditions: List<Condition>,
        val kind: Kind?,
        val armour: String?,
        val dying: Boolean,
        val strike: Strike?,
        val silhouette: Boolean,
    ) {
        init {
            require(reach == null || reach > 0) { "A reach is at least a square, not $reach" }
            require(chosen >= 0) { "A fighter is chosen no times or more, not $chosen" }
            require(health == null || health in 0f..1f) { "What is left of a fighter's hit points is a share from 0 to 1, not $health" }
            require(!dying || health == null || health == 0f) { "A fighter dying has none of its hit points left, not $health" }
            require(!silhouette || picture == null) { "A fighter drawn as a plain figure has no picture, not ${picture?.path}" }
        }

        /** A kind of creature, such as a goblin chief, by its [name] and the [picture] the party first sees it in. */
        data class Kind(val name: String, val picture: PicturePath)

        /** The part a fighter has in an attack that hits, while the player is asked whether to react to it. */
        enum class Strike {
            /** Making the attack. */
            Attacker,

            /** The one the attack hits. */
            Target,
        }

        companion object {
            operator fun invoke(
                id: ActorId,
                name: String,
                side: Side,
                acting: Boolean,
                details: List<String>,
                square: Square?,
                picture: Likeness?,
                aimedAt: List<Option.Id> = emptyList(),
                reach: Int? = null,
                cover: Cover? = null,
                whyNot: String? = null,
                chosen: Int = 0,
                health: Float? = null,
                conditions: List<Condition> = emptyList(),
                kind: Kind? = null,
                armour: String? = null,
                dying: Boolean = false,
                strike: Strike? = null,
                silhouette: Boolean = false,
            ): Fighter = Fighter(id, name, side, acting, details.toList(), square, picture, aimedAt.toList(), reach, cover, whyNot, chosen, health, conditions.toList(), kind, armour, dying, strike, silhouette)
        }
    }

    /**
     * While the player picks targets one at a time or aims an area: the system's words for how far it has got ([said],
     * such as how many are chosen), the option that casts it ([cast]), none until it can be cast, and the one that goes
     * [back] to choosing something else.
     */
    data class Picking(val said: String, val cast: Option.Id?, val back: Option.Id)

    /**
     * What the player's turn has left: each of the things it may be spent on, as [marks] in the system's words, and the
     * [movement] left, none where the system shows none. Its marks are kept as they are now whatever becomes of those given.
     */
    @ConsistentCopyVisibility
    data class Turn private constructor(val marks: List<Mark>, val movement: Movement?) {
        /** One thing a turn may be spent on, such as an action, in the system's words ([said]), and whether it is [spent]. */
        data class Mark(val said: String, val spent: Boolean)

        /** The movement a turn has left, as a [share] of the turn's whole, from 0 to 1, and in the system's words ([said]). */
        data class Movement(val share: Float, val said: String) {
            init {
                require(share in 0f..1f) { "The movement left is a share from 0 to 1, not $share" }
            }
        }

        companion object {
            operator fun invoke(marks: List<Mark>, movement: Movement?): Turn = Turn(marks.toList(), movement)
        }
    }

    /** A condition a fighter is under, as a [mark] on its token, such as "Pr", and in the system's words ([said]), such as "Prone". */
    data class Condition(val mark: String, val said: String)

    /** The cover a fighter has against the player, as a [mark] on its token, such as "+2", and in the system's words ([said]). */
    data class Cover(val mark: String, val said: String)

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
     * grid: the squares no one can enter ([walls]), the [ground] that is not plain open ground, the squares the player
     * could walk to only by giving a foe an Opportunity Attack ([risky]), the [spots] that answer the decision the
     * player is asked, and the [fog] over what the party has not seen, none where the whole board shows. Every square
     * named is on the board.
     */
    @ConsistentCopyVisibility
    data class Board private constructor(
        val columns: Int,
        val rows: Int,
        val map: BattleMap?,
        val walls: Set<Square>,
        val ground: List<Ground>,
        val risky: Set<Square>,
        val spots: List<Spot>,
        val fog: Fog?,
    ) {
        init {
            require(columns > 0 && rows > 0) { "A board is at least one square, not $columns by $rows" }
            val spotted = spots.flatMap { it.route + it.area + it.square + it.shorter?.route.orEmpty() }
            val off = (walls + ground.map { it.square } + risky + spotted + fog?.revealed.orEmpty() + fog?.seen.orEmpty())
                .filterNot(::holds)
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

                /** Shallow water, waded through as difficult terrain. */
                Water,

                /** Deep water to swim in. */
                DeepWater,

                /** In dim light. */
                Dim,

                /** In darkness. */
                Dark,

                /** In bright light some source casts, such as a torch or a spell. */
                Lit,

                /** An open door, walked and seen through. */
                OpenDoor,

                /** A shut door, a wall until it is opened. */
                ClosedDoor,

                /** A locked door, a wall until it is forced or broken. */
                LockedDoor,
            }
        }

        /**
         * A [square] that answers the decision the player is asked: the [answers] it gives, the first to the decision
         * asked and each after it to the one that follows, such as walking there and then which square; what pointing
         * at it says ([said]); what walking there costs ([cost]), none where it costs nothing to tell; the [route]
         * walked there, square by square from the one after the player's own to it, empty where none is shown;
         * where an area is aimed there, the squares it lands on ([area]), empty where it is not; the share of the
         * turn's whole movement walking there [spends], from 0 to 1, none where the system shows none; and where a
         * shorter way there gives more Opportunity Attacks than the one walked by default (the one [route] shows), that
         * way ([shorter]), none where there is no other; and the words warning that walking there by default gives the
         * foes the party sees an Opportunity Attack, naming them ([warning]), none where it gives none.
         */
        @ConsistentCopyVisibility
        data class Spot private constructor(
            val square: Square,
            val answers: List<Option.Id>,
            val said: String,
            val cost: String?,
            val route: List<Square>,
            val area: Set<Square>,
            val spends: Float?,
            val shorter: Way?,
            val warning: String?,
        ) {
            init {
                require(answers.isNotEmpty()) { "A square answers something, not nothing at $square" }
                require(spends == null || spends in 0f..1f) { "A walk spends a share of the turn's movement from 0 to 1, not $spends" }
                require(shorter == null || shorter.answers != answers) { "A shorter way to $square answers other than the square's own" }
                require(shorter == null || shorter.route.last() == square) { "A shorter way to $square ends on it, not ${shorter?.route}" }
            }

            /**
             * Another way to a spot's square, shorter than the one walked there by default and giving more Opportunity
             * Attacks: the [answers] that take it, as a spot's; what pointing at it says ([said]); what walking it
             * costs ([cost]); the [route] walked, square by square from the one after the player's own to the spot's;
             * the share of the turn's whole movement it [spends], from 0 to 1, none where the system shows none; and
             * how many foes the party sees it gives an Opportunity Attack to ([provokes]), one or more.
             */
            @ConsistentCopyVisibility
            data class Way private constructor(
                val answers: List<Option.Id>,
                val said: String,
                val cost: String,
                val route: List<Square>,
                val spends: Float?,
                val provokes: Int,
            ) {
                init {
                    require(answers.isNotEmpty()) { "A way answers something, not nothing" }
                    require(route.isNotEmpty()) { "A way walks at least one square" }
                    require(provokes >= 1) { "A shorter way gives at least one Opportunity Attack, not $provokes" }
                    require(spends == null || spends in 0f..1f) { "A way spends a share of the turn's movement from 0 to 1, not $spends" }
                }

                companion object {
                    operator fun invoke(
                        answers: List<Option.Id>,
                        said: String,
                        cost: String,
                        route: List<Square>,
                        spends: Float?,
                        provokes: Int,
                    ): Way = Way(answers.toList(), said, cost, route.toList(), spends, provokes)
                }
            }

            companion object {
                operator fun invoke(
                    square: Square,
                    answers: List<Option.Id>,
                    said: String,
                    cost: String?,
                    route: List<Square>,
                    area: Set<Square> = emptySet(),
                    spends: Float? = null,
                    shorter: Way? = null,
                    warning: String? = null,
                ): Spot = Spot(square, answers.toList(), said, cost, route.toList(), area.toSet(), spends, shorter, warning)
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

        /**
         * What the party knows of a board: the squares it has ever seen ([revealed]), and those it sees now ([seen]).
         * A square it sees now shows as it is; one it saw once, as it was; one it never saw, not at all. Its sets are
         * kept as they are now whatever becomes of those given.
         */
        @ConsistentCopyVisibility
        data class Fog private constructor(val revealed: Set<Square>, val seen: Set<Square>) {
            companion object {
                operator fun invoke(revealed: Set<Square>, seen: Set<Square>): Fog = Fog(revealed.toSet(), seen.toSet())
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
                spots: List<Spot> = emptyList(),
                fog: Fog? = null,
            ): Board = Board(columns, rows, map, walls.toSet(), ground.toList(), risky.toSet(), spots.toList(), fog)
        }
    }

    companion object {
        operator fun invoke(
            title: String,
            fighters: List<Fighter>,
            board: Board?,
            picking: Picking? = null,
            turn: Turn? = null,
            endTurn: Option.Id? = null,
        ): Combat = Combat(title, fighters.toList(), board, picking, turn, endTurn)
    }
}
