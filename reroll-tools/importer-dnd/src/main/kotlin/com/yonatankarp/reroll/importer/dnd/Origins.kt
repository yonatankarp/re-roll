package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.dnd.yaml.DndWords
import com.yonatankarp.reroll.importer.draft.ParsedEntry
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// A book's species, their traits, its backgrounds and its feats, read from its saved page.

// A 2014 book prints a label as a trait's name instead: "Size. You are Medium."
private fun labelled(body: String, label: String): String {
    val open = listOf("<strong>$label:</strong>", "<em><strong>$label.</strong></em>", "<strong><em>$label.</em></strong>").firstOrNull { it in body }
        ?: return ""
    val from = body.indexOf(open) + open.length
    return plainText(body.sliced(from, body.indexOf("</p>", from)))
}

// The labels a 2014 book prints like traits, which are the species' own fields.
private val notATrait = JsRegex("^(?:Creature Type|Size|Speed)$")
private val creatureType = JsRegex("""^You are (?:an? )?($CREATURE_TYPE_WORDS)\b""")
private val traitsHeading = JsRegex("^(.*) Traits$")

/** A species found on a page: its name, its introduction, its traits and what is printed after them. */
private class SpeciesSection(val name: String, val intro: String, val traits: String, val rest: String)

// The headings a heading sits under, nearest first.
private fun ancestorsOf(headings: List<BookHeading>, heading: BookHeading): List<BookHeading> {
    val chain = mutableListOf<BookHeading>()
    for (item in headings.asReversed()) {
        if (item.start < heading.start && item.tag < (chain.lastOrNull() ?: heading).tag) chain += item
    }
    return chain
}

// Found by its "X Traits" heading under a heading named X, wherever a book puts its species. A heading can hold
// several, which share its introduction; one book puts the traits a level down, and prints one species' traits in
// another's section, where a heading of its own name introduces it.
private fun speciesSections(html: String): List<SpeciesSection> {
    val headings = headingsIn(html)
    return headings.mapNotNull { heading ->
        val name = traitsHeading.find(heading.title)?.groups?.get(1) ?: return@mapNotNull null
        val traits = bodyOf(html, headings, heading)
        // Only its own text: a traits heading that sends one species on to the traits under it is no species itself.
        val ownTraits = bodyOf(html, headings, heading) { next -> next.tag <= heading.tag || next.title.endsWith(" Traits") }
        if (labelled(ownTraits, "Creature Type").isEmpty()) return@mapNotNull null
        fun sectionIn(item: BookHeading) = headingsUnder(headings, item).firstOrNull { it.title == name && it.start < heading.start }
        val parent = ancestorsOf(headings, heading).firstOrNull { it.title == name || name.endsWith(" ${it.title}") || sectionIn(it) != null }
            ?: return@mapNotNull null
        val body = bodyOf(html, headings, parent)
        val under = headingsUnder(headings, parent)
        val variants = under.filter { it.title.endsWith(" Traits") }
        val own = parent.title == name
        val section = if (own) null else sectionIn(parent)
        val next = variants.firstOrNull { it.start > heading.start }
        val shared = html.sliced(parent.end, if (own) heading.start else under.firstOrNull()?.start ?: heading.start)
        SpeciesSection(
            name,
            if (section == null) shared else shared + bodyOf(html, headings, section),
            traits,
            // Anything printed after the traits, such as a table of origins.
            body.sliced(heading.end + traits.length - parent.end, if (own || next == null) body.length else next.start - parent.end),
        )
    }
}

private val sizeWord = JsRegex("""\b(Tiny|Small|Medium|Large)\b""", "g")
private val digits = JsRegex("""\d+""")

/** The species a page prints, each id under [pluginId]. */
fun parseSpeciesFromHtml(html: String, pluginId: String): List<ParsedEntry> = speciesSections(html).map { section ->
    val slug = slugOf(section.name)
    val sizeText = labelled(section.traits, "Size")
    val sizes = sizeWord.findAll(sizeText).map { it.groupValues[1].lowercase() }.toList()
    val isChoice = sizes.toSet().size > 1
    val typeText = labelled(section.traits, "Creature Type")
    // Some books go straight from a species' name to its traits, so the name is the fallback.
    val text = listOfNotNull(blockText(section.intro), "Size: $sizeText".takeIf { isChoice }, blockText(section.rest))
        .filter { it.isNotEmpty() }.joinToString("\n").ifEmpty { section.name }
    ParsedEntry(
        slug,
        mapping(
            "id" to "$pluginId:species/$slug".text,
            "name" to section.name.text,
            "text" to text.text,
            "creatureType" to (creatureType.find(typeText)?.groups?.get(1) ?: typeText).text,
            sizes.firstOrNull()?.let { "size" to it.text },
            "speed" to (digits.find(labelled(section.traits, "Speed"))?.value?.toDouble() ?: Double.NaN).number,
            "traits" to Value.Sequence(traitsIn(section.traits).map { "$pluginId:feature/$slug-${slugOf(it.name)}".text }),
        ),
        // A choice of size stores the first one listed, and the text keeps the printed line.
        if (isChoice) listOf("size is a choice, stored as ${sizes.firstOrNull().orEmpty()}") else emptyList(),
    )
}

/** A trait of a species: its name and its text. */
private class Trait(val name: String, val text: String)

private val boldItalic = JsRegex("""<p\b[^>]*>\s*<strong><em>([\s\S]*?)</em></strong>""", "g")
private val italicBold = JsRegex("""<p\b[^>]*>\s*<em><strong>([\s\S]*?)</strong></em>""", "g")
private val plainBold = JsRegex("""<p\b[^>]*>\s*<strong>([^<]*\.)</strong>""", "g")
private val finalStop = JsRegex("""\.$""")

private fun traitsIn(html: String): List<Trait> {
    val italic = boldItalic.findAll(html).toList()
    val reversed = italicBold.findAll(html).toList()
    // A 2014 book prints every trait, its creature type and size among them, in italic bold the other way round.
    val older = if ("<em><strong>Creature Type.</strong></em>" in html) {
        reversed.filter { !notATrait.test(finalStop.replace(plainText(it.groupValues[1]), "")) }
    } else {
        emptyList()
    }
    // One book prints its traits that way round too, with its creature type and size in plain bold; plain bold labels
    // sub-options in most books, so it names traits only in a section with no bold italics.
    val labels = when {
        older.isNotEmpty() -> older
        italic.isNotEmpty() -> italic
        reversed.isNotEmpty() -> reversed
        else -> plainBold.findAll(html).toList()
    }
    return labels.mapIndexed { index, label ->
        Trait(
            finalStop.replace(plainText(label.groupValues[1]), ""),
            blockText("<p>${html.sliced(label.range.last + 1, labels.getOrNull(index + 1)?.range?.first ?: html.length)}"),
        )
    }
}

private val resistance = JsRegex("""^You have Resistance to (\w+) damage(?: and (\w+) damage)?\.$""")
private val tougher = JsRegex("""^Your Hit Point maximum increases by (\d+), and it increases by \1 again whenever you gain a level\.$""")

// Mechanics only for a trait whose whole text is one of these sentences, so nothing it says is left out.
private fun traitMechanics(text: String): List<Pair<String, Value>> {
    resistance.find(text)?.let { resisted ->
        val passives = resisted.groups.drop(1).filter { !it.isNullOrEmpty() }.map { type ->
            mapping("kind" to "modifier".text, "modifier" to mapping("kind" to "resistance".text, "damage" to type.orEmpty().lowercase().text))
        }
        return listOf("automation" to "full".text, "passives" to Value.Sequence(passives))
    }
    tougher.find(text)?.let { found ->
        // One level term placed once for each point, as the content counts them.
        val level = mapping("kind" to "level".text)
        val add = Value.Sequence(List(found.groupValues[1].toInt()) { level })
        return listOf(
            "automation" to "full".text,
            "passives" to sequence(
                mapping(
                    "kind" to "modifier".text,
                    "modifier" to mapping("kind" to "bonus".text, "to" to "maxHp".text, "amount" to mapping("bonus" to mapping("add" to add))),
                ),
            ),
        )
    }
    return listOf("automation" to "text".text)
}

/** Each species' traits as features, with what of them plays where a trait is all one sentence the game knows. */
fun parseSpeciesTraits(html: String, pluginId: String): List<ParsedEntry> = speciesSections(html).flatMap { section ->
    traitsIn(section.traits).map { trait ->
        val slug = "${slugOf(section.name)}-${slugOf(trait.name)}"
        ParsedEntry(
            slug,
            Value.Mapping(listOf("id" to "$pluginId:feature/$slug".text, "name" to trait.name.text, "text" to trait.text.text) + traitMechanics(trait.text)),
            emptyList(),
        )
    }
}

// Every background prints its ability scores in a label, which also tells it apart from a mere list of them.
private val abilityLabel = JsRegex("<strong>Ability Scores?:</strong>", "g")
private val featOrAnother = JsRegex("""^(.*?) or (?:an? )?(.*?)(?: \(see .*)?$""")
private val featAside = JsRegex("""^[^(]*\((?!see )([^)]*)\)""")
private val skillBreak = JsRegex("""\s+and\s+|,\s*""")
private val seeAside = JsRegex("""\s*\(see [^)]*\)""")

/** The backgrounds a page prints, each id under [pluginId], a feat named by its id among [knownIds] where it is one. */
fun parseBackgroundsFromHtml(html: String, pluginId: String, knownIds: List<String>): List<ParsedEntry> {
    val headings = headingsIn(html)
    val ownFeats = bookFeats(html)
    return abilityLabel.findAll(html).mapNotNull { match ->
        val heading = headings.lastOrNull { it.start < match.range.first } ?: return@mapNotNull null
        val body = bodyOf(html, headings, heading)
        val slug = slugOf(heading.title)
        val feat = labelled(body, "Feat")
        val choice = featOrAnother.find(feat)
        val first = choice?.groups?.get(1) ?: feat
        val featChoice = featAside.find(feat)?.groups?.get(1) ?: choice?.groups?.get(2)
        val named = slugOf(first.split("(").first())
        // A background holds one feat, so "any Dark Gift" stores the first one, until backgrounds can offer a choice.
        val anyOfKind = if ("Dark Gift" in first) ownFeats.firstOrNull { it.category == "darkGift" }?.slug else null
        val featSlug = anyOfKind ?: named
        val featId = (if (ownFeats.any { it.slug == featSlug }) null else knownId(knownIds, "feat", featSlug)) ?: "$pluginId:feat/$featSlug"
        ParsedEntry(
            slug,
            mapping(
                "id" to "$pluginId:background/$slug".text,
                "name" to heading.title.text,
                "abilities" to Value.Sequence(abilitiesIn(labelled(body, "Ability Scores").ifEmpty { labelled(body, "Ability Score") }).map { it.text }),
                "feat" to featId.text,
                "skills" to Value.Sequence(skillBreak.split(labelled(body, "Skill Proficiencies")).map { camelCase(it.orEmpty()).text }),
                "tool" to seeAside.replace(labelled(body, "Tool Proficiency"), "").trimmed().text,
            ),
            listOfNotNull(featChoice?.takeIf { it.isNotEmpty() }?.let { "feat option not held: $it" }, "feat is a choice of Dark Gift".takeIf { anyOfKind != null }),
        )
    }.toList()
}

private val FEAT_CATEGORIES = mapOf(
    "Origin" to "origin",
    "General" to "general",
    "Fighting Style" to "fightingStyle",
    "Epic Boon" to "epicBoon",
    "Dark Gift" to "darkGift",
    "Dragonmark" to "dragonmark",
)
private val featLine = JsRegex("""^(Origin|General|Fighting Style|Epic Boon|Dark Gift|Dragonmark) Feat\b""")
private val firstParagraph = JsRegex("""^\s*(?:<figure\b[\s\S]*?</figure>\s*)?<p\b[^>]*>([\s\S]*?)</p>""")

// The increase's sentence: what comes before "by 1", and the rest of that sentence, where a list may follow it.
private val increaseClause = JsRegex("""Ability Score Increase\.([\s\S]*?\bby 1\b[^.\n]*)""")

// An older feat's increase is a plain line of its own, often one of a list of benefits: "Increase your … score by 1".
// The line's first "by <n>" is that 1, so a choice of "by 2, or … by 1" is no such increase.
private val plainIncrease = JsRegex("""(?:^|\n)[ \t]*(Increase\b(?:(?!\bby \d)[^.\n])*?\bscore\b(?:(?!\bby \d)[^.\n])*?\bby 1\b[^.\n]*)""")
private val abilityWords = abilityByName.entries.associate { (name, key) -> key to JsRegex("""\b$name\b""") }
private val anyAbility = JsRegex("""\bof your choice\b|\bany (?:one )?ability\b|\bin which you lack saving throw proficiency\b""")

/**
 * "Ability Score Increase. Increase your Strength or Dexterity score by 1": the abilities a feat raises by 1, by
 * their content keys, those its sentence names, a list after "by 1" included; one "of your choice", "any one", or one
 * "in which you lack saving throw proficiency" is any of them. A sentence naming none and offering none of those is
 * [AbilityIncrease.Unread], never all six. A feat with no such heading, as 2014 books print them, is read from a line
 * of its own that starts "Increase" and raises a score by 1. Null where the feat raises none.
 */
fun abilityIncreaseOf(text: String): AbilityIncrease? {
    val clause = (increaseClause.find(text) ?: plainIncrease.find(text))?.groups?.get(1) ?: return null
    val named = DndWords.abilities.filter { abilityWords.getValue(it).test(clause) }
    return when {
        named.isNotEmpty() -> AbilityIncrease.Raises(named)
        anyAbility.test(clause) -> AbilityIncrease.Raises(DndWords.abilities)
        else -> AbilityIncrease.Unread
    }
}

/** A feat a page prints: its name, its text, and its kind where the line under its name gives one. */
private class BookFeat(val slug: String, val name: String, val text: String, val category: String?)

// Each feat by the line under its name that says what it is, and an older book's chapters of feats with no such line.
private fun bookFeats(html: String): List<BookFeat> {
    val headings = headingsIn(html)
    fun feat(heading: BookHeading, category: String?) = BookFeat(slugOf(heading.title), heading.title, blockText(bodyOf(html, headings, heading)), category)
    fun kindOf(heading: BookHeading): String? =
        featLine.find(plainText(firstParagraph.find(html.sliced(heading.end))?.groups?.get(1).orEmpty()))?.groups?.get(1)
    return headings.mapNotNull { heading -> kindOf(heading)?.let { feat(heading, FEAT_CATEGORIES[it]) } } +
        // A 2014 book prints a chapter of feats taken in place of an Ability Score Improvement, one heading each and
        // none with a line saying what it is.
        headings.filter { it.tag == 1 && it.title == "Feats" }
            .map { headingsUnder(headings, it) }
            .filter { under -> under.none { kindOf(it) != null } }
            .flatMap { under -> under.filter { it.tag == 2 } }
            .map { feat(it, "general") } +
        // 2014 books have a chapter of racial feats with no line saying what each one is; no level asks for them.
        headings.filter { it.tag == 1 && it.title.endsWith("Racial Feats") }
            .flatMap { headingsUnder(headings, it) }
            .filter { it.tag == 3 }
            .map { feat(it, "racial") }
}

/** The feats a page prints, each id under [pluginId], by the line under each one's name that says what it is. */
fun parseFeatsFromHtml(html: String, pluginId: String): List<ParsedEntry> = bookFeats(html).map { feat ->
    val increase = abilityIncreaseOf(feat.text)
    ParsedEntry(
        feat.slug,
        mapping(
            "id" to "$pluginId:feat/${feat.slug}".text,
            "name" to feat.name.text,
            feat.category?.let { "category" to it.text },
            "text" to feat.text.text,
            // Its mechanics live in a feature of the same text, encoded like a class feature's.
            "grants" to sequence("$pluginId:feature/feat-${feat.slug}".text),
            (increase as? AbilityIncrease.Raises)?.let { raises -> "abilityIncrease" to Value.Sequence(raises.abilities.map { it.text }) },
        ),
        listOfNotNull("ability score increase names no ability it can be read as".takeIf { increase == AbilityIncrease.Unread }),
    )
}

/** The feature each feat grants, its printed text only, as a class feature starts out. */
fun parseFeatFeatures(html: String, pluginId: String): List<ParsedEntry> = bookFeats(html).map { feat ->
    ParsedEntry(
        "feat-${feat.slug}",
        mapping(
            "id" to "$pluginId:feature/feat-${feat.slug}".text,
            "name" to feat.name.text,
            "text" to feat.text.text,
            "automation" to "text".text,
        ),
        emptyList(),
    )
}
