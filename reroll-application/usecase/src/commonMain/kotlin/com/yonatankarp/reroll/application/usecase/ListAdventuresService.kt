package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import com.yonatankarp.reroll.application.port.output.ContentSource

/**
 * [ListAdventures] over [content]: its cards in the order of their titles, letter by letter as written, so capitals
 * come before small letters; adventures of one title in the order of their ids. Its roots outside are the content's.
 */
class ListAdventuresService(private val content: ContentSource) : ListAdventures {
    override operator fun invoke(): List<AdventureCard> =
        content.adventures().sortedWith(compareBy<AdventureCard> { it.title }.thenBy { it.id.value })

    override fun rootsOutside(): List<String> = content.rootsOutside()
}
