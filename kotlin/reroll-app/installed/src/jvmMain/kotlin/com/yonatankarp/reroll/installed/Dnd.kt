package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.dnd.rulebook.Assembled
import com.yonatankarp.reroll.dnd.rulebook.assembled
import com.yonatankarp.reroll.dnd.rulebook.issues
import com.yonatankarp.reroll.dnd.save.DndRecords
import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.yaml.DndFiles
import java.nio.file.Path

/** Where the D&D adventures and the rules they play are, under the repository: the plugins the game ships. */
const val DND_PLUGINS = "plugins"

/**
 * The D&D adventures in the plugins under [roots] of [storage]: D&D read from its own files, each run played by the
 * rulebook its content puts together, saved through that rulebook's records and shown in its content's words, with the
 * clues found and the foes defeated and levels gained its ending counts; or refused for what keeps the content from
 * playing.
 */
fun dndAdventures(storage: Path, roots: List<String>): ContentSource =
    installed(storage, roots, DndSystem.DEFINITION, DndFiles, DndFiles) { id, adventure, content ->
        when (val assembled = assembled(content.entries, adventure)) {
            is Assembled.Built -> assembled.rulebook.let { Bound.Ready(DndSystem(it), DndRecords(it), CompletedDndView(DndView(it, LibraryWords(content.library)))) }
            is Assembled.Refused -> Bound.Refused(assembled.issues(id))
        }
    }
