package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A feature as its file holds it: its [name], what it does all the time, the [uses] it counts, if any, the ways it can
 * be used on a turn and the variants a character picks one of, by their ids, each in the order written, the spells it
 * always gives from each level, by id, whether it [follows] another feature's pick, so asks for none of its own, and its
 * rules [text].
 */
class FeatureEntry(
    override val id: ContentId,
    override val replaces: ContentId?,
    val name: String,
    passives: List<Passive>,
    val uses: Feature.Uses?,
    activations: List<Feature.Activation>,
    variants: Map<String, Feature.Variant>,
    spells: Map<Level, List<ContentId>>,
    val follows: Boolean,
    val text: String,
) : DndEntry {
    val passives: List<Passive> = passives.toList()

    val activations: List<Feature.Activation> = activations.toList()

    val variants: Map<String, Feature.Variant> = variants.toMap()

    val spells: Map<Level, List<ContentId>> = spells.mapValues { (_, ids) -> ids.toList() }

    override val references: List<ContentId> get() = spells.values.flatten()
}
