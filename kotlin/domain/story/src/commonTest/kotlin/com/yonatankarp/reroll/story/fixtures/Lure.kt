package com.yonatankarp.reroll.story.fixtures

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.system.SystemEffect

/** A rule system's effect that names content of its own: the foes it lures to the party, in the order it calls them. */
internal data class Lure(val foes: List<ContentId>) : SystemEffect {
    override val references: List<ContentId> get() = foes
}
