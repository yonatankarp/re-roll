package com.yonatankarp.reroll.dnd.view.words

import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.kernel.content.ContentId

/** What the run's content calls its entries, which the rules themselves never name: the words the player reads. */
interface ContentWords {
    /** The name of [entry]; null when the content has no such entry. */
    fun name(entry: ContentId): String?

    /** The name of the hero [pregen] plays; null when it names none, and the pregen is played under its own name. */
    fun hero(pregen: Pregen.Id): String?
}
