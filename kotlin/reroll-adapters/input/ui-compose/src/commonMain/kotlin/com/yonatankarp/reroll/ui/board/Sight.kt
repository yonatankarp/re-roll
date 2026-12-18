package com.yonatankarp.reroll.ui.board

import com.yonatankarp.reroll.application.port.input.shown.Combat

/** How a square of a board shows under its fog. */
internal enum class Sight {
    /** As it is: the party sees it now, or the board has no fog. */
    Clear,

    /** As it was: the party saw it once but does not see it now. */
    Remembered,

    /** Not at all: the party has never seen it. */
    Hidden,
}

/** How [square] shows under this board's fog. */
internal fun Combat.Board.sightOf(square: Combat.Square): Sight {
    val fog = fog ?: return Sight.Clear
    return when (square) {
        in fog.seen -> Sight.Clear
        in fog.revealed -> Sight.Remembered
        else -> Sight.Hidden
    }
}

/** Whether the party has ever seen [square], as the fog keeps it: every square where the board has no fog. */
internal fun Combat.Board.everSeen(square: Combat.Square): Boolean = fog?.let { square in it.revealed } ?: true

/**
 * The squares that answer what the player is asked and show on the board: none the party has never seen, which the list
 * still offers.
 */
internal val Combat.Board.shownSpots: List<Combat.Board.Spot> get() = spots.filter { everSeen(it.square) }
