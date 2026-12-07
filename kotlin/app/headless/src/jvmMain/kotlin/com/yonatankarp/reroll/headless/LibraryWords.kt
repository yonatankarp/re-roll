package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.dnd.yaml.DndEntry
import com.yonatankarp.reroll.dnd.yaml.hero
import com.yonatankarp.reroll.dnd.yaml.name
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.library.Library

/** The words of a run's content, read from its [library]: each entry by the entry playing under its id. */
internal class LibraryWords(private val library: Library<DndEntry>) : ContentWords {
    override fun name(entry: ContentId): String? = library.entry(entry)?.name

    override fun hero(pregen: Pregen.Id): String? = library.entry(pregen.content)?.hero

    /** None yet: the files' rules text is not read into their entries, so the small print shows only the numbers. */
    override fun text(entry: ContentId): String? = null
}
