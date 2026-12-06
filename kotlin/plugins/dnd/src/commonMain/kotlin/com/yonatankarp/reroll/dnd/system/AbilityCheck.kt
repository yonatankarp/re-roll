package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.d20
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

/**
 * The [check] made by this creature: one d20, plus its bonus for the check, a character's from its build and a
 * monster's from its stat block. It rolls two and keeps the higher when an effect gives its checks Advantage, and the
 * lower when it is Poisoned or Frightened of something it can see in [state], when it makes a Strength or Dexterity
 * check in armour it isn't trained with, and when it makes a Stealth check in armour that hampers stealth.
 */
internal fun Actor.rollCheck(
    check: DndCheck,
    state: DndState,
    rulebook: Rulebook,
    dice: Dice,
): DndEvent.RollReported {
    val (ability, skill) = when (check) {
        is DndCheck.OfSkill -> check.skill.ability to check.skill
        is DndCheck.OfAbility -> check.ability to null
    }
    val armour = armourWorn(rulebook)
    val build = build
    val hampered = build != null && ability in UNTRAINED_ARMOUR_HAMPERS && build.untrainedIn(armour)
    val heard = skill == Skill.Stealth && armour.any { it.hampersStealth }
    val advantage = effects.any { it.what == ActiveEffect.What.Changes(Modifier.AdvantageOnChecks) }
    val disadvantage = has(Condition.Poisoned) || frightenedInSight(state) || hampered || heard
    val natural = dice.d20(Edge.of(advantage, disadvantage), rerollOnes = false, thirdDie = false).natural
    val bonus = checkBonus(ability, skill, rulebook)
    return DndEvent.RollReported(id, natural, natural.value + bonus, DndEvent.RollReported.Against.Check(check.dc))
}

/** A check made in a fight: what it gave, and whether it succeeded. */
internal class CheckInAFight(val events: List<Occurrence<DndEvent>>, val success: Boolean)

/** [actor]'s [check] in a fight: the roll, then the end of the Help that gave it Advantage, if any. */
internal fun DndState.checkedInAFight(actor: Actor, check: DndCheck, rulebook: Rulebook, dice: Dice): CheckInAFight {
    val rolled = actor.rollCheck(check, this, rulebook, dice)
    val helped = actor.effects.any {
        it.source == HELP_SOURCE && it.what == ActiveEffect.What.Changes(Modifier.AdvantageOnChecks)
    }
    val spent = if (helped) listOf(Occurrence.Own(DndEvent.EffectEnded(actor.id, HELP_SOURCE, null))) else emptyList()
    return CheckInAFight(listOf(Occurrence.Own(rolled)) + spent, rolled.success)
}

/**
 * What [this] creature adds to a check of [ability] with [skill]: a character's ability modifier and proficiency bonus
 * with a skill it has (twice it with expertise), a monster's ability modifier, and 2 less for each level of Exhaustion.
 */
internal fun Actor.checkBonus(ability: Ability, skill: Skill?, rulebook: Rulebook): Int {
    val build = build
    val bonus = if (build != null) checkBonus(build, ability, skill) else statBlock(rulebook).stats().abilities[ability].modifier
    return bonus - EXHAUSTION_PENALTY * exhaustion.levels
}

/** The ability's modifier, and the proficiency bonus with a skill the character has (twice it with expertise). */
private fun checkBonus(build: CharacterBuild, ability: Ability, skill: Skill?): Int {
    val proficient = skill != null && skill in build.skills
    val proficiency = when {
        !proficient -> 0
        skill in build.expertise -> 2 * build.proficiency
        else -> build.proficiency
    }
    return build.abilities[ability].modifier + proficiency
}

private const val EXHAUSTION_PENALTY = 2

private val UNTRAINED_ARMOUR_HAMPERS = setOf(Ability.Strength, Ability.Dexterity)
