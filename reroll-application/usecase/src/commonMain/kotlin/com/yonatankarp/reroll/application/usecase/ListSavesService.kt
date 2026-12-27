package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.ListSaves
import com.yonatankarp.reroll.application.port.input.save.ListedSave
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.port.output.SaveStore
import kotlin.time.Instant

/**
 * [ListSaves] from what [saves] keeps, each save by the card of its adventure as [content] lists it now: the newest
 * first, then those kept with no card or whose card cannot be read, each group in the order of their adventures'
 * ids and their names, the last first. A save whose card cannot be read is listed as kept with none when its text
 * reads, since it may still load, and as damaged when its text does not either. A run's earlier autosave is told as
 * one, and the autosave of the run being played, when one is, as its current one.
 */
class ListSavesService(private val content: ContentSource, private val saves: SaveStore) : ListSaves {
    override operator fun invoke(playing: Session?): List<ListedSave> {
        val listedSaves = saves.list()
        if (listedSaves.isEmpty()) return emptyList()
        val adventures = content.adventures().associateBy { it.id }
        val cardOf = { name: SaveName -> adventures[name.adventure] ?: AdventureCard(name.adventure, name.adventure.value, null, null, null) }
        val current = playing?.let { autosaveOf(it.adventure, it.seed) }
        val kept = { name: SaveName, card: SaveCard? -> ListedSave.Kept(name, cardOf(name), card, isEarlierAutosave(name), name == current) }
        return listedSaves.map { listed ->
            when (listed) {
                is SaveStore.Listed.Carded -> kept(listed.name, listed.card)
                is SaveStore.Listed.Bare -> kept(listed.name, null)
                is SaveStore.Listed.Unreadable -> when (val read = saves.read(listed.name)) {
                    is SaveStore.Read.Found -> kept(listed.name, null)
                    SaveStore.Read.Missing -> ListedSave.Damaged(listed.name, listed.said)
                    is SaveStore.Read.NotRead -> ListedSave.Damaged(listed.name, read.said)
                }
            }
        }.sortedWith(NEWEST_FIRST)
    }

    private companion object {
        val NEWEST_FIRST: Comparator<ListedSave> = compareBy<ListedSave, Instant?>(nullsLast(reverseOrder())) { save ->
            when (save) {
                is ListedSave.Kept -> save.card?.savedAt
                is ListedSave.Damaged -> null
            }
        }.thenByDescending { it.name.adventure.value }.thenByDescending { it.name.name }
    }
}
