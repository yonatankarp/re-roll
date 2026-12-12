package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.content.ListAdventures

/**
 * A listing of the adventures that throws what it [said] rather than list them, as an unreadable disk would, until it
 * is [mended]; then it lists what [listing] lists. It counts each time it is asked.
 */
class BrokenListing(private val said: String, private val listing: ListAdventures = aShelfOf(THE_OLD_ROAD)) : ListAdventures {
    var mended = false
    var asked = 0
        private set

    override fun invoke(): List<AdventureCard> {
        asked++
        if (!mended) throw IllegalStateException(said)
        return listing()
    }

    override fun rootsOutside(): List<String> = listing.rootsOutside()
}
