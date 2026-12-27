package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.importer.page.JsRegex

/** A skill read from a book's table of skills: its glossary [id], its [name] and its other cells as its [text]. */
data class SkillRow(val id: String, val name: String, val text: String)

private val wordBreak = JsRegex("(?<=[a-z])(?=[A-Z])", "g")

// The rules' skills by their glossary ids, a skill's name in lower case with dashes between its words.
private val skillIds = Skill.entries.map { wordBreak.replace(it.name, "-").lowercase() }.toSet()

private val spaces = JsRegex("""\s+""", "g")
private val outerPipes = JsRegex("""^\||\|$""", "g")
private val rule = JsRegex("^:?-+:?$")
private val outerSpaces = JsRegex("""^\s+|\s+$""", "g")

private fun trimmed(text: String) = outerSpaces.replace(text, "")

/**
 * The rows of a section's table of skills, as the 2024 books list the skills in a table rather than under headings:
 * each row a skill, its other cells its text as a hover reads a row ("Dexterity: Stay on your feet."). None where a
 * row is not one of the rules' skills or has nothing to say.
 */
fun skillRows(body: String): List<SkillRow> {
    val rows = body.split("\n").filter { trimmed(it).startsWith("|") }
        .map { line -> outerPipes.replace(trimmed(line), "").split("|").map(::trimmed) }
        .drop(1)
        .filterNot { cells -> cells.all { rule.test(it) } }
    val out = rows.map { cells ->
        val name = cells.firstOrNull().orEmpty()
        SkillRow(spaces.replace(name.lowercase(), "-"), name, cells.drop(1).joinToString(": "))
    }
    return if (out.isNotEmpty() && out.all { it.id in skillIds && it.text.isNotEmpty() }) out else emptyList()
}
