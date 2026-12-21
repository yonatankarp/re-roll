package com.yonatankarp.reroll.yaml.library

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Values

/** What a rule says an item is when the game leaves it unplayed on purpose. */
const val NOT_PLAYED = "not-played"

/** What an item of a book's saved page is. */
enum class What(val written: String) { Heading("heading"), Row("row"), RunIn("runin"), StatBlock("statblock") }

private val WHATS = What.entries.associateBy { it.written }

/**
 * An item of a book's saved page, as `coverage/<book>.manifest.yaml` lists it: its [id], [what] it is, the headings
 * above it ([path]), its [name], a heading's [level], and a row's [table].
 */
class ManifestItem(val id: String, val what: What, path: List<String>, val name: String, val level: Int?, val table: String?) {
    val path: List<String> = path.toList()
}

/** The items of a book's saved page, in the order the page holds them. */
fun manifestItemsOf(written: Yaml?): Decoded<List<ManifestItem>> = Keys.entry(written ?: Yaml.Nothing) {
    required("source", Values.text)
    val items = required("items", Values.list(Keys.map { item() }))
    leaveTheRest()
    items
}

private fun Keys.item(): ManifestItem? {
    val id = required("id", Values.text)
    val what = required("what", Values.oneOf(WHATS))
    val path = required("path", Values.list(Values.text))
    val name = required("name", Values.text)
    val level = optional("level", Values.whole())
    val table = optional("table", Values.text)
    leaveTheRest()
    return if (id == null || what == null || path == null || name == null) null else ManifestItem(id, what, path, name, level, table)
}

/**
 * How a book's coverage file says to read its manifest: its [rules] in order, and explicit [links] from item ids to
 * entity ids.
 */
class ManifestRules(rules: List<Rule>, links: List<Pair<String, List<String>>>) {
    val rules: List<Rule> = rules.toList()
    val links: List<Pair<String, List<String>>> = links.toList()

    /**
     * A rule, applying to an item that is one of [what], whose headings above it, joined by " > ", the [path] pattern
     * finds, a row's table the [table] pattern, its name the [name] pattern, at one of the [levels]: the item [is]
     * structural, not played (a rule that says so says why), or names an entity of that kind, among the kinds it may
     * [match], with the exact [id] its template names, or of one of the books or plugins it counts entities [from].
     */
    class Rule(
        val what: List<What>?,
        val path: Regex?,
        val table: Regex?,
        val name: Regex?,
        val levels: List<Int>?,
        val `is`: String,
        val match: List<String>?,
        val id: String?,
        val from: List<String>?,
    )

    companion object {
        /** The manifest rules of a coverage file, [written] under its `manifest`, or each thing wrong with them. */
        fun of(written: Yaml?): Decoded<ManifestRules> = Keys.entry(written ?: Yaml.Mapping(emptyList())) {
            val rules = optional("rules", Values.list(Keys.map { rule() }))
            val links = optional("links", record)
            ManifestRules(rules.orEmpty(), links.orEmpty())
        }

        private fun Keys.rule(): Rule? {
            val what = optional("what", Values.list(Values.oneOf(WHATS)))
            val path = optional("path", patternText)
            val table = optional("table", patternText)
            val name = optional("name", patternText)
            val levels = optional("level", Values.list(Values.whole(1, 6)))
            val isWhat = required("is", Values.text)
            val match = optional("match", Values.list(Values.text))
            val id = optional("id", Values.text)
            val from = optional("from", Values.list(Values.text))
            val reason = optional("reason", Values.text)
            if (isWhat == NOT_PLAYED && reason == null && !has("reason")) refuseWhole(Problem.NotPlayedWithoutReason)
            return isWhat?.let { Rule(what, path, table, name, levels, it, match, id, from) }
        }
    }
}
