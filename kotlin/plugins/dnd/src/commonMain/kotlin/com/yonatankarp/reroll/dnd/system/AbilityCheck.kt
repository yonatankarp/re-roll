package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.d20
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.dice.Dice

/**
 * The [check] made by this creature playing [build] and wearing [armour]: one d20, plus its bonus for the check. It
 * rolls two and keeps the lower when it is Poisoned or Frightened of something it can see in [state], when it makes a
 * Strength or Dexterity check in armour it isn't trained with, and when it makes a Stealth check in armour that
 * hampers stealth.
 */
internal fun Actor.rollCheck(
    build: CharacterBuild,
    armour: List<Armor>,
    check: DndCheck,
    state: DndState,
    dice: Dice,
): DndEvent.RollReported {
    val (ability, skill) = when (check) {
        is DndCheck.OfSkill -> check.skill.ability to check.skill
        is DndCheck.OfAbility -> check.ability to null
    }
    val hampered = ability in UNTRAINED_ARMOUR_HAMPERS && build.untrainedIn(armour)
    val heard = skill == Skill.Stealth && armour.any { it.hampersStealth }
    val disadvantage = has(Condition.Poisoned) || frightenedInSight(state) || hampered || heard
    val natural = dice.d20(Edge.of(advantage = false, disadvantage), rerollOnes = false, thirdDie = false).natural
    return DndEvent.RollReported(
        id, natural, natural.value + checkBonus(build, ability, skill), DndEvent.RollReported.Against.Check(check.dc),
    )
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

private val UNTRAINED_ARMOUR_HAMPERS = setOf(Ability.Strength, Ability.Dexterity)
