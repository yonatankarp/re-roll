package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.rulebook.Assembled
import com.yonatankarp.reroll.dnd.rulebook.assembled
import com.yonatankarp.reroll.dnd.rulebook.issues
import com.yonatankarp.reroll.dnd.save.DndRecords
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndPredicate
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.yaml.DndEntry
import com.yonatankarp.reroll.dnd.yaml.DndFiles
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.yaml.adventure.StoryFiles
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.content.SystemFiles
import com.yonatankarp.reroll.yaml.library.BookSections

/**
 * D&D as the game is installed with it: read from its own files, each run played by the rulebook its content puts
 * together, saved through that rulebook's records and shown in its content's words, the books' sections among them; or refused for what keeps the
 * content from playing.
 */
object InstalledDnd : InstalledSystem<DndState, DndCheck, DndEncounter, DndFrame, DndEffect, DndPredicate, DndEvent, DndResume, DndEntry> {
    override val definition = DndSystem.DEFINITION
    override val files: SystemFiles<DndEntry> = DndFiles
    override val story: StoryFiles<DndEffect, DndPredicate, DndCheck, DndEncounter> = DndFiles

    override fun bound(
        id: PluginId,
        adventure: Adventure<DndEffect, DndPredicate, DndCheck, DndEncounter>,
        content: Content.Read<DndEntry, DndEffect, DndPredicate, DndCheck, DndEncounter>,
        sections: BookSections,
    ): Bound<DndState, DndCheck, DndEncounter, DndFrame, DndEffect, DndPredicate, DndEvent, DndResume> =
        when (val assembled = assembled(content.entries, adventure, content.derived, content.library::entry)) {
            is Assembled.Built -> assembled.rulebook.let { rulebook ->
                val words = LibraryWords(content.library, content.tokens, content.portraits, content.roots.getValue(id), sections, content.classPictures, content.borrowingNone)
                Bound.Ready(DndSystem(rulebook), DndRecords(rulebook), DndView(rulebook, words), DndLinks(content, words)::of)
            }
            is Assembled.Refused -> Bound.Refused(assembled.issues(id))
        }
}
