package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.disease.Disease
import com.yonatankarp.reroll.kernel.content.ContentId

/** A disease, as Sewer Plague or Sight Rot: its [name], and the [disease] as far as the rules play it. */
class DiseaseEntry(
    override val id: ContentId,
    override val replaces: ContentId?,
    override val library: List<String>,
    val name: String,
    val disease: Disease,
) : DndEntry {
    override val references: List<ContentId> get() = emptyList()
}
