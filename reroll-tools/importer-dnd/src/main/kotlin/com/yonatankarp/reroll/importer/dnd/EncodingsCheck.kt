package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.draft.Checked
import com.yonatankarp.reroll.importer.json.jsonLine
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.value.same
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import java.io.File

/** What checking a book's encodings found: the [lines] to tell, and how many [problems] among them. */
class EncodingsReport(lines: List<String>, val problems: Int) {
    val lines: List<String> = lines.toList()
}

/**
 * The [encodings] of [book]'s spells, by slug, checked as drafting with them reads them, writing nothing: each spell of
 * its [text] that can be read is checked, built and read as D&D reads a spell, and compared with its rules file under
 * [rules] (`<slug>.yaml`) where there is one, since the encodings are their source. A key no spell has, an encoding
 * rejected, a spell D&D does not read, a rules file whose mechanics are not what the encoding builds, and an encoding
 * in the model's format that builds no mechanics are each a problem; a spell with no key is counted. Asked to [show],
 * it also tells each spell that passed as its encoding plays it, in plain English with its scaling, and the slugs
 * with no key.
 */
fun checkEncodings(book: String, encodings: Value.Mapping, text: String, rules: File, show: Boolean): EncodingsReport {
    val sources = SpellImportKind.split(text)
    val lines = mutableListOf<String>()
    var problems = 0
    var encoded = 0
    var hand = 0
    var textOnly = 0
    var differ = 0
    val missing = mutableListOf<String>()
    for ((key) in encodings.entries) {
        if (sources.none { it.slug == key }) {
            lines += "EXTRA KEY $book $key"
            problems += 1
        }
    }
    for (source in sources) {
        if (source.problem != null) continue
        val value = encodings[source.slug]
        if (value == null) {
            missing += source.slug
            continue
        }
        val check = SpellImportKind.validateProvided(value, source)
        if (check is Checked.Rejected) {
            lines += "REJECTED $book ${source.slug}: ${check.problems.joinToString(" ") { it.message }}"
            problems += 1
            continue
        }
        val built = SpellImportKind.build(source, (check as? Checked.Passed)?.encoding, null, book, emptyList())
        val entry = built.entry as? Value.Mapping ?: continue
        val refusals = refusalsOf(SPELLS, entry)
        if (refusals.isNotEmpty()) {
            lines += "INVALID $book ${source.slug}: ${refusals.joinToString("; ")}"
            problems += 1
            continue
        }
        val file = rules.resolve("${source.slug}.yaml")
        val ruled = if (file.isFile) (readYamlValue(file.readText()) as? Value.Sequence)?.items?.firstOrNull() as? Value.Mapping else null
        if (ruled != null && !same(mechanicsOf(entry), mechanicsOf(ruled))) {
            lines += "DIFFERS $book ${source.slug}: the rules file's mechanics aren't what the encoding builds"
            differ += 1
            problems += 1
        }
        val isHand = (value as? Value.Mapping)?.get("mechanics") != null
        val dropped = built.notes.filter { it.startsWith("mechanics") }
        val text = entry["automation"] == Value.Text("text")
        if (!isHand && (value as? Value.Mapping)?.get("encoding") != Value.Null && (text || dropped.isNotEmpty())) {
            lines += "DROPPED $book ${source.slug}: ${dropped.joinToString("; ")}"
            problems += 1
            continue
        }
        when {
            isHand -> hand += 1
            text -> textOnly += 1
            else -> encoded += 1
        }
        val automation = entry.textAt("automation")
        val encoding = ((check as? Checked.Passed)?.encoding as? Value.Mapping)?.mapAt("encoding")
        if (show && isHand) {
            lines += "${source.slug} [$automation] mechanics written by hand"
        } else if (show && encoding != null) {
            val scaling = listOf("upcast", "cantrip").filter { entry.isSet(it) }.joinToString("") { " $it ${jsonLine(checkNotNull(entry[it]))}" }
            lines += "${source.slug} [$automation] ${describeEncoding(encoding)}$scaling"
        }
    }
    val unkeyed = if (show && missing.isNotEmpty()) ": ${missing.joinToString(" ")}" else ""
    lines += "$book: ${sources.size} spells, $encoded encoded (partial), $hand with mechanics written by hand, $textOnly text only, " +
        "$differ rules files differing, ${missing.size} with no key$unkeyed"
    lines += if (problems == 0) "ok: 0 rejected, 0 dropped, no extra keys" else "$problems problems"
    return EncodingsReport(lines, problems)
}

// The spell file's keys an encoding gives, as [entry] holds them.
private fun mechanicsOf(entry: Value.Mapping): Value.Mapping = Value.Mapping(MECHANICS.mapNotNull { key -> entry[key]?.let { key to it } })
