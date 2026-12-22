package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.draft.ImportSource
import com.yonatankarp.reroll.importer.draft.SplitSources
import com.yonatankarp.reroll.importer.draft.SourceSummary
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.value.numberText
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * What an evaluation of the model's drafting found: the [split] of the spell text, the [summary] of the drafting and
 * the [seconds] it took, each [handEncoded] spell of the rules by slug, in the order compared, the draft of a slug
 * ([draftOf], null where there is none) and the spells [listed] apart, by slug.
 */
internal class EvalRun(
    val split: SplitSources<out ImportSource>,
    val summary: SourceSummary,
    val seconds: Double,
    val handEncoded: List<Pair<String, Value.Mapping>>,
    val draftOf: (String) -> Value.Mapping?,
    val listed: List<String>,
)

/**
 * The evaluation's report in Markdown: the counts and the time per spell, each spell encoded by hand compared field by
 * field with the shape of its draft, and each spell listed with its text, the shape of its draft, what it does in the
 * game and its notes.
 */
internal fun evalReport(run: EvalRun): String {
    val summary = run.summary
    val perEntry = run.seconds / maxOf(1, summary.written)
    val compared = run.handEncoded.map { (slug, expected) -> compared(expected, run.draftOf(slug)) }
    val lines = listOf(
        "# Import evaluation",
        "",
        "## Summary",
        "",
        "| Measure | Value |",
        "|---|---|",
        "| Hand-encoded spells matched exactly | ${compared.count { it.first }} of ${run.handEncoded.size} |",
        "| Spells found in the source | ${run.split.sources.size} |",
        "| Unreadable overall | ${run.split.sources.count { it.problem != null }} |",
        "| Duplicates | ${run.split.duplicates.size} |",
        "| Spells run | ${summary.total} |",
        "| With mechanics | ${summary.encoded} |",
        "| Text only | ${summary.textOnly} |",
        "| Unreadable in this run | ${summary.unparsed.size} |",
        "| Invalid | ${summary.invalid.size} |",
        "| Seconds per entry | ${fixed(perEntry, 0)} |",
        "| Projected hours for all spells | ${fixed(perEntry * run.split.sources.size / SECONDS_IN_AN_HOUR, 1)} |",
        "",
        "## Compared with the hand-encoded spells",
        "",
    ) + compared.flatMap { it.second } + listOf("## Sampled spells", "") + run.listed.flatMap { listed(it, run.draftOf(it)) }
    return lines.joinToString("\n")
}

// Whether a spell encoded by hand ([expected]) matches the shape of its [draft], and its section.
private fun compared(expected: Value.Mapping, draft: Value.Mapping?): Pair<Boolean, List<String>> {
    val want = SpellShape.of(expected.mapAt("activation"))
    val got = SpellShape.of(draft?.mapAt("entry")?.mapAt("activation"))
    val differing = want.differing(got)
    val notes = draft?.let(::notesOf).orEmpty()
    return differing.isEmpty() to listOf(
        "### ${expected.textAt("name")}: ${if (differing.isEmpty()) "matches" else "differs in ${differing.joinToString(", ")}"}",
        "",
        "- Automation: ${draft?.mapAt("entry")?.get("automation")?.takeUnless { it == Value.Null }?.let(::jsString) ?: "none"}",
    ) +
        (if (differing.isEmpty()) emptyList() else listOf("- Expected: `${want.json()}`", "- Got: `${got.json()}`")) +
        (if (notes.isEmpty()) emptyList() else listOf("- Notes: ${joined(notes, "; ")}")) +
        ""
}

// A spell listed apart: its draft's name and automation, its text on one line, the shape and game of what it encodes,
// and its notes; or its [slug] where it was not drafted.
private fun listed(slug: String, draft: Value.Mapping?): List<String> {
    if (draft == null) return listOf("### $slug: not drafted", "")
    val entry = draft.mapAt("entry") ?: Value.Mapping(emptyList())
    val activation = entry.mapAt("activation")
    val notes = notesOf(draft)
    return listOf(
        "### ${jsString(entry["name"])}: ${jsString(entry["automation"])}",
        "",
        "> ${entry.textAt("text").orEmpty().replace("\n", " ")}",
        "",
    ) +
        (if (activation == null) emptyList() else listOf("`${SpellShape.of(activation).json()}`", "", "Game: ${describeEncoding(activation)}", "")) +
        (if (notes.isEmpty()) emptyList() else listOf("Notes: ${joined(notes, "; ")}", ""))
}

private fun notesOf(draft: Value.Mapping): List<Value> = draft.itemsAt("notes")

// [value] as the oracle's report wrote it in a line, as JavaScript writes a value in a string: one left out as
// undefined, null as null, a list's items joined by commas.
internal fun jsString(value: Value?): String = when (value) {
    null -> "undefined"
    Value.Null -> "null"
    is Value.Text -> value.text
    is Value.Number -> numberText(value.number)
    is Value.Flag -> value.flag.toString()
    is Value.Sequence -> joined(value.items, ",")
    is Value.Mapping -> "[object Object]"
}

// [items] joined by [separator], as JavaScript joins a list: a null item blank.
private fun joined(items: List<Value>, separator: String): String = items.joinToString(separator) { if (it == Value.Null) "" else jsString(it) }

// [number] with [digits] after the point, the nearer of the two at a tie taken upward.
internal fun fixed(number: Double, digits: Int): String = BigDecimal(number).setScale(digits, RoundingMode.HALF_UP).toPlainString()

private const val SECONDS_IN_AN_HOUR = 3600
