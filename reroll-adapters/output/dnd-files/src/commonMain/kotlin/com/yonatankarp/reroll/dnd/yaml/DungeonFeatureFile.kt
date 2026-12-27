package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.check.FeatureCheck
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A dungeon feature read from its file: the check a scene's check against it is made with, if it asks one. Its name,
 * source, page, rules text and how much of it the rules play are checked and not kept, since only its check plays.
 */
internal fun readDungeonFeature(item: Yaml): Decoded<DungeonFeatureEntry> = Keys.entry(item) {
    val (id, replaces, library) = base()
    val name = required("name", Values.words)
    val source = required("source", Values.words)
    optional("page", Values.whole(least = 1))
    val text = required("text", Values.text)
    optional("automation", Values.oneOf(GLOSSARY_AUTOMATION))
    val check = optional("check", CHECK)
    if (id != null && name != null && source != null && text != null) DungeonFeatureEntry(id, replaces, library, check) else null
}

/** How much of an entry of a glossary's shape the rules play, as its file writes it: checked and not kept. */
internal val GLOSSARY_AUTOMATION = listOf("full", "partial", "text").associateWith { }

/**
 * A dungeon feature's check: with its skill, or of its ability where it names no skill. A skill named beside another
 * ability than its own is told, and the check is that ability's plain one, as the rules make it without the variant
 * rule that pairs them. The tool it is made with is kept; what it acts on is told, and it plays without it.
 */
private val CHECK: Reads<FeatureCheck> = Keys.map {
    val skill = optional("skill", Values.oneOf(Words.skills))
    val ability = required("ability", Values.oneOf(Words.abilities))
    val tool = optional("tool", Values.contentId)
    about()
    val paired = skill != null && ability != null && skill.ability != ability
    if (paired) tellAt("skill", "skill")
    when {
        ability == null -> null
        skill != null && !paired -> FeatureCheck.WithSkill(skill, tool)
        else -> FeatureCheck.OfAbility(ability, tool)
    }
}
