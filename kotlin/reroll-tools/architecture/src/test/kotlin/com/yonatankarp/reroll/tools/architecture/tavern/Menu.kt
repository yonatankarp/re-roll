package com.yonatankarp.reroll.tools.architecture.tavern

/** A class whose companion makes it. */
class Menu private constructor() {
    companion object {
        fun ofTheDay(): Menu = Menu()
    }
}
