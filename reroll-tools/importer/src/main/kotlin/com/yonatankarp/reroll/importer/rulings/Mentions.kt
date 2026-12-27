package com.yonatankarp.reroll.importer.rulings

import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.yaml.library.Entity
import com.yonatankarp.reroll.yaml.library.EntityIndex
import com.yonatankarp.reroll.yaml.library.WORLD_KINDS
import com.yonatankarp.reroll.yaml.library.singular
import com.yonatankarp.reroll.yaml.library.slug

// Lore, tables, Bastion orders and other rulings aren't what a ruling is about.
private val NOT_SUBJECTS = WORLD_KINDS.values.toSet() + setOf("table", "lookup", "budget", "bastion")

/** Whether a ruling may be about [entity]. */
internal fun isSubject(entity: Entity): Boolean = entity.kind !in NOT_SUBJECTS

internal val PARENTHESES = JsRegex("""\([^)]*\)""", "g")

/** An entity's name as a key, without what it puts in parentheses. */
internal fun bare(entity: Entity): String = slug(PARENTHESES.replace(entity.name, ""))

// The word after a name that says what kind it is: "the Hush spell", "a Hush item".
internal val HINTS = mapOf(
    "spell" to listOf("spell"), "cantrip" to listOf("spell"), "ritual" to listOf("spell"), "feat" to listOf("feat"),
    "feature" to listOf("feature"), "trait" to listOf("feature", "species"), "class" to listOf("class"),
    "subclass" to listOf("subclass"), "weapon" to listOf("item"), "armor" to listOf("item"),
    "background" to listOf("background"), "species" to listOf("species"), "race" to listOf("species"),
    "property" to listOf("weapon-property"),
)

// The rules terms a word after a name allows where nothing of the kind it names has that name: "a Reaction spell" is
// the term, "a Finesse weapon" the property, but "Heavy armor" isn't the weapon property. Beside a weapon property, a
// rules term only of a book that prints the property too: "a Light weapon" is no other book's term for light.
private val TERM_HINTS = mapOf(
    "spell" to listOf("rule-term", "action"),
    "weapon" to listOf("weapon-property", "weapon-mastery", "rule-term"),
)
private val JOINERS = setOf("of", "the", "and", "to", "a", "an", "in", "from")

// Words that come before a spell a book names in lower case: "by gloomshape", "casting hush".
private val SPELL_CUES = setOf("of", "by", "from", "for", "like", "as", "cast", "casts", "casting", "does")
private const val MAX_WORDS = 6
private const val SPELL_CUED_LENGTH = 5

private val CLAUSE = JsRegex("""[.,;:?!“”"()—–/]""")
private val SPACE = JsRegex("""\s+""")
private val POSSESSIVE = JsRegex("""[’']s$""")
private val CAPITAL = JsRegex("""^[\p{Lu}\d+]""", "u")
private val SMALL = JsRegex("""^\p{Ll}""", "u")

private fun capital(word: String) = CAPITAL.test(word)

/**
 * The entities of an [edition] a ruling's question [text] names, as a reader would spot them: a run of capitalized
 * words ("Ring of Quiet"), any words before "spell" ("the gloom lance spell"), lower-case words that are a whole name
 * ("ring of quiet", "opportunity attacks"), one lower-case spell after a word that introduces one ("by hush"), or one
 * lower-case word of a kind the books print that way ("blinded"), with the rules [glossary]'s terms.
 */
fun mentions(index: EntityIndex, text: String, edition: String, glossary: RulesTerms = RulesTerms()): List<String> {
    val termNames = glossary.termNames(index, edition)
    val found = linkedSetOf<String>()
    var first = true // a sentence's first word is capitalized anyway
    for (clause in CLAUSE.split(text)) {
        val raw = SPACE.split(clause.orEmpty()).filterNotNull().filter { it.isNotEmpty() }
        // A possessive ends a name: "the Warden's Spellwork" names two things.
        val owns = raw.map(POSSESSIVE::test)
        val words = raw.map { POSSESSIVE.replace(it, "") }

        // The words the name at [at] takes, its entities added to those found, or one where it names nothing.
        fun take(at: Int): Int {
            for (size in minOf(MAX_WORDS, words.size - at) downTo 1) {
                if (owns.subList(at, at + size - 1).any { it }) continue
                val run = words.subList(at, at + size)
                val after = words.getOrNull(at + size).orEmpty()
                val hinted = HINTS[after.lowercase()]
                val named = capital(run.first()) && capital(run.last()) && run.all { capital(it) || it in JOINERS } &&
                    // One word that starts a longer capitalized name is that name's ("Warden Lore").
                    !(size == 1 && ((capital(after) && !owns[at]) || (first && at == 0)))
                val cue = !named && size == 1 && run.first().length >= SPELL_CUED_LENGTH &&
                    words.getOrNull(at - 1).orEmpty().lowercase() in SPELL_CUES
                val kinds = hinted ?: if (cue) listOf("spell") else null
                val spell = kinds?.contains("spell") == true
                // Lower-case words name an entity only when they are its whole name, as the 2014 books print them; a
                // capitalized name before them is that name alone ("Metamagic options"), unlike a clause's first word.
                val plain = !named && !spell && size > 1 && run.first() !in JOINERS && run.last() !in JOINERS &&
                    (capital(run.last()) || run.drop(if (at == 0) 1 else 0).none(::capital))
                val word = !named && kinds == null && size == 1 && glossary.lower != null && SMALL.test(run.first())
                if (!named && !plain && !word && !spell) continue
                val key = slug(run.joinToString(" "))
                val keys = if (plain) listOf(key) else listOf(key, singular(key))
                fun find(only: List<String>?): List<Entity> =
                    (index.bySlug[key].orEmpty() + index.bySlug[singular(key)].orEmpty()).filter { entity ->
                        entity.edition == edition && isSubject(entity) && (only == null || entity.kind in only) &&
                            (!word || entity.kind in glossary.lower.orEmpty() || (singular(key) in glossary.words && glossary.isTerm(entity))) &&
                            // Lower-case words are a rules term ("opportunity attacks") but never other lore ("magic items").
                            (!plain || !entity.lore || glossary.isTerm(entity)) &&
                            // A rules term in either number ("short rests"), anything else by its whole name.
                            if (glossary.isTerm(entity)) singular(bare(entity)) == singular(key) else bare(entity) in keys
                    }
                val typed = find(kinds)
                // A rules term before a word naming no such thing is the term: "a Reaction spell", "a Finesse weapon".
                val allowed = TERM_HINTS[after.lowercase()]
                val hits = if (typed.isNotEmpty() || hinted == null || allowed == null) {
                    typed
                } else {
                    val terms = find(allowed).filter(glossary::isTerm)
                    val properties = terms.filter { it.kind.startsWith("weapon-") }.mapTo(mutableSetOf()) { it.plugin }
                    if (properties.isEmpty()) terms else terms.filter { it.kind.startsWith("weapon-") || it.plugin in properties }
                }
                // A rules term's name is the term's entity, not the spell that shares it, unless the next word says so. With no
                // entity for the term in this edition, it names nothing.
                val term = hinted == null && keys.any { it in glossary.terms || it in termNames }
                val subjects = if (term) hits.filter(glossary::isTerm) else hits
                if (subjects.isEmpty()) continue
                // "Scroll" names the scroll, not each "Scroll (Hush)", where the scroll itself exists.
                val whole = subjects.filter { slug(it.name) in keys }
                (whole.ifEmpty { subjects }).mapTo(found) { it.id }
                return size
            }
            return 1
        }
        var at = 0
        while (at < words.size) at += take(at)
        first = false
    }
    return found.toList()
}
