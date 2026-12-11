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

// A check with a skill against a DC. Paired with another ability, said to act on something or made with a creature,
// it is not played yet, and does not play, since each changes the roll.
private val withSkill: Reads<DndCheck> = Keys.map {
    val skill = required("skill", Values.oneOf(Words.skills))
    optional("ability", Values.oneOf(Words.abilities))?.let { refuseAt("ability", "ability") }
    val dc = required("dc", difficulty)
    refusingNotPlayed("about", "with")
    if (skill != null && dc != null) DndCheck.OfSkill(skill, dc) else null
}

// A plain check of an ability against a DC. Said to act on something, which what deals with it helps, it is not played
// yet and does not play.
private val ofAbility: Reads<DndCheck> = Keys.map {
    val ability = required("ability", Values.oneOf(Words.abilities))
    val dc = required("dc", difficulty)
    refusingNotPlayed("about")
    if (ability != null && dc != null) DndCheck.OfAbility(ability, dc) else null
}

// A dungeon feature's check, not played yet.
private val ofFeature: Reads<DndCheck> = Keys.map {
    required("feature", Values.contentId)
    required("dc", Values.whole())
    tellWhole("feature")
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
private val difficulty: Reads<Dc> = { value, at, found -> Values.whole(least = 1)(value, at, found)?.let(Dc::of) }
