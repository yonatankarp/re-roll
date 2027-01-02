package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.character.Invocation
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A feature as its file holds it: its [name], what it does all the time, the [uses] it counts, if any, the ways it can
 * be used on a turn and the variants a character picks one of, by their ids, each in the order written, the spells it
 * always gives from each level, by id, the feature whose pick it [follows], if any, so asks for none of its own, its
 * rules [text], how much of it the rules play ([automation]), what a character needs to take it as a class's option,
 * what taking it [asks] besides, what picking each variant asks, by the variant's id, and the pool whose uses cast its
 * spells without a slot ([freeCasts]), as Favored Enemy's Hunter's Mark, if any, and the character level it [starts] at.
 */
class FeatureEntry(
    override val id: ContentId,
    override val replaces: ContentId?,
    override val library: List<String>,
    val name: String,
    passives: List<Passive>,
    val uses: Feature.Uses?,
    activations: List<Feature.Activation>,
    variants: Map<String, Feature.Variant>,
    spells: Map<Level, List<ContentId>>,
    val follows: ContentId?,
    val text: String,
    val automation: Automation,
    val prerequisite: Invocation.Prerequisite,
    asks: List<SpellChoice>,
    variantAsks: Map<String, List<VariantChoice>>,
    val freeCasts: Pool? = null,
    val starts: Level = Level.of(1),
) : DndEntry {
    val asks: List<SpellChoice> = asks.toList()

    val variantAsks: Map<String, List<VariantChoice>> = variantAsks.mapValues { (_, choices) -> choices.toList() }

    val passives: List<Passive> = passives.toList()

    val activations: List<Feature.Activation> = activations.toList()

    val variants: Map<String, Feature.Variant> = variants.toMap()

    val spells: Map<Level, List<ContentId>> = spells.mapValues { (_, ids) -> ids.toList() }

    override val references: List<ContentId> get() = spells.values.flatten()

    /** Whether its content only tells what it does, which the rules play none of. */
    val tells: Boolean get() = automation == Automation.Text

    /** How much of a feature the rules play, as its file says: all of it, some of it, or none, its text only. */
    enum class Automation { Full, Partial, Text }
}
