package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Values

private const val INCREASED = 3
private const val ANY_ABILITY = 6
private const val MOST_SKILLS = 2

/**
 * A background read from its file: three different abilities, or all six where an older book's increase goes to any;
 * at most two skills; the feat it gives and its tool's id, if any. A tool written as a name, as a kind to choose one
 * of, is told, and the background gives none. The choices an older book's background asks, and its feat of a category
 * instead of its own, are not played yet.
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
    notPlayed("choices", "featOr")
    if (id != null && name != null && abilities != null && skills != null) {
        BackgroundEntry(id, replaces, library, name, abilities, skills, feat, tool)
    } else {
        null
    }
}
