package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.ScoreMethod
import com.yonatankarp.reroll.dnd.character.OriginPick
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.StorySpell
import com.yonatankarp.reroll.dnd.system.Sheet
import com.yonatankarp.reroll.dnd.system.SheetChange
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.dnd.view.words.short
import com.yonatankarp.reroll.dnd.view.words.words

/** The words for what a character picks as it is made or goes up a level, and for each change made on the sheet. */
internal class BuildWords(private val names: Names) {
    /**
     * A subclass, a spell with its level unless a cantrip, marked when the rules don't cast it, a skill, a weapon, a feat,
     * a feature's variant, an ability's increase, or an invocation, marked when it plays nothing.
     */
    fun of(pick: Pick): String = when (pick) {
        is Pick.Subclass -> pick.subclass.name
        is Pick.LearnedSpell -> names.nameOf(pick.spell.id.content) +
            (if (pick.spell.level.isCantrip) "" else " (level ${pick.spell.level.value})") +
            when (pick.spell) {
                is Spell -> ""
                is StorySpell -> " (story only)"
            }
        is Pick.Proficiency -> pick.skill.words
        is Pick.Expertise -> pick.skill.words
        is Pick.Mastery -> names.nameOf(pick.weapon)
        is Pick.FightingStyle -> names.nameOf(pick.feat.id.content)
        is Pick.GeneralFeat -> names.nameOf(pick.feat.id.content)
        is Pick.Increase -> "+1 ${pick.ability.words}"
        is Pick.Variant -> pick.variant.name
        is Pick.Invocation -> pick.invocation.feature.name + (if (pick.invocation.plays) "" else " (story only)")
    }

    /** A skill, a lineage, an origin feat, or the ability a character casts its spells with. */
    fun of(pick: OriginPick): String = when (pick) {
        is OriginPick.Proficiency -> pick.skill.words
        is OriginPick.Lineage -> pick.lineage.name
        is OriginPick.OriginFeat -> names.nameOf(pick.feat.id.content)
        is OriginPick.SpellAbility -> pick.ability.name
    }

    /** A change on the sheet: moving through it, beginning, or a part of the hero chosen, named. */
    fun of(change: SheetChange): String = when (change) {
        is SheetChange.Next -> "Next"
        SheetChange.Accept -> "Begin the adventure"
        is SheetChange.Look -> "Go to ${change.section.words}"
        is SheetChange.ChooseSpecies -> "Species: ${names.nameOf(change.species.id)}"
        is SheetChange.ChooseClass -> "Class: ${names.nameOf(change.characterClass.id.content)}"
        is SheetChange.ChooseBackground -> "Background: ${names.nameOf(change.background.id)}"
        is SheetChange.ChooseMethod -> when (change.method) {
            ScoreMethod.Standard -> "Use the standard array"
            ScoreMethod.PointBuy -> "Buy the scores with points"
        }
        is SheetChange.ChooseScores ->
            "Scores: " + Ability.entries.joinToString(", ") { "${it.short} ${change.scores[it].value}" }
        is SheetChange.ChooseIncrease ->
            change.increase.entries.joinToString(", ") { (ability, amount) -> "+$amount ${ability.short}" }
        is SheetChange.ChoosePicks -> "Take " + change.picks.joinToString(", ") { of(it) }
        is SheetChange.ChooseOriginPicks -> "Take " + change.picks.joinToString(", ") { of(it) }
        is SheetChange.Name -> "Name: ${change.name}"
    }

    private val Sheet.Section.words: String
        get() = when (this) {
            Sheet.Section.Species -> "species"
            Sheet.Section.Class -> "class"
            Sheet.Section.Background -> "background"
            Sheet.Section.Abilities -> "abilities"
            Sheet.Section.Skills -> "skills"
            Sheet.Section.Name -> "name"
            Sheet.Section.Review -> "review"
        }
}
