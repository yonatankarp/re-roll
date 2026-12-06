package com.yonatankarp.reroll.tools.architecture.tavern

/** A type parameter with no bound of its own, and a star projection. */
class Tray<Dish>(val dishes: List<Dish>) {
    fun holdsAsMuchAs(other: Tray<*>): Boolean = dishes.size == other.dishes.size
}
