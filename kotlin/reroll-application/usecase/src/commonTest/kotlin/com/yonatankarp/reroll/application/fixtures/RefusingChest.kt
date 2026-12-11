package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.save.Deleted
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.Saved
import com.yonatankarp.reroll.application.port.output.SaveStore

/**
 * Saves that keep nothing: every save written is [refused], every one read is [unread], every one deleted is
 * [undeleted], and the list of them is [listed], each time it is asked for counted in [listings].
 */
internal class RefusingChest(
    private val refused: Saved = Saved.NotKept("the disk is full"),
    private val unread: SaveStore.Read = SaveStore.Read.Missing,
    private val undeleted: Deleted = Deleted.NotDeleted("the disk is read only"),
    private val listed: List<SaveStore.Listed> = emptyList(),
) : SaveStore {
    var listings = 0
        private set

    override fun write(name: SaveName, text: SavedText, card: SaveCard): Saved = refused

    override fun read(name: SaveName): SaveStore.Read = unread

    override fun list(): List<SaveStore.Listed> {
        listings++
        return listed
    }

    override fun delete(name: SaveName): Deleted = undeleted
}
