package com.yonatankarp.reroll.dnd.view.creation

import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.OriginPick
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.spellcasting.ListedSpell
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.StorySpell
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.dnd.view.words.InPlay
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.dnd.view.words.words
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option

/**
 * A pick as a card: a spell with what it is, how it is cast and how far it reaches, and its text; a feat, a feature or
 * an invocation with how much of it is in play and its text; a skill with its ability; anything else by its name alone.
 */
internal class PickCards(private val names: Names, private val words: ContentWords) {
    fun of(option: Option.Id, pick: Pick): Creation.Choice = when (pick) {
        is Pick.LearnedSpell -> spell(option, pick.spell)
        is Pick.Proficiency -> card(option, pick.skill.words, pick.skill.ability.words, null)
        is Pick.Expertise -> card(option, pick.skill.words, pick.skill.ability.words, null)
        is Pick.FightingStyle -> entry(option, pick.feat.id.content)
        is Pick.GeneralFeat -> entry(option, pick.feat.id.content)
        is Pick.Increase -> card(option, "+1 ${pick.ability.words}", null, null)
        is Pick.Invocation -> entry(option, pick.invocation.feature.id.content)
        is Pick.Subclass -> card(option, pick.subclass.name, null, null)
        is Pick.Mastery -> card(option, names.nameOf(pick.weapon), null, null)
        is Pick.Variant -> card(option, pick.variant.name, null, null)
    }

    /** An increase of [ability] by 1, "+1 Strength", with the score it moves under it: "16 → 17". */
    fun increase(option: Option.Id, ability: Ability, from: Int): Creation.Choice =
        card(option, "+1 ${ability.words}", "$from → ${from + 1}", null)

    /** An origin's pick as a card: a skill with its ability, a lineage or a feat with how much is in play, an ability by its name. */
    fun of(option: Option.Id, pick: OriginPick): Creation.Choice = when (pick) {
        is OriginPick.Proficiency -> card(option, pick.skill.words, pick.skill.ability.words, null)
        is OriginPick.Lineage -> entry(option, pick.lineage.id.content)
        is OriginPick.OriginFeat -> entry(option, pick.feat.id.content)
        is OriginPick.SpellAbility -> card(option, pick.ability.words, null, null)
    }

    /** A spell by its name, marked when learned for the story only: "Level 1 evocation · Action · Self", or "Evocation cantrip · …". */
    fun spell(option: Option.Id, spell: ListedSpell): Creation.Choice {
        val content = spell.id.content
        val story = when (spell) {
            is Spell -> ""
            is StorySpell -> " (story only)"
        }
        val summary = words.casting(content)?.let { casting ->
            val what = if (spell.level.isCantrip) {
                "${casting.school.replaceFirstChar(Char::uppercaseChar)} cantrip"
            } else {
                "Level ${spell.level.value} ${casting.school}"
            }
            // A reaction's trigger stays in the details, so the line stays short.
            "$what · ${casting.time.substringBefore(",")} · ${casting.range}"
        }
        return card(option, names.nameOf(content) + story, summary, words.text(content))
    }

    /** A feat, a feature or an invocation by its name, with how much of it is in play and its text. */
    fun entry(option: Option.Id, entry: ContentId): Creation.Choice =
        card(option, names.nameOf(entry), (words.inPlay(entry) ?: InPlay.TextOnly).words, words.text(entry))

    private fun card(option: Option.Id, label: String, summary: String?, detail: String?) =
        Creation.Choice(option, label, summary, detail, selected = false, recommended = false)
}
