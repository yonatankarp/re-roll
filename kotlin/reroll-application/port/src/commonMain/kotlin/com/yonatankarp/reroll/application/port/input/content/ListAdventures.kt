package com.yonatankarp.reroll.application.port.input.content

/** The adventures there are to play, a card each, sorted by title, and the folders of them that are not read. */
interface ListAdventures {
    operator fun invoke(): List<AdventureCard>

    /** The folders of adventures that are links to a folder elsewhere, and so are never read: none of theirs is listed. */
    fun rootsOutside(): List<String>
}
