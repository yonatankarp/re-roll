package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Values

private val CATEGORIES = mapOf(
    "origin" to FeatEntry.Category.Origin,
    "general" to FeatEntry.Category.General,
    "fightingStyle" to FeatEntry.Category.FightingStyle,
    "epicBoon" to FeatEntry.Category.EpicBoon,
)

/**
 * A feat read from its file: its name, its category, the features it grants and what it asks as it is taken; a choice
 * of spells marks it as one that teaches spells, picked between scenes, and is itself not played here. Its Ability Score
 * Increase and what it requires are kept to be read, and play nothing yet. A category of another setting's feats and
 * the rest of its prerequisites are not played yet.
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
    // shortcut: a feat's Ability Score Increase and what it requires are kept but not played; upgrade with #238 D44.
    val abilityIncrease = optional("abilityIncrease", Values.list(Values.oneOf(Words.abilities), atLeastOne = true)).orEmpty()
    val requires = optional("requires", Values.list(Values.contentId, atLeastOne = true)).orEmpty()
    notPlayed("prerequisite", "spellAbility")
    if (id != null && name != null && text != null) {
        FeatEntry(
            id, replaces, library, name, category, grants, questions, teachesSpells, text, ownRules,
            abilityIncrease.toSet(), requires,
        )
    } else {
        null
    }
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
