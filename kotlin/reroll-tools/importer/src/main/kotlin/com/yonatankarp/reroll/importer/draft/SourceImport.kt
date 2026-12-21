package com.yonatankarp.reroll.importer.draft

import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import com.yonatankarp.reroll.kernel.dice.hashText
import java.io.File

/**
 * A book's [text] to draft into [folder] of [plugin] under the [books] folder, by [system]: the [knownIds] of the rules
 * it requires, a reviewed entry by its id ([contentOf]), and the [encodings] written ahead of time, by slug. Each
 * source drafted is told to [onProgress] as a count of the sources to draft.
 */
class SourceRequest(
    val books: File,
    val system: ImportSystem,
    val plugin: String,
    val folder: String,
    val text: String,
    val knownIds: List<String>,
    val contentOf: (String) -> Value?,
    val encodings: Map<String, Value>,
    val onProgress: (done: Int, total: Int) -> Unit,
)

/**
 * What drafting a book's text did: the sources it went through ([total]), the drafts [written] this run, of them
 * those [encoded] (some [reused] from reviewed entries) and those [textOnly], those [skippedAlreadyDone] since their
 * text has not changed, and the names [unparsed], [invalid] and left out as [duplicates].
 */
data class SourceSummary(
    val total: Int,
    val written: Int,
    val encoded: Int,
    val reused: Int,
    val textOnly: Int,
    val skippedAlreadyDone: Int,
    val unparsed: List<String>,
    val invalid: List<String>,
    val duplicates: List<String>,
)

/**
 * Drafts each source the system's import kind for the folder cuts from the text, under the books folder's
 * `import/<plugin>/<folder>`, with a `report.md` of what to look at. A source whose draft was made from the same text
 * is passed over, so a run stopped part way goes on where it stopped; each draft is written whole as it is made. A
 * reviewed entry of the rules with the same text lends its mechanics; an encoding written ahead of time is checked,
 * and one rejected is told in the draft's notes. A plugin id or folder not safe as a file name, or a folder the system
 * cannot import, is refused.
 */
fun importSource(request: SourceRequest): SourceSummary {
    require(safeName.test(request.plugin)) { "Invalid plugin id: \"${request.plugin}\"" }
    require(safeName.test(request.folder)) { "Invalid content folder: \"${request.folder}\"" }
    val kind = requireNotNull(request.system.importKinds[request.folder]) {
        "System ${request.system.id} can't import \"${request.folder}\" yet"
    }
    return importWith(request, kind)
}

private fun <S : ImportSource> importWith(request: SourceRequest, kind: ImportKind<S>): SourceSummary {
    val (plugin, folder) = request.plugin to request.folder
    val split = splitSource(kind, request.text)
    val root = request.books.resolve("import/$plugin/$folder")
    val unparsed = mutableListOf<String>()
    val invalid = mutableListOf<String>()
    var written = 0
    var encoded = 0
    var reused = 0
    var textOnly = 0
    var skipped = 0
    val reportLines = mutableListOf<String>()

    split.sources.forEachIndexed { index, source ->
        request.onProgress(index + 1, split.sources.size)
        val problem = source.problem
        if (problem != null) {
            unparsed += source.name
            reportLines += "- **${source.name}:** not imported: $problem"
            return@forEachIndexed
        }
        val file = root.resolve("${source.slug}.yaml")
        val sourceHash = hashText(source.text)
        if (file.exists() && hashOfDraft(file.readText()) == sourceHash) {
            skipped += 1
            return@forEachIndexed
        }
        val referenceId = request.knownIds.find { it.endsWith(":${kind.idPrefix}/${source.slug}") }
        val reference = referenceId?.let(request.contentOf)?.takeIf { kind.matchesReference(source, it) }
        val check = request.encodings[source.slug]?.let { kind.validateProvided(it, source) }
        val built = kind.build(source, (check as? Checked.Passed)?.encoding, reference, plugin, request.knownIds)
        val refusals = request.system.refusals(folder, built.entry)
        if (refusals.isNotEmpty()) {
            invalid += source.name
            reportLines += "- **${source.name}:** invalid draft: ${refusals.joinToString("; ")}"
            return@forEachIndexed
        }
        val status = statusOf(built.entry)
        val rejected = (check as? Checked.Rejected)?.let { listOf("mechanics rejected: ${it.problems.joinToString(" ")}") }.orEmpty()
        val notes = built.notes + rejected
        writeWhole(file, DraftFile(sourceHash, status, notes, built.entry).text())
        written += 1
        if (reference != null) reused += 1
        when (status) {
            DraftStatus.Encoded -> encoded += 1
            DraftStatus.TextOnly -> textOnly += 1
        }
        if (notes.isNotEmpty()) reportLines += "- **${source.name}:** ${notes.joinToString("; ")}"
    }

    val summary = SourceSummary(
        split.sources.size, written, encoded, reused, textOnly, skipped, unparsed, invalid, split.duplicates,
    )
    writeWhole(root.resolve("report.md"), reportOf(plugin, folder, summary, reportLines))
    return summary
}

// The source hash a draft's file records, or null where the file is not a draft.
private fun hashOfDraft(text: String): String? {
    val draft = readYamlValue(text) as? Value.Mapping ?: return null
    val notes = draft["notes"] as? Value.Sequence ?: return null
    val status = (draft["status"] as? Value.Text)?.text
    if (DraftStatus.entries.none { it.word == status } || notes.items.any { it !is Value.Text }) return null
    return (draft["sourceHash"] as? Value.Text)?.text
}

private fun reportOf(plugin: String, folder: String, summary: SourceSummary, lines: List<String>): String = (
    listOf(
        "# Import report: $plugin $folder",
        "",
        "Entries with mechanics passed automatic checks, which can still miss errors. Nothing here loads in the game until it's approved.",
        "",
        "Entries: ${summary.total}. Written this run: ${summary.written} (${summary.encoded} with mechanics, including " +
            "${summary.reused} reused from reviewed entries; ${summary.textOnly} text only). Already done: ${summary.skippedAlreadyDone}.",
        "",
    ) +
        (if (summary.duplicates.isEmpty()) emptyList() else listOf("Duplicate names skipped: ${summary.duplicates.joinToString(", ")}", "")) +
        listOf("## Entries to look at", "") +
        lines.ifEmpty { listOf("None.") } +
        ""
    ).joinToString("\n")
