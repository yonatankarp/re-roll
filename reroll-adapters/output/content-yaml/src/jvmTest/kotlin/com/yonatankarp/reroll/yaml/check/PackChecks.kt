package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.adventure.D6Entries
import com.yonatankarp.reroll.yaml.adventure.D6Story
import com.yonatankarp.reroll.yaml.adventure.SceneLinks
import com.yonatankarp.reroll.yaml.content.UnreadKind
import com.yonatankarp.reroll.yaml.library.CoverageSystem
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.Storage
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.run.D6Adventure
import com.yonatankarp.reroll.yaml.run.D6Read
import com.yonatankarp.reroll.yaml.run.manifest
import com.yonatankarp.reroll.yaml.run.story

/** The tale, an adventure in main/ whose story starts at its one scene, `start`. */
internal const val TALE = "main/adventures/tale"

/**
 * The plugins under [roots] of this storage checked for d6: each adventure refused for what [bound] finds, or else its
 * scenes linking what [linked] gives and its encounters fielding [fighters], the folders of the kinds [unread] names (folder to kind) left out, by d6's files as by its runs, and taken in any shape, but the ids [references] say they name held to the run, each entry handed to [lint], and the libraries held to the entities.
 */
internal fun Storage.checked(
    vararg roots: String = arrayOf("main"),
    bound: (PluginId, D6Adventure, D6Read) -> List<Issue> = { _, _, _ -> emptyList() },
    unread: Map<String, String> = emptyMap(),
    references: List<UnreadReference> = emptyList(),
    lint: (Yaml) -> List<String> = { emptyList() },
    fighters: Set<String> = emptySet(),
    linked: (SceneLinks<D6Check>) -> List<String> = SceneLinks<D6Check>::written,
): PackReport = checkPack(
    Folders(folder), roots.toList(), D6System.definition, unreadBy(unread.keys), D6Story(),
    { id, adventure, content -> bound(id, adventure, content).takeIf { it.isNotEmpty() }?.let { RunBound.Refused(it) } ?: RunBound.Linking(fighters, linked) },
    unread.mapValues { (_, kind) -> anyShape(kind) }, references, lint, D6_COVERAGE,
)

/**
 * The plugins under main/ of this storage checked for d6, with the kinds no rule reads that [unread] holds, of which
 * d6's files leave [leftOut] out of a run.
 */
internal fun Storage.checkedWith(unread: Map<String, UnreadKind>, leftOut: Set<String> = unread.keys): PackReport =
    checkPack(Folders(folder), listOf("main"), D6System.definition, unreadBy(leftOut), D6Story(), { _, _, _ -> RunBound.Linking(linked = SceneLinks<D6Check>::written) }, unread, emptyList(), { emptyList() }, D6_COVERAGE)

/** d6's files, leaving a rules plugin's rulings and [folders] out of a run, as D&D's leave its kinds not played yet. */
private fun unreadBy(folders: Set<String>) = D6Entries(leftUnread = setOf("rulings") + folders)

/** A kind no rule reads, of the [kind] its ids carry, whose entries may take any shape. */
internal fun anyShape(kind: String) = UnreadKind(kind) { Decoded.Read(Unit) }

/** What coverage needs of d6, which has no lore, no edition and nothing it plays that a glossary names. */
internal val D6_COVERAGE = CoverageSystem("d6", { it.orEmpty() }, emptySet(), emptyList())

/** The issues of what checking this storage found, in the order found. */
internal fun Storage.issues(): List<Issue> = checked().findings.map { it.issue }

/** The tale, shipped or [private], with its one foe, `tale:foe/x`; shipped, it names the [licence] given. */
internal fun Storage.tale(private: Boolean = false, scenes: String = "- { id: start, text: S }\n", licence: String? = "GPL-3.0-or-later") {
    if (private) {
        file(
            "$TALE/plugin.yaml",
            "id: tale\nkind: adventure\nversion: 1.0.0\nsdk: ^1\nsystem: d6@^1\ndistribution: private\n",
        )
    } else {
        manifest(TALE, licence = licence)
    }
    story(TALE)
    file("$TALE/scenes.yaml", scenes)
    file("$TALE/foes/a.yaml", "- { id: tale:foe/x }\n")
}

/** A credit of the [file] in the tale's `assets/`, under a licence that lets it ship. */
internal fun credit(file: String) =
    """{ "file": "$file", "title": "T", "author": "A", "source": "https://example.org/x", "licence": "CC0-1.0" }"""

/** The tale's credits, of each of [files]. */
internal fun Storage.credits(vararg files: String) {
    file("$TALE/assets/credits.json", files.joinToString(", ", "[", "]") { credit(it) })
}

/** An issue of the tale's [file], as the check tells it. */
internal fun ofTale(file: String, message: String) = Issue("tale", "$TALE/$file", message)
