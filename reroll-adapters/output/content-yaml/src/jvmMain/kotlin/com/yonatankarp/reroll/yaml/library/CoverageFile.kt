package com.yonatankarp.reroll.yaml.library

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Shape
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values
import java.util.regex.PatternSyntaxException

private val SECTIONS = Regex("""^\d{4}-\d{4}$""")

/**
 * A book's coverage rules, `coverage/<book>.yaml` beside its library: the [edition] of a book with no plugin, an
 * adventure book's [adventure] kinds, which other books' entities its headings may match, its [rules] in order, its
 * explicit [links] from heading ids to entity ids, the stat blocks of each monster family its section names only in
 * prose or in another book ([members]), and how to read its manifest of items ([manifest]), as written.
 */
class CoverageFile(
    val edition: String?,
    val adventure: List<String>?,
    rules: List<Rule>,
    links: List<Pair<String, List<String>>>,
    members: List<Pair<String, List<String>>>,
    val manifest: Yaml?,
) {
    val rules: List<Rule> = rules.toList()
    val links: List<Pair<String, List<String>>> = links.toList()
    val members: List<Pair<String, List<String>>> = members.toList()

    /**
     * A rule, applying to a heading in the [sections] range of section files, inclusive, at one of the [levels], whose
     * text the [heading] pattern finds, and that is a map key ("B12. Treasure Room") where [keyed]: it links the
     * heading to an entity of the kinds it may [match] before deciding; links a creature family holding one stat block
     * of the [family] kind matching its name; names a mapped site missing an entity of the [site] kind, one with
     * Features or Locations or keyed areas below it; says what the heading [is], structural or the kind it names, or
     * passes it on to the next rule when null; and, in an older book, links a heading naming no entity of its own
     * edition to the version in the [reprints] edition.
     */
    class Rule(
        val sections: Pair<String, String>?,
        val levels: List<Int>?,
        val heading: Regex?,
        val keyed: Boolean,
        val match: Match?,
        val family: String?,
        val site: String?,
        val `is`: String?,
        val reprints: String?,
    )

    /** The kinds a rule links a heading to before deciding. */
    sealed interface Match {
        /** An entity of any kind. */
        data object AnyKind : Match

        /** An entity of one of [kinds]. */
        class Kinds(kinds: List<String>) : Match {
            val kinds: List<String> = kinds.toList()
        }
    }

    companion object {
        /** The coverage file [written], or each thing wrong with it. */
        fun of(written: Yaml?): Decoded<CoverageFile> = Keys.entry(written ?: Yaml.Nothing) {
            val edition = optional("edition", Values.text)
            val adventure = optional("adventure", Values.list(Values.text))
            val rules = optional("rules", Values.list(Keys.map { rule() }))
            val links = optional("links", record)
            val members = optional("members", record)
            val manifest = optional("manifest") { value, _, _ -> value }
            CoverageFile(edition, adventure, rules.orEmpty(), links.orEmpty(), members.orEmpty(), manifest)
        }

        private fun Keys.rule(): Rule? {
            val sections = optional("sections", sectionRange)
            val levels = optional("levels", Values.list(Values.whole(1, 6)))
            val heading = optional("heading", patternText)
            val keyed = optional("keyed", Values.trueOrFalse)
            val match = optional("match", matched)
            val family = optional("family", Values.text)
            val site = optional("site", Values.text)
            val isWhat = optional("is", Values.text)
            val reprints = optional("reprints", Values.text)
            return Rule(sections, levels, heading, keyed == true, match, family, site, isWhat, reprints)
        }

        private val sectionRange: Reads<Pair<String, String>> = { value, at, found ->
            Values.text(value, at, found)?.let { text ->
                if (SECTIONS.matches(text)) text.substringBefore('-') to text.substringAfter('-')
                else null.also { found.flaws += Flaw(at, Problem.NotSectionRange) }
            }
        }

        private val matched: Reads<Match> = { value, at, found ->
            when (value) {
                is Yaml.Text -> if (value.text == "any") Match.AnyKind else null.also { found.flaws += Flaw(at, Problem.InvalidInput) }
                is Yaml.Sequence -> Values.list(Values.text)(value, at, found)?.let { Match.Kinds(it) }
                null, is Yaml.Mapping, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
                    null.also { found.flaws += Flaw(at, Problem.InvalidInput) }
            }
        }
    }
}

/** A case-insensitive pattern, as a coverage or manifest rule writes it. */
internal val patternText: Reads<Regex> = { value, at, found ->
    Values.text(value, at, found)?.let { text ->
        try {
            pattern(text)
        } catch (_: PatternSyntaxException) {
            null.also { found.flaws += Flaw(at, Problem.InvalidInput) }
        }
    }
}

/** A map from names to lists of names, as a rule file's links, in the order written. */
internal val record: Reads<List<Pair<String, List<String>>>> = { value, at, found ->
    when (value) {
        is Yaml.Mapping -> {
            val before = found.flaws.size
            val read = value.entries.mapNotNull { (key, ids) -> Values.list(Values.text)(ids, "$at.$key", found)?.let { key to it } }
            read.takeIf { found.flaws.size == before }
        }
        null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
            null.also { found.flaws += Flaw(at, Problem.NotRecord(value?.shape ?: Shape.Absent)) }
    }
}
