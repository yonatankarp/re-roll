package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.content.ListAdventures

/** A listing of the tests' [adventures], by id, which may change between listings; it counts how often it is listed. */
class Shelving(vararg adventures: String) : ListAdventures {
    val adventures = adventures.toMutableList()
    var listed = 0
        private set

    override fun invoke(): List<AdventureCard> {
        listed++
        return adventures.map(::cardOf)
    }

    override fun rootsOutside(): List<String> = emptyList()
}
