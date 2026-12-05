package com.yonatankarp.reroll.dnd.grid

/** A square a creature can end its move on: what getting there costs, and the squares walked through, ending on it. */
class Reach internal constructor(val square: Square, val feet: Int, val path: List<Square>)
