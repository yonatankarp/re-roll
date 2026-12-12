package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.d20
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.sight.frightenedInSight
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

/** A check made: the use a feature spent to rescue it, if one did, and the roll reported. */
internal class RolledCheck(val spent: DndEvent.ResourceSpent?, val report: DndEvent.RollReported) {
    val events: List<Occurrence<DndEvent>> get() = listOfNotNull(spent, report).map { Occurrence.Own(it) }
}

/**
 * The [check] made by this creature: one d20, plus its bonus for the check, a character's from its build and a
 * monster's from its stat block. It rolls two and keeps the higher when an effect gives its checks Advantage, or those of
 * the check's ability, as Rage does Strength's, or a feature does with its skill, and the lower when it is Poisoned or Frightened of something it can see in [state], when
 * it makes a Strength or Dexterity check in armour it isn't trained with, and when it makes a Stealth check in armour
 * that hampers stealth. A failed check may then be rescued by a feature, as Tactical Mind.
 */
internal fun Actor.rollCheck(
    check: DndCheck,
    state: DndState,
    rulebook: Rulebook,
    dice: Dice,
    made: DndEvent.RollReported.Against.Check.Made = check.made,
): RolledCheck {
    val (ability, skill) = when (check) {
        is DndCheck.OfSkill -> check.skill.ability to check.skill
        is DndCheck.OfAbility -> check.ability to null
    }
    val armour = armourWorn(rulebook)
    val build = build
    val hampered = build != null && ability in UNTRAINED_ARMOUR_HAMPERS && build.untrainedIn(armour)
    val heard = skill == Skill.Stealth && armour.any { it.hampersStealth }
    val passives = build?.passives.orEmpty()
    val advantage = effects.any { it.what == ActiveEffect.What.Changes(Modifier.AdvantageOnChecks) } ||
        effects.any { it.modifier == Modifier.AdvantageOnChecksWith(ability) } ||
        (skill != null && Passive.AdvantageOnChecks(skill) in passives)
    val disadvantage = has(Condition.Poisoned) || frightenedInSight(state) || hampered || heard
    val natural = dice.d20(Edge.of(advantage, disadvantage), rerollOnes = false, thirdDie = false).natural
    val rolled = natural.value + checkBonus(ability, skill, rulebook)
    val rescue = rescued(rolled, check.dc.value, rulebook, dice)
    val report = DndEvent.RollReported(id, natural, rolled + rescue.bonus, DndEvent.RollReported.Against.Check(check.dc, made))
    return RolledCheck(rescue.spent, report)
}

/** What a feature added to a failed check, and the use it spent, if it spent one. */
private class Rescue(val bonus: Int, val spent: DndEvent.ResourceSpent?)

/**
 * A check of [rolled] against [dc] that failed, rescued by the first feature with a use left whose dice could make it at
 * their highest: they are rolled and added, and the use is spent only when the check now succeeds.
 */
private fun Actor.rescued(rolled: Int, dc: Int, rulebook: Rulebook, dice: Dice): Rescue {
    if (rolled >= dc) return Rescue(0, null)
    val rescue = build?.passives.orEmpty().mapNotNull { passive ->
        when (passive) {
            is Passive.RescuedCheck -> passive
            is Passive.ArmorClassInArmor, is Passive.UnarmoredDefense, Passive.ProficiencyToInitiative, Passive.SavageAttacker,
            is Passive.InspirationAfterRest, is Passive.CriticalRange, Passive.TwoWeaponFighting,
            Passive.InitiativeAdvantage, Passive.InitiativeSwap, is Passive.AdvantageOnChecks,
            is Passive.SneakAttack, is Passive.BonusTactics, Passive.JumpsByDexterity, Passive.ClimbSpeed,
            is Passive.SlotRecovery, Passive.PotentCantrip,
            is Passive.CantripRider, is Passive.CheckBonus, Passive.MartialTraining, is Passive.SlotHealing, is Passive.PreparedSpells, is Passive.FreeCasts,
            is Passive.ArmorTraining,
            is Passive.Darkvision, is Passive.Resistance, is Passive.SpeedBonus, Passive.HitPointPerLevel,
            -> null
        }
    }.firstOrNull { hasUseLeft(it.pool, rulebook) && rolled + it.dice.count * it.dice.die.sides >= dc }
        ?: return Rescue(0, null)
    val bonus = rescue.dice.roll(dice, 1)
    if (rolled + bonus < dc) return Rescue(bonus, null)
    return Rescue(bonus, DndEvent.ResourceSpent(id, Actor.Resource.of(rescue.pool.name), 1))
}

/** A check made in a fight: what it gave, its [total], and whether it succeeded. */
internal class CheckInAFight(val events: List<Occurrence<DndEvent>>, val total: Int, val success: Boolean)

/**
 * [actor]'s [check] in a fight, reported as [made]: the roll, then the end of the Help that gave it Advantage, if any.
 */
internal fun DndState.checkedInAFight(
    actor: Actor,
    check: DndCheck,
    rulebook: Rulebook,
    dice: Dice,
    made: DndEvent.RollReported.Against.Check.Made = check.made,
): CheckInAFight {
    val rolled = actor.rollCheck(check, this, rulebook, dice, made)
    val helped = actor.effects.any {
        it.source == HELP_SOURCE && it.what == ActiveEffect.What.Changes(Modifier.AdvantageOnChecks)
    }
    val spent = if (helped) listOf(Occurrence.Own(DndEvent.EffectEnded(actor.id, HELP_SOURCE, null))) else emptyList()
    return CheckInAFight(rolled.events + spent, rolled.report.total, rolled.report.success)
}

/**
 * What [this] creature adds to a check of [ability] with [skill]: a character's ability modifier, proficiency bonus with
 * a skill it has (twice it with expertise) and its features' bonuses, a monster's ability modifier, and 2 less for each
 * level of Exhaustion.
 */
fun Actor.checkBonus(ability: Ability, skill: Skill?, rulebook: Rulebook): Int {
    val build = build
    val bonus = if (build != null) checkBonus(build, ability, skill, rulebook) else statBlock(rulebook).stats().abilities[ability].modifier
    return bonus - EXHAUSTION_PENALTY * exhaustion.levels
}

/**
 * The ability's modifier, the proficiency bonus with a skill the character has (twice it with expertise), and what its
 * features add to checks with the skill, as Thaumaturge's Wisdom modifier to Arcana.
 */
private fun Actor.checkBonus(build: CharacterBuild, ability: Ability, skill: Skill?, rulebook: Rulebook): Int {
    val proficient = skill != null && skill in build.skills
    val proficiency = when {
        !proficient -> 0
        skill in build.expertise -> 2 * build.proficiency
        else -> build.proficiency
    }
    val added = build.passives.sumOf { passive ->
        when (passive) {
            is Passive.CheckBonus -> if (passive.skill == skill) passive.bonus.evaluate(numbers(rulebook)) else 0
            is Passive.ArmorClassInArmor, is Passive.UnarmoredDefense, Passive.ProficiencyToInitiative, Passive.SavageAttacker,
            is Passive.InspirationAfterRest, is Passive.CriticalRange, Passive.TwoWeaponFighting,
            Passive.InitiativeAdvantage, Passive.InitiativeSwap, is Passive.AdvantageOnChecks, is Passive.RescuedCheck,
            is Passive.SneakAttack, is Passive.BonusTactics, Passive.JumpsByDexterity, Passive.ClimbSpeed,
            is Passive.SlotRecovery, Passive.PotentCantrip,
            is Passive.CantripRider, Passive.MartialTraining, is Passive.ArmorTraining, is Passive.SlotHealing,
            is Passive.PreparedSpells, is Passive.FreeCasts,
            is Passive.Darkvision, is Passive.Resistance, is Passive.SpeedBonus, Passive.HitPointPerLevel,
            -> 0
        }
    }
    return build.abilities[ability].modifier + proficiency + added
}

private const val EXHAUSTION_PENALTY = 2

private val UNTRAINED_ARMOUR_HAMPERS = setOf(Ability.Strength, Ability.Dexterity)

/** What a check is made with, as its report tells it when nothing more is told. */
private val DndCheck.made: DndEvent.RollReported.Against.Check.Made
    get() = when (this) {
        is DndCheck.OfSkill -> DndEvent.RollReported.Against.Check.Made.WithSkill(skill)
        is DndCheck.OfAbility -> DndEvent.RollReported.Against.Check.Made.OfAbility(ability)
    }
