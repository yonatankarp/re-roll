package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.environment.Environment
import com.yonatankarp.reroll.kernel.content.ContentId

/** An environmental effect, as extreme cold or thin ice: the [environment] it makes, as far as the rules play it. */
class EnvironmentalEffectEntry(
    override val id: ContentId,
    override val replaces: ContentId?,
    override val library: List<String>,
    val environment: Environment,
) : DndEntry {
    override val references: List<ContentId> get() = emptyList()
}
