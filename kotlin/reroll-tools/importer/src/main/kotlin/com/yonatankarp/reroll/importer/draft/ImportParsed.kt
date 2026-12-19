package com.yonatankarp.reroll.importer.draft

import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.kernel.dice.hashText
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** What parsing a page wrote: the drafts [written], the slugs [invalid] and [duplicates] left out, and the notes on what is not played. */
data class ParsedSummary(val written: Int, val invalid: List<String>, val duplicates: List<String>, val notAutomated: Int)

private val safeName = JsRegex("^[a-z0-9][a-z0-9.-]*$")

/**
 * Writes the entries [system]'s parser for [folder] reads from a book's [html] as drafts of [plugin] under the [books]
 * folder's `import/<plugin>/<folder>`, each known by the hash of the whole page. A slug met again is left out as a
 * duplicate; an entry the system does not accept, or a slug not safe as a file name, as invalid. A plugin id or folder
 * not safe as a file name, or a folder the system has no parser for, is refused.
 */
fun importParsed(books: File, system: ImportSystem, plugin: String, folder: String, html: String): ParsedSummary {
    require(safeName.regex.containsMatchIn(plugin)) { "Invalid plugin id: \"$plugin\"" }
    require(safeName.regex.containsMatchIn(folder)) { "Invalid content folder: \"$folder\"" }
    val parser = requireNotNull(system.parsers[folder]) { "System ${system.id} can't parse \"$folder\" yet" }
    val sourceHash = hashText(html)
    val seen = mutableSetOf<String>()
    val invalid = mutableListOf<String>()
    val duplicates = mutableListOf<String>()
    var written = 0
    var notAutomated = 0
    for (parsed in parser.parse(html, plugin)) {
        if (!seen.add(parsed.slug)) {
            duplicates += parsed.slug
            continue
        }
        if (!system.accepts(folder, parsed.entry) || !safeName.regex.containsMatchIn(parsed.slug)) {
            invalid += parsed.slug
            continue
        }
        val draft = DraftFile(sourceHash, statusOf(parsed.entry), parsed.notes, parsed.entry)
        replaceAtomically(books.resolve("import/$plugin/$folder/${parsed.slug}.yaml"), draft.text())
        written += 1
        notAutomated += parsed.notes.size
    }
    return ParsedSummary(written, invalid, duplicates, notAutomated)
}

// An entry that says its automation is text only tells its rules.
private fun statusOf(entry: Value): DraftStatus {
    val automation = (entry as? Value.Mapping)?.entries?.firstOrNull { it.first == "automation" }?.second
    return if (automation == Value.Text("text")) DraftStatus.TextOnly else DraftStatus.Encoded
}

/** Writes [text] to [file] whole or not at all: to a file beside it, then moved over it. */
internal fun replaceAtomically(file: File, text: String) {
    file.parentFile.mkdirs()
    val written = File.createTempFile(".${file.name}", ".tmp", file.parentFile)
    written.writeText(text)
    Files.move(written.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
}
