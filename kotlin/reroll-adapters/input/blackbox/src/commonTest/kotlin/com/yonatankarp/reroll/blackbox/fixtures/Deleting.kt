package com.yonatankarp.reroll.blackbox.fixtures

import com.yonatankarp.reroll.application.port.input.save.DeleteSave
import com.yonatankarp.reroll.application.port.input.save.Deleted
import com.yonatankarp.reroll.application.port.input.save.SaveName

/** Deletes every save as [deleted] says, keeping each name it is asked to delete in [asked]. */
internal class Deleting(private val deleted: Deleted = Deleted.Gone, private val asked: MutableList<SaveName> = mutableListOf()) : DeleteSave {
    override fun invoke(name: SaveName): Deleted {
        asked += name
        return deleted
    }
}
