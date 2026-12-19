package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.content.readContent
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.Storage
import com.yonatankarp.reroll.yaml.plugin.aStorage

/** The folder of the adventure a. */
internal const val A = "plugins/adventures/a"

/** What a run of d6 reads. */
internal typealias D6Content = Content<D6Entry, GainLuck, HasLuck, D6Check, D6Encounter>

/** A plugin for d6 in [at], a folder under the root `plugins`, requiring each of [requires]. */
internal fun Storage.d6Plugin(at: String, requires: List<String> = emptyList()) =
    plugin(at, kind = if (at.contains("/adventures/")) "adventure" else "rules", requires = requires, system = "d6")

/**
 * The adventure a for d6, with [files] in its folder by name: unless they say otherwise, an `adventure.yaml` that
 * starts at the scene start, and a `scenes.yaml` of that scene alone, which ends the adventure. A file given as null
 * is not written. Then whatever else [write] writes.
 */
internal fun anAdventure(files: Map<String, String?> = emptyMap(), write: Storage.() -> Unit = {}): Storage = aStorage {
    d6Plugin(A)
    val story = mapOf("adventure.yaml" to "title: T\nstartScene: start\n", "scenes.yaml" to "- { id: start, text: S }\n")
    for ((name, text) in story + files) if (text != null) file("$A/$name", text)
    write()
}

/** The adventure a with one file, [name], holding [text]. */
internal fun anAdventureWith(name: String, text: String?): Storage = anAdventure(mapOf(name to text))

/**
 * What a run of [requested], one of the plugins under the root `plugins`, reads for [system], asking [files] for its
 * entries and [story] for its parts.
 */
internal fun Storage.read(
    requested: String = "a",
    story: D6Story = D6Story(),
    system: SystemDefinition = D6System.definition,
    files: D6Entries = D6Entries(),
): D6Content {
    val catalog = scan("plugins")
    val selected = when (val selection = Selection.of(catalog.installed, PluginId.of(requested), listOf(system))) {
        is Selection.Selected -> selection
        is Selection.Refused -> error("Refused: ${selection.findings}")
    }
    return readContent(Folders(folder), catalog, selected, files, story)
}

/** What the author of the adventure a is told, each in [file] of its folder. */
internal fun inAdventure(file: String, vararg messages: String): List<Issue> = messages.map { Issue("a", "$A/$file", it) }
