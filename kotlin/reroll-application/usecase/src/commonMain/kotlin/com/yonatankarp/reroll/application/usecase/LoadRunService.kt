package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.save.LoadRun
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.Saved
import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.application.port.output.SaveStore
import com.yonatankarp.reroll.run.start.Seed

/**
 * [LoadRun] from the texts kept in [saves], at the tables [content] opens. A save taken up that is not its run's own
 * autosave plays on from where it was kept, and the run's next autosave would write over the one kept, which may stand
 * further on: so that autosave, when it holds another run than the save, is first moved to a name of its own with its
 * card, and is thrown away in its turn as autosaves are.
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
                is Loaded.Playing -> Restored.Playing(loaded.session).also { moveAsideTheAutosaveOf(name, loaded.session.seed, text) }
                is Loaded.Refused -> Restored.Refused(loaded.findings)
            }
            is Opened.Refused -> Restored.Unplayable(opened.issues)
        }
    }

    // shortcut: an autosave with no card, or one that cannot be read, stays where it is and is written over; give it a
    // card of its own here if a store ever keeps saves without one.
    private fun moveAsideTheAutosaveOf(taken: SaveName, seed: Seed, text: SavedText) {
        val own = autosaveOf(taken.adventure, seed)
        val listed = saves.list()
        val card = listed.firstNotNullOfOrNull { save ->
            when (save) {
                is SaveStore.Listed.Carded -> save.card.takeIf { save.name == own }
                is SaveStore.Listed.Bare, is SaveStore.Listed.Unreadable -> null
            }
        } ?: return
        val kept = when (val read = saves.read(own)) {
            is SaveStore.Read.Found -> read.text.takeIf { it != text } ?: return
            SaveStore.Read.Missing, is SaveStore.Read.NotRead -> return
        }
        val names = listed.map { it.name }.toSet()
        val aside = generateSequence(2) { it + 1 }.map { SaveName(taken.adventure, "$seed-$it$AUTOSAVE") }.first { it !in names }
        if (saves.write(aside, kept, card) == Saved.Kept) saves.delete(own)
    }
}
