package com.yonatankarp.reroll.dnd.equipment

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores

/**
 * The Armor Class of a creature wearing [armor] ([unarmored], 10 unless an effect says otherwise, plus its Dexterity
 * modifier without any) and holding [shield], which adds its bonus only with [training] in shields.
 */
fun armorClass(
    abilities: AbilityScores,
    armor: Armor?,
    shield: Shield?,
    training: ArmorTraining,
    unarmored: Int = UNARMORED,
): Int {
    val dexterity = abilities[Ability.Dexterity].modifier
    val worn = armor?.armorClass(dexterity) ?: (unarmored + dexterity)
    return worn + held(shield, training)
}

/**
 * The Armor Class of a creature wearing no armour that works it out as [base] plus the modifiers of [added], as
 * Unarmored Defense's, and holding [shield], as [armorClass] has it.
 */
fun armorClassWithout(
    abilities: AbilityScores,
    base: Int,
    added: List<Ability>,
    shield: Shield?,
    training: ArmorTraining,
): Int = base + added.sumOf { abilities[it].modifier } + held(shield, training)

private fun held(shield: Shield?, training: ArmorTraining): Int =
    if (shield != null && training.shields) shield.bonus else 0

private const val UNARMORED = 10
