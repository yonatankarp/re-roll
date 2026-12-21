package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.play.Saved
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.save.Deleted
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName

/**
 * Where saved runs are kept, each under its name, as the text their format wrote, with the card it shows beside it,
 * so the saves are listed without their texts being read as runs.
 */
interface SaveStore {
    /** [text] kept under [name] with its [card], in place of whatever was kept there, or why it could not be. */
    fun write(name: SaveName, text: SavedText, card: SaveCard): Saved

    /** The text kept under [name], that nothing is, or why it could not be read. */
    fun read(name: SaveName): Read

    /** Every save kept, each once, with its card, in no particular order. */
    fun list(): List<Listed>

    /** Whatever is kept under [name] thrown away, its card with it, or why it could not be. */
    fun delete(name: SaveName): Deleted

    /** What came of reading the text kept under a name. */
    sealed interface Read {
        /** The [text] kept under the name. */
        data class Found(val text: SavedText) : Read

        /** Nothing is kept under the name. */
        data object Missing : Read

        /** What is kept under the name cannot be read, as the store [said]. */
        data class NotRead(val said: String) : Read
    }

    /** A save kept, by the [name] it is kept under, as the list of what is kept gives it. */
    sealed interface Listed {
        val name: SaveName

        /** The save shows [card]. */
        data class Carded(override val name: SaveName, val card: SaveCard) : Listed

        /** The save was kept with no card. */
        data class Bare(override val name: SaveName) : Listed

        /** The save's card cannot be read, as the store [said]. */
        data class Unreadable(override val name: SaveName, val said: String) : Listed
    }
}
