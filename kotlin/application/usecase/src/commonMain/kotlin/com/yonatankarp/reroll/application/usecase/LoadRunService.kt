package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.save.LoadRun
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.application.port.output.SaveStore

/** [LoadRun] from the texts kept in [saves], at the tables [content] opens. */
class LoadRunService(private val content: ContentSource, private val saves: SaveStore) : LoadRun {
    override operator fun invoke(name: SaveName): Restored {
        val text = when (val read = saves.read(name)) {
            is SaveStore.Read.Found -> read.text
            SaveStore.Read.Missing -> return Restored.NoSuchSave
            is SaveStore.Read.NotRead -> return Restored.NotRead(read.said)
        }
        return when (val opened = content.open(name.adventure)) {
            is Opened.Ready -> when (val loaded = opened.table.load(text)) {
                is Loaded.Playing -> Restored.Playing(loaded.session)
                is Loaded.Refused -> Restored.Refused(loaded.findings)
            }
            is Opened.Refused -> Restored.Unplayable(opened.issues)
        }
    }
}
