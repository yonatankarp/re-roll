package com.yonatankarp.reroll.importer.draft

import com.yonatankarp.reroll.importer.model.ModelClient
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import java.io.File

/**
 * A book's [text] to draft into [folder] of [plugin] under the [books] folder, by [system]: the [knownIds] of the rules
 * it requires, a reviewed entry by its id ([contentOf]), and the [encodings] written ahead of time, by slug, or null
 * where the [client]'s model is asked instead. Each source drafted is told to [onProgress] as a count of the sources
 * to draft. Only the sources [only] takes are drafted, each under [drafts]' `<plugin>/<folder>`.
 */
class SourceRequest(
    val books: File,
    val system: ImportSystem,
    val plugin: String,
    val folder: String,
    val text: String,
    val knownIds: List<String>,
    val contentOf: (String) -> Value?,
    val encodings: Map<String, Value>?,
    val client: ModelClient,
    val onProgress: (done: Int, total: Int) -> Unit,
    val drafts: File = books.resolve("import"),
    val only: (ImportSource) -> Boolean = { true },
)

/**
 * What drafting a book's text did: the sources it went through ([total], those it was asked to draft), the drafts [written] this run, of them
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
 * Drafts each source the system's import kind for the folder cuts from the text and the request takes, under the
 * request's drafts folder's `<plugin>/<folder>` (the books folder's `import` unless named), with a `report.md` of what to look at. A source whose draft was made from the same text
 * is passed over, so a run stopped part way goes on where it stopped; each draft is written whole as it is made. A
 * reviewed entry of the rules with the same text lends its mechanics; an encoding written ahead of time is checked,
 * and one rejected is told in the draft's notes; where none are given, a model is asked for each source no reviewed
 * entry lends to, and one whose every answer failed is told in the notes with the last answer's problems. A model
 * that cannot be asked stops the run. A plugin id or folder not safe as a file name, or a folder the system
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
    val selected = split.sources.filter(request.only)
    val root = request.drafts.resolve("$plugin/$folder")
    val unparsed = mutableListOf<String>()
    val invalid = mutableListOf<String>()
    var written = 0
    var encoded = 0
    var reused = 0
    var textOnly = 0
    var skipped = 0
    val reportLines = mutableListOf<String>()

    selected.forEachIndexed { index, source ->
        request.onProgress(index + 1, selected.size)
        val problem = source.problem
        if (problem != null) {
            unparsed += source.name
            reportLines += "- **${source.name}:** not imported: $problem"
            return@forEachIndexed
        }
        val file = root.resolve("${source.slug}.yaml")
        val sourceHash = sourceHashOf(source.text)
        if (file.exists() && hashOfDraft(file.readText()) == sourceHash) {
            skipped += 1
            return@forEachIndexed
        }
        val referenceId = request.knownIds.find { it.endsWith(":${kind.idPrefix}/${source.slug}") }
        val reference = referenceId?.let(request.contentOf)?.takeIf { kind.matchesReference(source, it) }
        val check = request.encodings?.get(source.slug)?.let { kind.validateProvided(it, source) }
        val asked = if (reference == null && request.encodings == null) runJob(kind.job(source), request.client, SEED, TEMPERATURE) else null
        val draft = (check as? Checked.Passed)?.encoding ?: (asked as? JobResult.Written)?.output
        val built = kind.build(source, draft, reference, plugin, request.knownIds)
        val refusals = request.system.refusals(folder, built.entry)
        if (refusals.isNotEmpty()) {
            invalid += source.name
            reportLines += "- **${source.name}:** invalid draft: ${refusals.joinToString("; ")}"
            return@forEachIndexed
        }
        val status = built.status ?: statusOf(built.entry)
        val failed = (asked as? JobResult.Failed)?.let { "mechanics rejected after $MAX_ATTEMPTS attempts: ${it.problems.joinToString(" ")}" }
        val rejected = (check as? Checked.Rejected)?.let { "mechanics rejected: ${it.problems.joinToString(" ") { problem -> problem.message }}" }
        val notes = built.notes + listOfNotNull(failed, rejected)
        writeWhole(file, DraftFile(sourceHash, status, notes, built.entry).text())
        written += 1
        if (built.reused) reused += 1
        when (status) {
            DraftStatus.Encoded -> encoded += 1
            DraftStatus.TextOnly -> textOnly += 1
        }
        if (notes.isNotEmpty()) reportLines += "- **${source.name}:** ${notes.joinToString("; ")}"
    }

    val summary = SourceSummary(
        selected.size, written, encoded, reused, textOnly, skipped, unparsed, invalid, split.duplicates,
    )
    // A run that writes no draft keeps the report of the run that made them, so over unchanged text it changes no file.
    // shortcut: a source newly unparsed or invalid while every other is already done is told only in the summary;
    // compare the report's lines when that matters.
    val report = root.resolve("report.md")
    if (written > 0 || !report.isFile) writeWhole(report, reportOf(plugin, folder, summary, reportLines))
    return summary
}

// The first seed a model is asked from, and how freely it answers: a little, so a retry can differ.
private const val SEED = 42
private const val TEMPERATURE = 0.2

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
