package com.yonatankarp.reroll.application.save

import com.yonatankarp.reroll.application.content.ContentSource
import com.yonatankarp.reroll.application.content.Opened
import com.yonatankarp.reroll.application.play.Loaded

/**
 * A saved run taken up again: the text kept under [the name][invoke] is read, and only when there is one is the
 * adventure the name gives opened and the run loaded at its table.
 */
class LoadRun(private val content: ContentSource, private val saves: SaveStore) {
    operator fun invoke(name: SaveName): Restored {
        val text = saves.read(name) ?: return Restored.NoSuchSave
        return when (val opened = content.open(name.adventure)) {
            is Opened.Ready -> when (val loaded = opened.table.load(text)) {
                is Loaded.Playing -> Restored.Playing(loaded.session)
                is Loaded.Refused -> Restored.Refused(loaded.findings)
            }
            is Opened.Refused -> Restored.Unplayable(opened.issues)
        }
    }
}
