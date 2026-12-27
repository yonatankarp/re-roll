package com.yonatankarp.reroll.importer.approve

import com.yonatankarp.reroll.importer.draft.writeWhole
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.value.same
import com.yonatankarp.reroll.importer.yaml.Rewrite
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import com.yonatankarp.reroll.importer.yaml.yamlText
import java.io.File
import java.nio.file.Files

/** A value both the draft and a person changed in an approved entry, at its [path], the person's value kept. */
data class ApproveConflict(val slug: String, val path: String)

/**
 * What approving did: the entries written whole ([approved]: new ones, or ones that only ever held their draft), the
 * slugs asked for with no draft ([missing]), the entries given the draft's changes with their hand edits kept
 * ([merged]), the [conflicts], and the approved entries kept as they are with no earlier draft to merge against
 * ([noBase]).
 */
data class ApproveResult(
    val approved: List<String>,
    val missing: List<String>,
    val merged: List<String>,
    val conflicts: List<ApproveConflict>,
    val noBase: List<String>,
)

/** What to approve: [plugin]'s drafts of [folder], the [slugs] named or every one (null), into a rules plugin of [system]. */
class ApproveRequest(
    val books: File,
    val system: String,
    val plugin: String,
    val folder: String,
    val slugs: List<String>?,
    /** The rules plugins the plugin's manifest is to require, in order, written where it has none. */
    val requires: List<String>,
    /** Reads an older draft file by slug, to merge against in place of the base approve recorded; null where none. */
    val readBase: ((String) -> String?)? = null,
    /** Works out and tells what approving would do, and writes nothing. */
    val dryRun: Boolean = false,
)

private val safeName = JsRegex("^[a-z0-9][a-z0-9.-]*$")

/**
 * Approves drafts: copies each to `<books>/rules/<plugin>/<folder>`, where the rules are read, writing the plugin's
 * manifest if it has none. An entry already approved is merged three ways rather than replaced, against the draft it
 * was approved from (recorded under `import/<plugin>/.approved/<folder>`, or read by [ApproveRequest.readBase]), so
 * hand edits and comments survive a re-import; with no such draft it is kept as it is. Each draft approved is recorded
 * as the next merge's base. [rewrite] writes a merged entry into its file; where it cannot place a change, the file is
 * left as it is, each change it could not place is told as a conflict, and the draft is not recorded, so the next
 * approve tries again.
 */
fun approveImport(request: ApproveRequest, rewrite: (text: String, merged: Value?) -> Rewrite): ApproveResult {
    require(safeName.test(request.plugin)) { "Invalid plugin id: \"${request.plugin}\"" }
    require(safeName.test(request.folder)) { "Invalid content folder: \"${request.folder}\"" }
    val importRoot = request.books.resolve("import/${request.plugin}")
    val draftRoot = importRoot.resolve(request.folder)
    val recordedRoot = importRoot.resolve(".approved/${request.folder}")
    val pluginRoot = request.books.resolve("rules/${request.plugin}")
    fun write(file: File, text: String) {
        if (!request.dryRun) writeWhole(file, text)
    }

    val available = draftsIn(draftRoot)
    val wanted = request.slugs ?: available
    val missing = wanted.filter { it !in available }

    val manifest = pluginRoot.resolve("plugin.yaml")
    if (!manifest.exists()) write(manifest, manifestOf(request))

    fun baseOf(slug: String): Value? {
        val read = request.readBase
        if (read != null) return read(slug)?.let { draftEntry(it) }
        val recorded = recordedRoot.resolve("$slug.yaml")
        return if (recorded.exists()) readYamlValue(recorded.readText()) else null
    }

    val approved = mutableListOf<String>()
    val merged = mutableListOf<String>()
    val conflicts = mutableListOf<ApproveConflict>()
    val noBase = mutableListOf<String>()
    for (slug in wanted) {
        if (slug !in available) continue
        val draft = draftEntry(draftRoot.resolve("$slug.yaml").readText())
        val target = pluginRoot.resolve("${request.folder}/$slug.yaml")
        fun record() = write(recordedRoot.resolve("$slug.yaml"), yamlText(draft ?: Value.Null))
        if (!target.exists()) {
            write(target, yamlText(Value.Sequence(listOf(draft ?: Value.Null))))
            record()
            approved += slug
            continue
        }
        val old = target.readText()
        val current = (readYamlValue(old) as? Value.Sequence)?.items?.firstOrNull()
        if (same(current, draft)) {
            record()
            continue
        }
        val base = baseOf(slug)
        // Without the draft the entry came from, a difference can't be told apart from a hand edit, so it stays.
        if (base == null) {
            noBase += slug
            continue
        }
        val result = mergeEntry(base, draft, current)
        conflicts += result.conflicts.map { ApproveConflict(slug, it) }
        when (val rewritten = rewrite(old, result.value)) {
            Rewrite.Unchanged -> record()
            is Rewrite.Rewritten -> {
                write(target, rewritten.text)
                if (same(current, base)) approved += slug else merged += slug
                record()
            }
            is Rewrite.Unplaced -> conflicts += rewritten.paths.map { ApproveConflict(slug, it) }
        }
    }
    return ApproveResult(approved, missing, merged, conflicts, noBase)
}

// The slugs of the drafts under [root], links left out, in the order of their paths' UTF-16 units.
private fun draftsIn(root: File): List<String> {
    if (!root.exists() || Files.isSymbolicLink(root.toPath())) return emptyList()
    return root.walkTopDown().onEnter { !Files.isSymbolicLink(it.toPath()) }
        .filter { it.isFile && !Files.isSymbolicLink(it.toPath()) && it.name.endsWith(".yaml") }
        .map { it.relativeTo(root).invariantSeparatorsPath.removeSuffix(".yaml") }
        .sortedWith { a, b -> a.compareTo(b) }
        .toList()
}

// A draft file's entry, refusing a file that is not a draft.
private fun draftEntry(text: String): Value? {
    val draft = readYamlValue(text) as? Value.Mapping
    require(
        draft != null && draft["sourceHash"] is Value.Text && draft["notes"] is Value.Sequence &&
            (draft["status"] == Value.Text("encoded") || draft["status"] == Value.Text("textOnly")),
    ) { "Not a draft file" }
    return draft["entry"]
}

private fun manifestOf(request: ApproveRequest): String = yamlText(
    Value.Mapping(
        listOf(
            "id" to Value.Text(request.plugin),
            "kind" to Value.Text("rules"),
            "version" to Value.Text("1.0.0"),
            "sdk" to Value.Text("^1"),
            "system" to Value.Text("${request.system}@^1"),
            "requires" to Value.Sequence(
                request.requires.map { Value.Mapping(listOf("plugin" to Value.Text(it), "version" to Value.Text("^1"))) },
            ),
            "distribution" to Value.Text("private"),
        ),
    ),
)
