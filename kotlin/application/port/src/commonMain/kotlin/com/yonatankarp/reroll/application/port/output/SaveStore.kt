package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.Saved

/** Where saved runs are kept, each under its name, as the text their format wrote. */
interface SaveStore {
    /** [text] kept under [name], in place of whatever was kept there, or why it could not be. */
    fun write(name: SaveName, text: SavedText): Saved

    /** The text kept under [name], that nothing is, or why it could not be read. */
    fun read(name: SaveName): Read

    /** What came of reading the text kept under a name. */
    sealed interface Read {
        /** The [text] kept under the name. */
        data class Found(val text: SavedText) : Read

        /** Nothing is kept under the name. */
        data object Missing : Read

        /** What is kept under the name cannot be read, as the store [said]. */
        data class NotRead(val said: String) : Read
    }
}
