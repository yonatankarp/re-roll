package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.spellcasting.ListedSpell
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * What one answer adds to what a build folds together over all its answers: each a plain value, nothing by default.
 * The ability increases, read with their cap, are picked out by their kind instead.
 */
data class AnswerSummary(
    /** Skills it is proficient in, with expertise or not. */
    val skills: Set<Skill> = emptySet(),
    /** Skills it has expertise in. */
    val expertise: Set<Skill> = emptySet(),
    /** Spells learned or prepared. */
    val spells: List<ListedSpell> = emptyList(),
    /** Feats taken. */
    val feats: List<Feat> = emptyList(),
    /** The variant picked of a feature that has them. */
    val variant: Feature.Variant? = null,
    /** The ability its species' spells are cast with. */
    val spellAbility: Ability? = null,
    /** Weapons whose mastery property it can use. */
    val weapons: Set<ContentId> = emptySet(),
    /** The subclass chosen, whose features its class's levels grant. */
    val subclass: Subclass? = null,
    /** The Eldritch Invocation taken. */
    val invocation: Invocation? = null,
    /** The lineage picked of its species. */
    val lineage: Feature? = null,
) {
    companion object {
        /** What an answer that adds to none of these adds. */
        val NOTHING = AnswerSummary()
    }
}
