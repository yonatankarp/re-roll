package com.yonatankarp.reroll.tools.architecture.tavern

/** A data class with a private member and a companion. */
data class Recipe(val dish: String) {
    private fun secret(): String = dish.reversed()

    companion object {
        fun of(dish: String): Recipe = Recipe(dish.trim())
    }
}
