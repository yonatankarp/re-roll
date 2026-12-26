package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.equipment.ArmorTraining
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.equipment.WeaponTraining
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.SpellSlots
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * A class as its file holds it: its [name], which a class of a book of higher precedence may print again, its hit die,
 * the abilities it relies on most and the saving throws it gives, each in the order written, its weapon and armour
 * training, the ability it casts with, if any, and the kind of Spellcasting Focus its spells may be cast with
 * ([focus]), if it names one, the tools it gives, by id, whether its slots are Pact Magic's (a level
 * grants a feature named for it), and what each level it has data for gives, in the order written.
 */
class ClassEntry(
    override val id: ContentId,
    override val replaces: ContentId?,
    override val library: List<String>,
    val name: String,
    val hitDie: CharacterClass.HitDie,
    primaryAbilities: List<Ability>,
    savingThrows: List<Ability>,
    val weaponTraining: WeaponTraining,
    val armorTraining: ArmorTraining,
    val spellcastingAbility: Ability?,
    tools: List<ContentId>,
    levels: List<AtLevel>,
    val focus: Item.Focus? = null,
) : DndEntry {
    val primaryAbilities: List<Ability> = primaryAbilities.toList()

    val savingThrows: List<Ability> = savingThrows.toList()

    val tools: List<ContentId> = tools.toList()

    val levels: List<AtLevel> = levels.toList()

    /** Its slots are Pact Magic's: one of its levels grants the feature that gives them. */
    val pactMagic: Boolean get() = levels.any { level -> level.grants.any { it.name.endsWith(PACT_MAGIC) } }

    override val references: List<ContentId> get() = tools + levels.flatMap { it.grants }

    /**
     * What reaching [level] of the class gives: the features it grants, by id, what it asks, its spell slots and its
     * scaling numbers, as secondWind.
     */
    class AtLevel(
        val level: Level,
        grants: List<ContentId>,
        choices: List<CharacterClass.Choice>,
        stated: List<String>,
        val slots: SpellSlots,
        scaling: Map<ScalingKey, Int>,
    ) {
        val grants: List<ContentId> = grants.toList()

        val choices: List<CharacterClass.Choice> = choices.toList()

        /** The id of each choice the level states, played or not, so a choice of the same id is not asked again. */
        val stated: List<String> = stated.toList()

        val scaling: Map<ScalingKey, Int> = scaling.toMap()
    }
}

private const val PACT_MAGIC = "pact-magic"
