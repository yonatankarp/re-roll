package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.Saved
import com.yonatankarp.reroll.application.port.output.SaveStore

/**
 * Saves kept in memory, each under its name, the last written under a name in place of the one before. It counts its
 * writes and reads.
 */
internal class SaveChest : SaveStore {
    private val kept = mutableMapOf<SaveName, SavedText>()

    /** The name of every save kept. */
    val names: Set<SaveName> get() = kept.keys.toSet()
    var written = 0
        private set
    var read = 0
        private set

    override fun write(name: SaveName, text: SavedText): Saved {
        written++
        kept[name] = text
        return Saved.Kept
    }

    override fun read(name: SaveName): SaveStore.Read {
        read++
        return kept[name]?.let(SaveStore.Read::Found) ?: SaveStore.Read.Missing
    }
}
