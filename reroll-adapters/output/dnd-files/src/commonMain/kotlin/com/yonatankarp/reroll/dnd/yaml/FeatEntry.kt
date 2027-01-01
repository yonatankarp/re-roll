package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.kernel.content.ContentId

// The feat that raises one ability by 2 or two by 1, read by its name as no other key says so.
private const val ABILITY_SCORE_IMPROVEMENT = "ability-score-improvement"

/**
 * A feat as its file holds it: its [name], its [category], if the rules know it, the features it grants, by id, what it asks as it
 * is taken, each in the order written, and whether it [teachesSpells], picked between scenes, as Magic Initiate does, its rules [text], and whether it has rules of its own
 * beside its features ([ownRules]): a choice it asks, or an Ability Score Increase, the abilities its Ability Score
 * Increase may raise, and what a character needs to take it: the entries any one of which it
 * [requires], and its [prerequisite].
 */
class FeatEntry(
    override val id: ContentId,
    override val replaces: ContentId?,
    override val library: List<String>,
    val name: String,
    val category: Category?,
    grants: List<ContentId>,
    questions: List<OriginQuestion>,
    val teachesSpells: Boolean,
    val text: String,
    val ownRules: Boolean,
    abilityIncrease: Set<Ability> = emptySet(),
    requires: List<ContentId> = emptyList(),
    val prerequisite: Feat.Prerequisite = Feat.Prerequisite.NONE,
) : DndEntry {
    val abilityIncrease: Set<Ability> = abilityIncrease.toSet()

    val requires: List<ContentId> = requires.toList()

    val grants: List<ContentId> = grants.toList()

    val questions: List<OriginQuestion> = questions.toList()

    // shortcut: only this feat is repeatable, so a book's other repeatable general feat is taken once; upgrade with a
    // repeatable key in the feat format.

    /**
     * Whether it is Ability Score Improvement: two increases of any ability, taken again at every level that gives a
     * feat.
     */
    val improvesAnyAbility: Boolean get() = id.name == ABILITY_SCORE_IMPROVEMENT

    override val references: List<ContentId> get() = grants + questions.flatMap { it.references }

    /** Which feats it is among: those taken at a character's origin, a fighting style, or the rest. */
    enum class Category { Origin, General, FightingStyle, EpicBoon }
}
