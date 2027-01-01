package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Invocation
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.ListedSpell
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.StorySpell
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal

/**
 * What [actor] picks for [choice] as it goes up to [level] of its class, having [answered] the level's picks before
 * it: one of [picks], each offered under its own id. It is the choice's pick [nth] from 0, of its count.
 */
class LevelChoice(
    val actor: ActorId,
    answered: List<CharacterBuild.Answer>,
    val level: Level,
    val choice: CharacterClass.Choice,
    picks: List<Pick>,
    val nth: Int = 0,
) : DndResume {
    val answered: List<CharacterBuild.Answer> = answered.toList()

    val picks: List<Pick> = picks.toList()

    init {
        require(this.picks.isNotEmpty()) { "A level's choice offers something" }
        require(this.picks.all { it.fits(choice) }) { "A level's choice offers only its own kind of pick: $picks for $choice" }
        val increasesLeft = requireNotNull(increasesLeft(this.answered)) {
            "A level's increases are each +1 to an ability a feat taken before raises: $answered"
        }
        if (choice is CharacterClass.Choice.AbilityIncrease) {
            val (feat, left) = requireNotNull(increasesLeft.firstOrNull { it.second > 0 }) { "No feat taken asks $choice" }
            require(feat == choice.feat && nth == feat.increases - left) { "$choice is not the increase asked next: pick $nth" }
        }
    }

    /** One for each pick, in the order offered. */
    val offered: List<Offering<Pick>> get() = picks.map { Offering(it, it.option) }

    val options: List<Option> get() = offered.map { it.option }

    /** Where the decision asking it is told apart from others: the actor, the level, the choice and the pick. */
    val key: String get() = "dnd5.5e:build:${actor.value}:${level.value}:${choice.key}-$nth"

    /** "Choose a spell.", or with more than one pick, which this is: "Choose a skill (2 of 4).". */
    val prompt: String
        get() = if (choice.count > 1) "Choose ${choice.what} (${nth + 1} of ${choice.count})." else "Choose ${choice.what}."

    override fun answered(answer: Option.Id): DndFrame {
        val pick = offered.find { it.option.id == answer }?.what ?: throw Refusal("Not a pick on offer: $answer")
        return DndFrame.BuildStep(actor, answered + pick.answer)
    }

    override fun equals(other: Any?): Boolean = other is LevelChoice && other.actor == actor &&
        other.answered == answered && other.level == level && other.choice == choice && other.picks == picks &&
        other.nth == nth

    override fun hashCode(): Int = listOf(actor, answered, level, choice, picks, nth).hashCode()

    override fun toString(): String =
        "LevelChoice(actor=$actor, answered=$answered, level=${level.value}, choice=$choice, picks=$picks, nth=$nth)"
}

// Whether this pick is one [choice] can offer: for a feat's increase, an increase of an ability the feat raises; any
// pick for any other choice, whose offers the rules check as they make them.
private fun Pick.fits(choice: CharacterClass.Choice): Boolean = when (choice) {
    is CharacterClass.Choice.AbilityIncrease -> this is Pick.Increase && ability in choice.feat.abilityIncrease
    CharacterClass.Choice.Subclass, is CharacterClass.Choice.Cantrips, is CharacterClass.Choice.Spells,
    is CharacterClass.Choice.Skills, is CharacterClass.Choice.Expertise, is CharacterClass.Choice.WeaponMastery,
    is CharacterClass.Choice.FightingStyle, is CharacterClass.Choice.Variant, is CharacterClass.Choice.Invocations,
    is CharacterClass.Choice.SpellsFrom, is CharacterClass.Choice.GeneralFeat,
    -> true
}

// The increases each feat among a level's [answered] has left to ask, in the order the feats were taken; null when an
// ability increase among them is not one a feat taken before it asks: +1 up to 20 to an ability the feat raises,
// taken in the order its feats were, none past the feat's own count.
private fun increasesLeft(answered: List<CharacterBuild.Answer>): List<Pair<Feat, Int>>? {
    val left = mutableListOf<Pair<Feat, Int>>()
    for (answer in answered) {
        when (answer) {
            is CharacterBuild.Answer.Feats -> answer.feats.filter { it.abilityIncrease.isNotEmpty() }.forEach { left += it to it.increases }
            is CharacterBuild.Answer.Abilities -> {
                val at = left.indexOfFirst { it.second > 0 }.takeIf { it >= 0 } ?: return null
                val (feat, count) = left[at]
                val (ability, amount) = answer.increases.entries.singleOrNull() ?: return null
                if (amount != 1 || answer.cap != CharacterBuild.Answer.Abilities.Cap.Twenty || ability !in feat.abilityIncrease) return null
                left[at] = feat to count - 1
            }
            is CharacterBuild.Answer.Skills, is CharacterBuild.Answer.Expertise, is CharacterBuild.Answer.Spells,
            is CharacterBuild.Answer.Subclass, is CharacterBuild.Answer.Variant, is CharacterBuild.Answer.Invocation,
            is CharacterBuild.Answer.Lineage, is CharacterBuild.Answer.SpellAbility, is CharacterBuild.Answer.WeaponMastery,
            -> Unit
        }
    }
    return left
}

internal val CharacterClass.Choice.key: String
    get() = when (this) {
        CharacterClass.Choice.Subclass -> "subclass"
        is CharacterClass.Choice.Cantrips -> "cantrips"
        is CharacterClass.Choice.Spells -> "spells"
        is CharacterClass.Choice.Skills -> id
        is CharacterClass.Choice.Expertise -> id
        is CharacterClass.Choice.WeaponMastery -> "weapon-mastery"
        is CharacterClass.Choice.FightingStyle -> id
        is CharacterClass.Choice.GeneralFeat -> "feat"
        is CharacterClass.Choice.AbilityIncrease -> "increase:${feat.id}"
        is CharacterClass.Choice.Variant -> "variant:${feature.id}"
        is CharacterClass.Choice.Invocations -> "eldritch-invocations"
        is CharacterClass.Choice.SpellsFrom -> id
    }

private val CharacterClass.Choice.what: String
    get() = when (this) {
        CharacterClass.Choice.Subclass -> "a subclass"
        is CharacterClass.Choice.Cantrips -> "a cantrip"
        is CharacterClass.Choice.Spells -> "a spell"
        is CharacterClass.Choice.Skills, is CharacterClass.Choice.Expertise -> "a skill"
        is CharacterClass.Choice.WeaponMastery -> "a weapon to master"
        is CharacterClass.Choice.FightingStyle, is CharacterClass.Choice.GeneralFeat -> "a feat"
        is CharacterClass.Choice.AbilityIncrease -> "an ability to increase by 1"
        is CharacterClass.Choice.Variant -> "an option for ${feature.name}"
        is CharacterClass.Choice.Invocations -> "an option"
        is CharacterClass.Choice.SpellsFrom -> if (from.all { it.level.isCantrip }) "a cantrip" else "a spell"
    }

/** A subclass by its id and name, a spell by its id and level, marked when learned for the story only, a skill by its name, a weapon, a feat and an invocation by its feature's id and name, an increase by its ability, a variant by its own id and name, marked when it plays nothing. */
internal val Pick.option: Option
    get() = when (this) {
        is Pick.Subclass -> Option(Option.Id(subclass.id.toString()), subclass.name)
        is Pick.LearnedSpell -> Option(Option.Id(spell.id.toString()), spell.label)
        is Pick.Proficiency -> skill.option
        is Pick.Expertise -> skill.option
        is Pick.Mastery -> Option(Option.Id(weapon.toString()), weapon.toString())
        is Pick.FightingStyle -> Option(Option.Id(feat.id.toString()), feat.grant?.name ?: feat.id.toString())
        is Pick.GeneralFeat -> Option(Option.Id(feat.id.toString()), feat.grant?.name ?: feat.id.toString())
        is Pick.Increase -> Option(Option.Id(ability.name.lowercase()), "+1 ${ability.name}")
        is Pick.Variant -> Option(Option.Id(variant.id), variant.name)
        is Pick.Invocation -> Option(Option.Id(invocation.feature.id.toString()), invocation.label)
    }

private val ListedSpell.label: String
    get() {
        val named = if (level.isCantrip) id.toString() else "$id (level ${level.value})"
        return when (this) {
            is Spell -> named
            is StorySpell -> "$named (story only)"
        }
    }

private val Skill.option: Option get() = Option(Option.Id(name.replaceFirstChar { it.lowercase() }), name)

private val Invocation.label: String get() = if (plays) feature.name else "${feature.name} (story only)"
