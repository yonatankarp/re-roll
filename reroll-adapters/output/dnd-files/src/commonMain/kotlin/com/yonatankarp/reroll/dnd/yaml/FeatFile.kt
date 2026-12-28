package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

private val CATEGORIES = mapOf(
    "origin" to FeatEntry.Category.Origin,
    "general" to FeatEntry.Category.General,
    "fightingStyle" to FeatEntry.Category.FightingStyle,
    "epicBoon" to FeatEntry.Category.EpicBoon,
)

/**
 * A feat read from its file: its name, its category, the features it grants and what it asks as it is taken; a choice
 * of spells marks it as one that teaches spells, picked between scenes, and is itself not played here. Its
 * prerequisite and what it requires decide who may take it. Its Ability Score Increase is kept to be read, and plays
 * nothing yet. A category of another setting's feats is not played yet.
 */
internal fun readFeat(item: Yaml): Decoded<FeatEntry> = Keys.entry(item) {
    val (id, replaces, library) = base()
    val name = required("name", Values.words)
    val category = required("category", Values.oneOf(CATEGORIES, setOf("darkGift", "dragonmark", "racial")))
    val text = required("text", Values.words)
    val grants = optional("grants", Values.list(Values.contentId)).orEmpty()
    val teachesSpells = asksSpells(written("choices"))
    val questions = optional("choices", Values.list(ORIGIN_QUESTION)).orEmpty()
    val ownRules = asks(written("choices")) || has("abilityIncrease")
    // shortcut: a feat's Ability Score Increase is kept but not played; upgrade with #238 D44.
    val abilityIncrease = optional("abilityIncrease", Values.list(Values.oneOf(Words.abilities), atLeastOne = true)).orEmpty()
    val requires = optional("requires", Values.list(Values.contentId, atLeastOne = true)).orEmpty()
    val prerequisite = optional("prerequisite", PREREQUISITE) ?: Feat.Prerequisite.NONE
    notPlayed("spellAbility")
    if (id != null && name != null && text != null) {
        FeatEntry(
            id, replaces, library, name, category, grants, questions, teachesSpells, text, ownRules,
            abilityIncrease.toSet(), requires, prerequisite,
        )
    } else {
        null
    }
}

/**
 * A feat's prerequisite: a character level, a least score in any one of some abilities, written together, and the
 * Spellcasting or Pact Magic feature. Training with armor and a campaign are told as not played yet, and a prerequisite
 * with either is one no character meets.
 */
private val PREREQUISITE: Reads<Feat.Prerequisite> = Keys.map {
    val level = optional("level", Values.whole(least = 1, most = 20))?.let(Level::of)
    val score = if (has("abilities") || has("min")) {
        val abilities = required("abilities", Values.list(Values.oneOf(Words.abilities), atLeastOne = true))
        val least = required("min", Values.whole(least = 1, most = 30))?.let(Ability.Score::of)
        if (abilities != null && least != null) Feat.Prerequisite.Minimum(abilities.toSet(), least) else null
    } else {
        null
    }
    val spellcasting = optional("spellcasting", Values.trueOrFalse) ?: false
    // shortcut: armor training and a campaign are not checked, so a feat needing either is never offered; upgrade with #238 D44.
    notPlayed("armor", "campaign")
    if (allPlayed) Feat.Prerequisite.Checked(level, score, spellcasting) else Feat.Prerequisite.Unchecked
}

// Whether a list of choices asks anything.
private fun asks(choices: Yaml?): Boolean = when (choices) {
    is Yaml.Sequence -> choices.items.isNotEmpty()
    null, is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> false
}

// Whether a list of choices holds one of spells.
private fun asksSpells(choices: Yaml?): Boolean = when (choices) {
    is Yaml.Sequence -> choices.items.any { choice ->
        when (choice) {
            is Yaml.Mapping -> choice["kind"] == Yaml.Text("spells")
            is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> false
        }
    }
    null, is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> false
}
