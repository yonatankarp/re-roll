package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.formula.Formula

// The Cleric's features of plugins/rules/srd52 (features/core.yaml) through level 3, and the Life Domain's, as far as
// the rules read them.

/** The Wisdom modifier, at least 1, as Thaumaturge adds it. */
private val WISDOM_AT_LEAST_ONE = Formula(0, listOf(Formula.Term.AbilityMod(Ability.Wisdom)), 1)

/** Protector: training with Martial weapons and Heavy armour. */
val PROTECTOR = Feature.Variant(listOf(Passive.MartialTraining, Passive.ArmorTraining(setOf(Armor.Type.Heavy))))

/** Thaumaturge: the Wisdom modifier, at least 1, added to Arcana and Religion checks. */
val THAUMATURGE = Feature.Variant(
    listOf(Passive.CheckBonus(Skill.Arcana, WISDOM_AT_LEAST_ONE), Passive.CheckBonus(Skill.Religion, WISDOM_AT_LEAST_ONE)),
)

/** Divine Order: Protector or Thaumaturge, Protector when no answer picks one. */
val DIVINE_ORDER = Feature(featureId("divine-order"), "Divine Order", emptyList(), null, null, listOf(PROTECTOR, THAUMATURGE))
