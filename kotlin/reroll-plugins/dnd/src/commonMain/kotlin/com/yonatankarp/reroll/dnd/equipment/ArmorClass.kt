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
    val held = if (shield != null && training.shields) shield.bonus else 0
    return worn + held
}

private const val UNARMORED = 10
