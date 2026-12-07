package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.Saved
import com.yonatankarp.reroll.application.port.output.SaveStore

/** Saves that keep nothing: every save written is [refused], and every one read is [unread]. */
internal class RefusingChest(
    private val refused: Saved = Saved.NotKept("the disk is full"),
    private val unread: SaveStore.Read = SaveStore.Read.Missing,
) : SaveStore {
    override fun write(name: SaveName, text: SavedText): Saved = refused

    override fun read(name: SaveName): SaveStore.Read = unread
}
