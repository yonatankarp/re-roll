package com.yonatankarp.reroll.application.port.input.library

/** The library's books. */
interface ListBooks {
    /** Every book the game has, the books shipped with its rules first, then the player's by title. */
    fun list(): List<ShelvedBook>
}
