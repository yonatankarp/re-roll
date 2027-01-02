package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.grid.ground.LightSensitivity
import com.yonatankarp.reroll.dnd.sight.frightenedInSight
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

/** A check made: the use a feature spent to rescue it, if one did, and the roll reported. */
internal class RolledCheck(val spent: DndEvent.ResourceSpent?, val report: DndEvent.RollReported) {
    val events: List<Occurrence<DndEvent>> get() = listOfNotNull(spent, report).map { Occurrence.Own(it) }
}

/**
 * The [check] made by this creature: one d20, plus its bonus for the check, a character's from its build and a
 * monster's from its stat block, made with the [tool] it names, if any, with the tool's ability where the tool has one,
 * and whose proficiency adds the proficiency bonus as the skill's would, once for both. It rolls two and keeps the higher when an effect gives its checks Advantage, or those of
 * the check's ability, as Rage does Strength's, or a feature does with its skill, or it is proficient with both the
 * tool and the skill, and the lower when it is Poisoned or Frightened of something it can see in [state], when it stands in the light that harms it, when an effect
 * gives its checks of the check's ability Disadvantage, as Hex does, when
 * it makes a Strength or Dexterity check in armour it isn't trained with, when it makes a Stealth check in armour
 * that hampers stealth, and when the caller finds it [obscured], as a Search into Dim Light. What the effects on it add to checks with its skill, as Guidance does, is rolled
 * after the d20s. The d20 that counts may be raised by a feature ([checkFloor]), and a failed check may then be rescued by one, as Tactical Mind.
 */
internal fun Actor.rollCheck(
    check: DndCheck.Rolled,
    state: DndState,
    rulebook: Rulebook,
    dice: Dice,
    tool: ContentId? = null,
    made: DndEvent.RollReported.Against.Check.Made = tool?.let { check.madeWith(it) } ?: check.made,
    lucky: Boolean = false,
    obscured: Boolean = false,
): RolledCheck {
    val terms = termsOf(check, rulebook, tool)
    val edge = checkEdge(terms, state, rulebook, favoured = lucky, hindered = obscured)
    val adds = RollBonus.Roll.Checks.takeIf { terms.skill != null }
    val test = rollD20Test(edge, checkBonus(terms.ability, terms.skill, rulebook, terms.toolProficient), adds, dice, skill = terms.skill)
    val counted = checkFloor(terms)?.takeIf { it > test.natural }
    val total = test.total + (counted?.let { it.value - test.natural.value } ?: 0)
    val rescue = rescued(total, check.dc.value, rulebook, dice)
    val against = DndEvent.RollReported.Against.Check(check.dc, made)
    val report = DndEvent.RollReported(id, test.natural, total + rescue.bonus, against, test.setAside, counted)
    return RolledCheck(rescue.spent, report)
}

/**
 * The chance [this] creature's [check] succeeds, made as [rollCheck] makes it with no tool: a d20 plus its bonus for
 * the check reaching the DC, rolled with the edge the check would have, and certain where the face its d20 counts as at
 * the least ([checkFloor]) reaches it. A feature's rescue of a failed check is not counted, nor the
 * dice an effect adds to it, nor a 1 rolled again.
 */
internal fun Actor.checkChance(check: DndCheck.Rolled, state: DndState, rulebook: Rulebook): Double {
    val terms = termsOf(check, rulebook, null)
    val bonus = checkBonus(terms.ability, terms.skill, rulebook, terms.toolProficient)
    val once = d20Chance(bonus, check.dc.value)
    if (checkFloor(terms).let { it != null && it.value + bonus >= check.dc.value }) return 1.0
    return checkEdge(terms, state, rulebook).chance(once)
}

/** What a check is made with: the [ability] it adds, its [skill], if any, and whether the creature is proficient with its tool. */
private class CheckTerms(val ability: Ability, val skill: Skill?, val toolProficient: Boolean, val skilled: Boolean)

/**
 * The face the d20 of [this] creature's check made with [terms] counts as at the least, where a feature raises it
 * ([Passive.CheckFloor]): for a check made with a skill or a tool it is proficient with, and null for any other.
 */
private fun Actor.checkFloor(terms: CheckTerms): D20Face? =
    if (terms.skilled || terms.toolProficient) build?.passives.orEmpty().filterIsInstance<Passive.CheckFloor>().maxOfOrNull { it.least } else null

/** The terms of [check] made by [this] creature with the [tool] it names, if any, with the tool's ability where the tool has one. */
private fun Actor.termsOf(check: DndCheck.Rolled, rulebook: Rulebook, tool: ContentId?): CheckTerms {
    val (written, skill) = when (check) {
        is DndCheck.OfSkill -> check.skill.ability to check.skill
        is DndCheck.OfAbility -> check.ability to null
    }
    val build = build
    val toolProficient = tool != null && build != null && build.proficientWith(tool, rulebook)
    val skilled = skill != null && build != null && skill in build.skills
    return CheckTerms(tool?.let { rulebook.item(it)?.toolAbility } ?: written, skill, toolProficient, skilled)
}

/**
 * The edge [this] creature's Initiative roll has in [state]: a plain Dexterity check's, as [rollCheck] tells it, with
 * Advantage besides where [favoured] and Disadvantage where [hindered].
 */
internal fun Actor.initiativeEdge(state: DndState, rulebook: Rulebook, favoured: Boolean, hindered: Boolean): Edge =
    checkEdge(CheckTerms(Ability.Dexterity, skill = null, toolProficient = false, skilled = false), state, rulebook, favoured, hindered)

/**
 * The edge [this] creature's check made with [terms] has in [state], as [rollCheck] tells it, with Advantage besides
 * where [favoured] and Disadvantage where [hindered].
 */
private fun Actor.checkEdge(
    terms: CheckTerms,
    state: DndState,
    rulebook: Rulebook,
    favoured: Boolean = false,
    hindered: Boolean = false,
): Edge {
    val ability = terms.ability
    val armour = armourWorn(rulebook)
    val build = build
    val hampered = build != null && ability in UNTRAINED_ARMOUR_HAMPERS && build.untrainedIn(armour)
    val heard = terms.skill == Skill.Stealth && armour.any { it.hampersStealth }
    val advantage = checksWithAdvantage(ability, terms.skill, terms.toolProficient && terms.skilled) || favoured
    val disadvantage = has(Condition.Poisoned) || frightenedInSight(state) || hampered || heard || hindered ||
        effects.any { it.modifier == Modifier.DisadvantageOnChecksWith(ability) } ||
        state.hamperedByLight(this, LightSensitivity.Roll.Checks, rulebook)
    return Edge.of(advantage, disadvantage)
}

/** What a feature added to a failed check, and the use it spent, if it spent one. */
private class Rescue(val bonus: Int, val spent: DndEvent.ResourceSpent?)

/**
 * A check of [rolled] against [dc] that failed, rescued by the first feature with a use left whose dice could make it at
 * their highest: they are rolled and added, and the use is spent only when the check now succeeds.
 */
private fun Actor.rescued(rolled: Int, dc: Int, rulebook: Rulebook, dice: Dice): Rescue {
    if (rolled >= dc) return Rescue(0, null)
    val rescue = passives.filterIsInstance<Passive.RescuedCheck>()
        .firstOrNull { hasUseLeft(it.pool, rulebook) && rolled + it.dice.count * it.dice.die.sides >= dc }
        ?: return Rescue(0, null)
    val bonus = rescue.dice.roll(dice, 1)
    if (rolled + bonus < dc) return Rescue(bonus, null)
    return Rescue(bonus, DndEvent.ResourceSpent(id, Actor.Resource.of(rescue.pool.name), 1))
}

/** A check made in a fight: what it gave, its [total], and whether it succeeded. */
internal class CheckInAFight(val events: List<Occurrence<DndEvent>>, val total: Int, val success: Boolean)

/**
 * [actor]'s [check] in a fight, reported as [made], with Disadvantage when [obscured]: the roll, then the end of the Help
 * that gave it Advantage, if any.
 */
internal fun DndState.checkedInAFight(
    actor: Actor,
    check: DndCheck.Rolled,
    rulebook: Rulebook,
    dice: Dice,
    made: DndEvent.RollReported.Against.Check.Made = check.made,
    lucky: Boolean = false,
    obscured: Boolean = false,
): CheckInAFight {
    val rolled = actor.rollCheck(check, this, rulebook, dice, made = made, lucky = lucky, obscured = obscured)
    return CheckInAFight(rolled.events + actor.helpSpent(), rolled.report.total, rolled.report.success)
}

/** The end of the Help that gave [this] creature's next check Advantage, if any: a check made or failed uses it up. */
internal fun Actor.helpSpent(): List<Occurrence<DndEvent>> {
    val helped = effects.any { it.source == HELP_SOURCE && it.what == ActiveEffect.What.Changes(Modifier.AdvantageOnChecks) }
    return if (helped) listOf(Occurrence.Own(DndEvent.EffectEnded(id, HELP_SOURCE, null))) else emptyList()
}

/**
 * Whether [this] creature's check of [ability] with [skill] has Advantage of its own: an effect giving it, one favouring
 * the ability, a feature's for the skill, or a tool it is proficient with used for a skill it has ([toolAndSkill]).
 */
internal fun Actor.checksWithAdvantage(ability: Ability, skill: Skill?, toolAndSkill: Boolean = false): Boolean =
    effects.any { it.what == ActiveEffect.What.Changes(Modifier.AdvantageOnChecks) } ||
        effects.any { it.modifier == Modifier.AdvantageOnChecksWith(ability) } ||
        (skill != null && Passive.AdvantageOnChecks(skill) in passives) || toolAndSkill

/**
 * What [this] creature adds to a check of [ability] with [skill]: a character's ability modifier, proficiency bonus with
 * a skill it has (twice it with expertise) or with the tool it makes the check with, once, half of it with a skill it
 * lacks under Jack of All Trades, and its features' bonuses, a monster's ability modifier, and 2 less for each level of
 * Exhaustion. A character in a form checks with the score it has now, with its own proficiencies where the form keeps
 * them, and the bonuses of the features it keeps.
 */
// shortcut: a form's printed skill modifiers are left out, a character in one checking with its own proficiencies
// (weaker than printed where the form's are higher); upgrade when a stat block's skills are read.
fun Actor.checkBonus(ability: Ability, skill: Skill?, rulebook: Rulebook, toolProficient: Boolean = false): Int {
    val build = build?.takeIf { form?.let { Kept.Proficiencies in it.keeps } ?: true }
    val proficiency = build?.let { proficiencyOn(it, skill, toolProficient) } ?: 0
    // What its features add to checks with the skill, as Thaumaturge's Wisdom modifier to Arcana.
    val added = passives.filterIsInstance<Passive.CheckBonus>()
        .sumOf { if (it.skill == skill) it.bonus.evaluate(numbers(rulebook)) else 0 }
    return numbers(rulebook).abilities[ability].modifier + proficiency + added - d20Penalty
}

/**
 * The proficiency bonus with a skill the character has (twice it with expertise) or with the tool the check is made
 * with, or half of it, rounded down, with a skill it lacks where a feature gives that ([Passive.HalfProficiency]).
 */
private fun proficiencyOn(build: CharacterBuild, skill: Skill?, toolProficient: Boolean): Int {
    val skilled = skill != null && skill in build.skills
    return when {
        skilled && skill in build.expertise -> 2 * build.proficiency
        skilled || toolProficient -> build.proficiency
        skill != null && Passive.HalfProficiency in build.passives -> build.proficiency / 2
        else -> 0
    }
}

private val UNTRAINED_ARMOUR_HAMPERS = setOf(Ability.Strength, Ability.Dexterity)

/** A check made with [tool], as its report tells it: the tool, and the skill beside it, if any. */
private fun DndCheck.Rolled.madeWith(tool: ContentId): DndEvent.RollReported.Against.Check.Made =
    DndEvent.RollReported.Against.Check.Made.WithTool(tool, (this as? DndCheck.OfSkill)?.skill)

/** What a check is made with, as its report tells it when nothing more is told. */
private val DndCheck.Rolled.made: DndEvent.RollReported.Against.Check.Made
    get() = when (this) {
        is DndCheck.OfSkill -> DndEvent.RollReported.Against.Check.Made.WithSkill(skill)
        is DndCheck.OfAbility -> DndEvent.RollReported.Against.Check.Made.OfAbility(ability)
    }
