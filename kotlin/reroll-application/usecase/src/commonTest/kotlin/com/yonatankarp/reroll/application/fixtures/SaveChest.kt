package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.save.Deleted
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.Saved
import com.yonatankarp.reroll.application.port.output.SaveStore

/**
 * Saves kept in memory, each under its name with its card, the last written under a name in place of the one before.
 * It counts its writes, reads and listings.
 */
internal class SaveChest : SaveStore {
    private val kept = mutableMapOf<SaveName, SavedText>()
    private val cards = mutableMapOf<SaveName, SaveCard>()

    /** The name of every save kept. */
    val names: Set<SaveName> get() = kept.keys.toSet()
    var written = 0
        private set
    var read = 0
        private set
    var listed = 0
        private set

    /** The card kept with the save under [name], if any. */
    fun cardOf(name: SaveName): SaveCard? = cards[name]

    override fun write(name: SaveName, text: SavedText, card: SaveCard): Saved {
        written++
        kept[name] = text
        cards[name] = card
        return Saved.Kept
    }

    override fun read(name: SaveName): SaveStore.Read {
        read++
        return kept[name]?.let(SaveStore.Read::Found) ?: SaveStore.Read.Missing
    }

    override fun list(): List<SaveStore.Listed> {
        listed++
        return kept.keys.map { SaveStore.Listed.Carded(it, cards.getValue(it)) }
    }

    override fun delete(name: SaveName): Deleted {
        kept -= name
        cards -= name
        return Deleted.Gone
    }
}
