package com.yonatankarp.reroll.yaml.run

import com.yonatankarp.reroll.application.port.input.play.Table
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.yaml.adventure.D6Entries
import com.yonatankarp.reroll.yaml.adventure.D6Entry
import com.yonatankarp.reroll.yaml.adventure.D6Story
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.Storage
import com.yonatankarp.reroll.yaml.plugin.aStorage

/** A d6 adventure, as it is handed to be set out. */
internal typealias D6Adventure = Adventure<GainLuck, HasLuck, D6Check, D6Encounter>

/** What d6 adventures are read from. */
internal typealias D6Source = YamlContentSource<D6Entry, GainLuck, HasLuck, D6Check, D6Encounter>

/** The adventures of d6 under [roots] of this storage, each set out by [tables]. */
internal fun Storage.source(vararg roots: String, tables: (PluginId, D6Adventure, D6Read) -> Opened = Tables()): D6Source =
    YamlContentSource(Folders(folder), roots.toList(), D6System.definition, D6Entries(), D6Story(), tables)

/**
 * A manifest written with the [version], the [sdk], the rule [system], the ranges of what it [requires] and the
 * [attribution] it asks for and the [licence] it names, if any, as given.
 */
internal fun Storage.manifest(
    at: String,
    version: String = "1.0.0",
    sdk: String = "^1",
    system: String = "d6@^1",
    requires: List<Pair<String, String>> = emptyList(),
    attribution: String? = null,
    licence: String? = null,
) {
    val kind = if (at.contains("/adventures/")) "adventure" else "rules"
    val listed = requires.joinToString("") { (plugin, range) -> "  - { plugin: $plugin, version: $range }\n" }
    file(
        "$at/plugin.yaml",
        "id: ${at.substringAfterLast('/')}\nkind: $kind\nversion: $version\nsdk: $sdk\nsystem: $system\n" +
            (if (listed.isEmpty()) "" else "requires:\n$listed") + "distribution: shipped\n" +
            attribution?.let { "attribution: \"$it\"\n" }.orEmpty() + licence?.let { "licence: \"$it\"\n" }.orEmpty(),
    )
}

/** A storage holding the story of the tale, in main/, and the plugins [write] writes. */
internal fun aTale(write: Storage.() -> Unit) = aStorage {
    story("main/adventures/tale")
    write()
}

/** An adventure's story in [at] that starts, and ends, at the scene [start]. */
internal fun Storage.story(at: String, start: String = "start") {
    file("$at/adventure.yaml", "title: T\nstartScene: $start\n")
    file("$at/scenes.yaml", "- { id: $start, text: S }\n")
}

/**
 * What the author is told when [adventure] does not open, or nothing when it does. Why a file could not be read is in
 * the YAML reader's own words, so it is compared only as "cannot read", but for a file that leads out of the storage.
 */
internal fun D6Source.issuesOf(adventure: String): List<Issue> = when (val opened = open(PluginId.of(adventure))) {
    is Opened.Ready -> emptyList()
    is Opened.Refused -> opened.issues.map {
        val unread = it.message.startsWith("cannot read: ") && !it.message.contains("path escapes storage root")
        if (unread) it.copy(message = "cannot read") else it
    }
}

/** The table [adventure] is set out at, or null when it does not open. */
internal fun D6Source.tableOf(adventure: String): Table? = when (val opened = open(PluginId.of(adventure))) {
    is Opened.Ready -> opened.table
    is Opened.Refused -> null
}

/** An issue of no file, as choosing a run's plugins tells it. */
internal fun told(plugin: String, message: String) = Issue(plugin, null, message)
