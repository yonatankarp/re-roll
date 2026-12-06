package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.save.SaveName

/** Where saved runs are kept, each under its name, as the text their format wrote. */
interface SaveStore {
    /** [text] kept under [name], in place of whatever was kept there. */
    fun write(name: SaveName, text: SavedText)

    /** The text kept under [name], or none when nothing is. */
    fun read(name: SaveName): SavedText?
}
