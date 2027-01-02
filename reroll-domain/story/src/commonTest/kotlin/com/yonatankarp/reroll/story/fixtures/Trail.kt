package com.yonatankarp.reroll.story.fixtures

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.content.ContentId

/** A rule system's check that names content of its own: following the tracks of the [quarry]. */
internal data class Trail(val quarry: ContentId) : Check {
    override val references: List<ContentId> get() = listOf(quarry)
}
