package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.save.LoadRun
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.Saved
import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.application.port.output.SaveStore
import com.yonatankarp.reroll.run.start.Seed

/**
 * [LoadRun] from the texts kept in [saves], at the tables [content] opens. A save taken up that is not its run's own
 * autosave plays on from where it was kept, and the run's next autosave would write over the one kept, which may stand
 * further on: so that autosave, when it holds another run than the save, is first copied with its card to the run's
 * earlier autosave. A run keeps one earlier autosave at most, the newest of those a load would have written over, so
 * taking up a save again and again piles up nothing. Taking up the earlier autosave itself swaps the two, each with its
 * card, so the one taken up is the run's own and the next autosave writes over it, never over the other.
 */
class LoadRunService(private val content: ContentSource, private val saves: SaveStore) : LoadRun {
    override operator fun invoke(name: SaveName): Restored {
        val text = when (val read = saves.read(name)) {
            is SaveStore.Read.Found -> read.text
            SaveStore.Read.Missing -> return Restored.NoSuchSave
            is SaveStore.Read.NotRead -> return Restored.NotRead(read.said)
        }
        return when (val opened = content.open(name.adventure)) {
            is Opened.Ready -> when (val loaded = opened.table.load(text)) {
                is Loaded.Playing -> Restored.Playing(loaded.session, loaded.changed).also { keepAsideTheAutosaveOf(name, loaded.session.seed, text) }
                is Loaded.Refused -> Restored.Refused(loaded.findings)
            }
            is Opened.Refused -> Restored.Unplayable(opened.issues)
        }
    }

    // The run's own autosave is only copied, never thrown away here, so a copy kept without its card loses nothing: the
    // next autosave writes over the run's own as it always did.
    // shortcut: an autosave with no card, or one that cannot be read, is not copied and is written over; give it a card
    // of its own here if a store ever keeps saves without one.
    private fun keepAsideTheAutosaveOf(taken: SaveName, seed: Seed, text: SavedText) {
        val own = autosaveOf(taken.adventure, seed)
        val earlier = earlierAutosaveOf(taken.adventure, seed)
        val listed = saves.list()
        val card = listed.cardOf(own) ?: return
        val kept = textUnder(own)?.takeIf { it != text } ?: return
        if (taken == earlier) {
            // The own autosave goes aside first: should putting the one taken up in its place fail, the run taken up
            // is still the session's, and its next autosave keeps it.
            val takenCard = listed.cardOf(earlier) ?: return
            if (saves.write(earlier, kept, card) == Saved.Kept) saves.write(own, text, takenCard)
            return
        }
        if (listed.any { it.name == earlier } && textUnder(earlier) == kept) return
        saves.write(earlier, kept, card)
    }

    private fun List<SaveStore.Listed>.cardOf(name: SaveName): SaveCard? = firstNotNullOfOrNull { save ->
        when (save) {
            is SaveStore.Listed.Carded -> save.card.takeIf { save.name == name }
            is SaveStore.Listed.Bare, is SaveStore.Listed.Unreadable -> null
        }
    }

    private fun textUnder(name: SaveName): SavedText? = when (val read = saves.read(name)) {
        is SaveStore.Read.Found -> read.text
        SaveStore.Read.Missing, is SaveStore.Read.NotRead -> null
    }
}
