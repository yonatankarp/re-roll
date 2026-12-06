package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.d20
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.dice.Dice

/**
 * The [check] made by this creature playing [build]: one d20, or the lower of two when it is Poisoned or Frightened,
 * plus its bonus for the check.
 */
internal fun Actor.rollCheck(build: CharacterBuild, check: DndCheck, dice: Dice): DndEvent.RollReported {
    val (ability, skill) = when (check) {
        is DndCheck.OfSkill -> check.skill.ability to check.skill
        is DndCheck.OfAbility -> check.ability to null
    }
    // Out of a fight, whatever frightens the creature is taken to be in sight.
    val disadvantage = has(Condition.Poisoned) || has(Condition.Frightened)
    val natural = dice.d20(Edge.of(advantage = false, disadvantage), rerollOnes = false, thirdDie = false).natural
    return DndEvent.RollReported(id, natural, natural + checkBonus(build, ability, skill), check.dc)
}

/**
 * The ability's modifier, the proficiency bonus with a skill the character is proficient in (twice it with
 * expertise), and 2 less for each level of Exhaustion.
 */
private fun Actor.checkBonus(build: CharacterBuild, ability: Ability, skill: Skill?): Int {
    val proficient = skill != null && skill in build.skills
    val proficiency = when {
        !proficient -> 0
        skill in build.expertise -> 2 * build.proficiency
        else -> build.proficiency
    }
    return build.abilities[ability].modifier + proficiency - EXHAUSTION_PENALTY * exhaustion.levels
}

private const val EXHAUSTION_PENALTY = 2
