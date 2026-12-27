package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Found
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * What a scene's check asks: one of four shapes, tried in turn, the first that reads well taken. When none does, the
 * one shape that reads only with flaws that leave it that shape is told with them, and otherwise the check as a whole is
 * told it is none of them.
 */
internal fun readCheck(check: Yaml): Decoded<DndCheck> {
    val readings = SHAPES.map { shape -> Found().let { found -> shape(check, "", found) to found } }
    val wellRead = readings.firstOrNull { (_, found) -> found.flaws.isEmpty() }
    if (wellRead != null) return decoded(wellRead.first, wellRead.second)
    val stillOfItsShape = readings.filter { (_, found) -> found.flaws.none { it.problem.stops } }
    return Decoded.Refused(stillOfItsShape.singleOrNull()?.second?.flaws ?: listOf(Flaw("", Problem.InvalidInput)))
}

// A check with a skill against a DC. Paired with another ability or made with a creature, it is not played yet, and does
// not play, since each changes the roll. What it acts on is told, and it plays (see `about`).
private val withSkill: Reads<DndCheck> = Keys.map {
    val skill = required("skill", Values.oneOf(Words.skills))
    optional("ability", Values.oneOf(Words.abilities))?.let { refuseAt("ability", "ability") }
    val dc = required("dc", difficulty)
    about()
    refusingNotPlayed("with")
    if (skill != null && dc != null) DndCheck.OfSkill(skill, dc) else null
}

// A plain check of an ability against a DC. What it acts on is told, and it plays (see `about`).
private val ofAbility: Reads<DndCheck> = Keys.map {
    val ability = required("ability", Values.oneOf(Words.abilities))
    val dc = required("dc", difficulty)
    about()
    if (ability != null && dc != null) DndCheck.OfAbility(ability, dc) else null
}

/**
 * What a check acts on, one word or more of those the content knows: a lock, a climb, a chase and the rest. It only
 * helps through what deals with it, a tool's proficiency or a spell's or an item's aid, which the rules do not play
 * and tell where each is written, so the check plays as written and only what it acts on is told here.
 */
internal fun Keys.about() {
    if (optional("about", Values.list(Values.oneOf(OBSTACLES), atLeastOne = true)) != null) tellAt("about", "about")
}

private val OBSTACLES = listOf(
    "lock", "stuck", "wall", "climb", "water", "gap", "trap", "heavy", "chase", "influence", "truth", "beast", "hidden",
    "lore", "way",
).associateWith { }

// A check against a dungeon feature, made as the feature asks against the DC written here.
private val ofFeature: Reads<DndCheck> = Keys.map {
    val feature = required("feature", Values.contentId)
    val dc = required("dc", difficulty)
    if (feature != null && dc != null) DndCheck.AgainstFeature(feature, dc) else null
}

// A check with a tool, not played yet.
private val withTool: Reads<DndCheck> = Keys.map {
    required("tool", Values.contentId)
    optional("ability", Values.oneOf(Words.abilities))
    optional("skill", Values.oneOf(Words.skills))
    required("dc", Values.whole())
    optional("needs", Values.trueOrFalse)
    notPlayed("about")
    tellWhole("tool")
}

private val SHAPES = listOf(withSkill, ofAbility, ofFeature, withTool)

// A Difficulty Class: a whole number of 1 or more.
internal val difficulty: Reads<Dc> = { value, at, found -> Values.whole(least = 1)(value, at, found)?.let(Dc::of) }
