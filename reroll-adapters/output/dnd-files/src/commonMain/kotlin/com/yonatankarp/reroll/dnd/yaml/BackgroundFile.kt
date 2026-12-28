package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.OriginChoice
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Values

private const val INCREASED = 3
private const val ANY_ABILITY = 6
private const val MOST_SKILLS = 2

// The category of feat a background may give in place of its own: any origin feat; another is told, as feats of it do not play.
private val FEAT_OR = Values.oneOf(mapOf("origin" to Unit), setOf("general", "fightingStyle", "epicBoon", "darkGift", "dragonmark", "racial"))

/**
 * A background read from its file: three different abilities, or all six where an older book's increase goes to any;
 * at most two skills; the feat it gives and its tool's id, if any; what it asks as a character with it is made, as a
 * species asks it; and an origin feat of the player's choice in place of its own (`featOr: origin`). A tool written as
 * a name, as a kind to choose one of, is told, and the background gives none. A feat of another category in place of
 * its own is told and not offered: the background gives its own. A background gives one feat at most, so `choices`
 * asking for a feat beside its own, beside `featOr: origin`, or twice is refused.
 * shortcut: a background's tool written as a kind (Gaming Set) gives none; upgrade when the player can choose the kind.
 */
internal fun readBackground(item: Yaml): Decoded<BackgroundEntry> = Keys.entry(item) {
    val (id, replaces, library) = base()
    val name = required("name", Values.words)
    val abilities = required("abilities", Values.list(Values.oneOf(Words.abilities)))?.let { abilities ->
        when (abilities.size) {
            INCREASED -> abilities.takeIf { it.distinct().size == INCREASED } ?: refuse("abilities", Problem.InvalidInput)
            ANY_ABILITY -> abilities.takeIf { it.distinct().size == ANY_ABILITY } ?: refuse("abilities", Problem.InvalidInput)
            else -> refuse("abilities", Problem.InvalidInput)
        }
    }
    val feat = optional("feat", Values.contentId)
    val skills = required("skills", Values.list(Values.oneOf(Words.skills)))
        ?.let { skills -> if (skills.size > MOST_SKILLS) refuse("skills", Problem.InvalidInput) else skills }
    val tool = optional("tool", Values.words)?.let { ContentId.parse(it) ?: tellAt("tool", "tool") }
    val anyOriginFeat = optional("featOr", FEAT_OR) != null
    val questions = optional("choices", Values.list(ORIGIN_QUESTION)).orEmpty().let { questions ->
        val feats = questions.count(OriginQuestion::asksAFeat) + if (feat != null || anyOriginFeat) 1 else 0
        if (feats > 1) refuse("choices", Problem.InvalidInput) else questions
    }
    if (id != null && name != null && abilities != null && skills != null && questions != null) {
        BackgroundEntry(id, replaces, library, name, abilities, skills, feat, tool, questions, anyOriginFeat)
    } else {
        null
    }
}

/** Whether this question asks for a feat. */
private fun OriginQuestion.asksAFeat(): Boolean = when (this) {
    is OriginQuestion.OriginFeat -> true
    is OriginQuestion.Asked -> choice is OriginChoice.Feat
    is OriginQuestion.Lineage -> false
}
