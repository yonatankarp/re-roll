package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.check.FeatureCheck
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A dungeon feature, as a secret door or a portcullis: the [check] a scene's check against it is made with, null for a
 * feature that asks none, as a barred door. It names the tool its check is made with, if any.
 */
class DungeonFeatureEntry(
    override val id: ContentId,
    override val replaces: ContentId?,
    override val library: List<String>,
    val check: FeatureCheck?,
) : DndEntry {
    override val references: List<ContentId> get() = listOfNotNull(check?.tool)
}
