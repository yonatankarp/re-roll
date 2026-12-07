package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.Saved
import com.yonatankarp.reroll.application.port.output.SaveStore

/** Saves that keep nothing: every save written is [refused], and nothing is ever read. */
internal class RefusingChest(private val refused: Saved) : SaveStore {
    override fun write(name: SaveName, text: SavedText): Saved = refused

    override fun read(name: SaveName): SavedText? = null
}
