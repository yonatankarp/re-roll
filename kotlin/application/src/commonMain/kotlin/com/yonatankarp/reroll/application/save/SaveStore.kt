package com.yonatankarp.reroll.application.save

import com.yonatankarp.reroll.application.play.SavedText

/** Where saved runs are kept, each under its name, as the text their format wrote. */
interface SaveStore {
    /** [text] kept under [name], in place of whatever was kept there. */
    fun write(name: SaveName, text: SavedText)

    /** The text kept under [name], or none when nothing is. */
    fun read(name: SaveName): SavedText?
}
