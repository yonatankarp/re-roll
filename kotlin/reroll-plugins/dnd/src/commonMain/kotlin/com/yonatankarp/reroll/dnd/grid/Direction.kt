package com.yonatankarp.reroll.dnd.grid

/** The eight ways to a neighbouring square, clockwise from north, which is up the map. */
enum class Direction(internal val dx: Int, internal val dy: Int) {
    North(0, -1),
    NorthEast(1, -1),
    East(1, 0),
    SouthEast(1, 1),
    South(0, 1),
    SouthWest(-1, 1),
    West(-1, 0),
    NorthWest(-1, -1),
    ;

    companion object {
        /** The way from [origin] to its neighbour [aim]; null when [aim] is no neighbour of it. */
        fun between(origin: Square, aim: Square): Direction? =
            entries.find { origin.x + it.dx == aim.x && origin.y + it.dy == aim.y }
    }
}
