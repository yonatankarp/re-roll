package com.yonatankarp.reroll.importer.rulings

import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.yaml.library.Entity
import com.yonatankarp.reroll.yaml.library.EntityIndex
import com.yonatankarp.reroll.yaml.library.Verdict
import com.yonatankarp.reroll.yaml.library.singular
import com.yonatankarp.reroll.yaml.library.slug

// The kinds a section of questions is about (a class, a feat), unlike a feature that shares a section's name ("Spellwork").
private val SECTIONS = setOf("class", "subclass", "feat", "species", "background")
private val PAGE = JsRegex("""\s*\([^)]*\)$""")
private val LABEL = JsRegex("""\s*\[[^\]]*\]$""")

/**
 * What the ruling at [at] of a ruling book's [verdicts] (in reading order) rules on, the book playing [edition]. An
 * erratum names its entry, inside the book its top heading names ([bookOf] tells which); a question rules on the
 * entities its section is about, and on those it [mentions] that its ids pin down, none where its words leave it open.
 */
fun subjectsOf(
    verdicts: List<Verdict>,
    at: Int,
    edition: String,
    index: EntityIndex,
    bookOf: (String) -> TopHeading,
    glossary: RulesTerms = RulesTerms(),
): List<String> {
    val verdict = verdicts.getOrNull(at) ?: return emptyList()
    val above = mutableListOf<Verdict>()
    var depth = verdict.heading.level
    for (item in verdicts.subList(0, at).asReversed()) {
        if (item.heading.level >= depth) continue
        depth = item.heading.level
        above += item
    }
    val top = above.lastOrNull()
    val book = if (top?.heading?.level == 1) bookOf(top.heading.text) else TopHeading.NotABook
    return when (book) {
        is TopHeading.Book -> listOfNotNull(erratum(verdict.heading.text, book, index, glossary)?.id)
        TopHeading.Unheld -> emptyList()
        TopHeading.NotABook -> {
            val section = above.firstNotNullOfOrNull { it as? Verdict.Linked }?.entities.orEmpty()
            val about = section.mapNotNull { index.byId[it.id] }.filter { it.kind in SECTIONS }
            // A section headed by the name of a class or species that owns features is that one's, linked or not.
            val whose = about.firstOrNull { it.kind in OWNERS }?.id?.substringAfter('/') ?: above.firstNotNullOfOrNull { item ->
                singular(slug(item.heading.text)).takeIf { name ->
                    index.byId.values.any { it.edition == edition && ownerOf(it)?.substringBefore('-') == name }
                }
            }
            val named = mentions(index, verdict.heading.text, edition, glossary)
            (about.map { it.id } + unambiguous(named, about, whose, verdict.heading.text, index)).distinct()
        }
    }
}

// A capitalized word before a name, "of" or "the" between, after the sentence's first word or a lower-case one: the
// name ends a longer one ("a Lantern of Dusk"), unlike a possessive's ("the Warden's Spellwork") or a name after "and".
private val TAIL = JsRegex("""(?:^\S+|(?:^|\s)\p{Ll}\S*)\s+\p{Lu}[\p{L}’'-]*(?<![’']s)(?:\s+(?:of|the))*\s+$""", "u")
private val NOT_A_WORD = JsRegex("""[^\p{L}\p{N}’'-]+""", "u")
private const val MAX_OWNER_WORDS = 4

// The kinds of section that own features: a question in one is about its features, not another's of the same name.
private val OWNERS = setOf("class", "subclass", "species")

// The words after a name that say it is a character option of a kind ("the Hush feature"), unlike "spell list".
private val OPTION_HINTS = setOf("feature", "trait", "class", "subclass", "feat", "background", "species", "race")

// A feature's or a subclass's owner, where its id is the owner's slug before its own name's ("warden-spellwork").
private fun ownerOf(entity: Entity): String? {
    val own = entity.id.substringAfter('/')
    return own.removeSuffix("-${bare(entity)}").takeIf { it != own }
}

private fun related(owner: String, other: String) = owner == other || owner.startsWith("$other-") || other.startsWith("$owner-")

// Whether two owners are one, an SRD's id leaving out the class ("metamagic" for the sorcerer's "sorcerer-metamagic").
private fun oneOwner(owner: String, other: String) = related(owner, other) || owner.endsWith("-$other") || other.endsWith("-$owner")

// Whether a question's [text] prints [entity]'s name only as the end of a longer capitalized name, or, outside one,
// calls it an option of another kind ("the Lamp Oath feature" is no subclass).
private fun misnamed(entity: Entity, text: String): Boolean {
    val name = PARENTHESES.replace(entity.name, "").trim()
    val places = generateSequence(text.indexOf(name, ignoreCase = true).takeIf { it >= 0 }) { at ->
        text.indexOf(name, at + 1, ignoreCase = true).takeIf { it >= 0 }
    }.toList()
    val inner = places.filterNot { text[it].isUpperCase() && TAIL.test(text.substring(0, it)) }
    return (places.isNotEmpty() && inner.isEmpty()) || inner.any { at ->
        val after = NOT_A_WORD.split(text.substring(at + name.length)).firstOrNull { !it.isNullOrEmpty() }.orEmpty().lowercase()
        after in OPTION_HINTS && HINTS[after]?.contains(entity.kind) == false
    }
}

// Whether a question counts [entity]'s name as a thing, never calling it a spell: "a Shield", "a +2 Shield", "Shields".
private fun counted(entity: Entity, text: String): Boolean {
    val name = Regex.escape(PARENTHESES.replace(entity.name, "").trim())
    return !Regex("""\b$name\s+spell""", RegexOption.IGNORE_CASE).containsMatchIn(text) &&
        Regex("""(?:\b(?:a|an)\s+(?:\+\d+\s+)?|\+\d+\s+)$name\b|\b${name}e?s\b""", RegexOption.IGNORE_CASE).containsMatchIn(text)
}

// What a question's [named] entities rule on besides what its section is [about] (of the class or species [section]), by
// their ids and not their names alone. None the question misnames, unless it is the section's own ("the warden's
// Deep Spellwork" in the Warden's). Of a name several entries share:
// - of one kind and several owners (each class's Extra Attack), those of the owners the section or the question
//   names ("a rogue", or the owner of another feature it names), with any that name no owner (an SRD's copy), or all
//   where it names none;
// - of several kinds, those of the section's own entry's kind, or all where every one is a rules term, else none: the
//   question leaves open which it means (an item or a spell).
private fun unambiguous(named: List<String>, about: List<Entity>, section: String?, text: String, index: EntityIndex): List<String> {
    val words = NOT_A_WORD.split(text).mapNotNull { it?.let(::slug)?.ifEmpty { null } }
    val runs = words.indices.flatMapTo(mutableSetOf()) { at ->
        (1..minOf(MAX_OWNER_WORDS, words.size - at)).map { singular(words.subList(at, at + it).joinToString("-")) }
    }
    val all = named.mapNotNull(index.byId::get)
    fun slugs(kind: String) = index.byId.values.filter { it.kind == kind }.mapTo(mutableSetOf()) { it.id.substringAfter('/') }
    val holders = slugs("class") + slugs("subclass") + slugs("species")
    val species = slugs("species")
    val owned = all.mapNotNull(::ownerOf)

    // A class whose feature or subclass the question names too ("a College of Lore Bard", "a Druid's Wild Shape").
    fun ownsNamed(entity: Entity) = entity.kind == "class" && entity.id.substringAfter('/').let { own -> owned.any { it == own || it.startsWith("$own-") } }
    val entities = all.filter { entity ->
        val whose = ownerOf(entity)
        (whose != null && section != null && related(whose, section)) || ownsNamed(entity) || !misnamed(entity, text)
    }
    val groups = entities.groupBy { singular(bare(it)) }
    val kept = groups.flatMap { (key, same) ->
        if (same.map { it.kind }.distinct().size > 1) {
            if (same.all { it.lore }) return@flatMap same
            val own = same.filter { it in about }.mapTo(mutableSetOf()) { it.kind }
            val classes = same.filter(::ownsNamed)
            val items = same.filter { it.kind == "item" }.takeIf { it.isNotEmpty() && counted(same.first(), text) }.orEmpty()
            return@flatMap same.filter { it.kind in own }.ifEmpty { classes }.ifEmpty { items }
        }
        val context = about.map { it.id.substringAfter('/') } + listOfNotNull(section) +
            groups.filterKeys { it != key }.values.flatten().map { ownerOf(it) ?: it.id.substringAfter('/') }
        fun named(whose: String) = whose in runs || context.any { related(whose, it) }
        val every = same.mapNotNull(::ownerOf).distinct()
        // A species's trait only where the question or its section names the species: a creature's "Magic Resistance"
        // is no satyr's. A species named only as the end of another the question names is that one ("a half-orc").
        val pinned = same.filter { entity ->
            val whose = ownerOf(entity)?.takeIf { it in species } ?: return@filter true
            named(whose) && every.none { it != whose && it.endsWith("-$whose") && named(it) }
        }
        val owners = pinned.mapNotNull(::ownerOf).distinct()
        if (owners.all { whose -> owners.all { oneOwner(whose, it) } }) return@flatMap pinned
        val meant = owners.filter { whose -> named(whose) || whose.substringBefore('-') in runs }
        // Where it names no owner, the features of the classes, subclasses and species the books hold, not a sidekick's.
        if (meant.isEmpty()) {
            pinned.filter { entity -> ownerOf(entity)?.let { it in holders } ?: true }
        } else {
            pinned.filter { entity -> ownerOf(entity)?.let { whose -> meant.any { oneOwner(whose, it) } } ?: true }
        }
    }
    return entities.filter { it in kept }.map { it.id }
}

// The entry an erratum's [heading] corrects in [book]. A rules term ("Quiet (p. 9)") names its glossary entity, not a
// spell that shares its name; other lore ("Research") is the entry only where nothing else has its name.
private fun erratum(heading: String, book: TopHeading.Book, index: EntityIndex, glossary: RulesTerms): Entity? {
    // Without its page and a glossary label: "Hide [Action] (p. 9)" is the term Hide.
    val term = singular(slug(LABEL.replace(PAGE.replace(heading, ""), "")))
    fun lore(terms: Boolean): List<String> =
        index.byId.values.filter { if (terms) glossary.isTerm(it) else it.lore }.map { it.kind }.distinct()
    fun match(kinds: List<String>?): Entity? =
        // By its name, not a feature's that ends with it ("Gloom" for "Deep Gloom").
        index.match(heading, EntityIndex.Scope(book.plugin, book.edition, kinds, asked = false, adventure = null))
            ?.takeIf { it.ofBook == book.plugin && it.kind != "ruling" }
    return if (term in glossary.terms || term in glossary.termNames(index, book.edition)) {
        match(lore(true))
    } else {
        match(null) ?: match(lore(false))?.takeIf { singular(slug(it.name)) == term }
    }
}
