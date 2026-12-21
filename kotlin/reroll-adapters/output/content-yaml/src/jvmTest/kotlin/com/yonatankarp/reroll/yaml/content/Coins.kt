package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.content.ContentKind
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.version.CaretRange
import com.yonatankarp.reroll.kernel.version.Version
import com.yonatankarp.reroll.yaml.adventure.D6Story
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.Storage

/** A rule system for these tests, whose plugins hold cards, in `cards/`, and tokens, in `tokens/`. */
internal val coins = SystemDefinition(
    PluginId.of("coins"),
    Version.of("1.0.0"),
    CaretRange.of("^1"),
    Outcomes(listOf(Outcomes.Key("hit"))),
    mapOf("cards" to ContentKind("card"), "tokens" to ContentKind("token")),
)

/** A plugin of coins in [at], a folder under the root `plugins`, requiring each of [requires]. */
internal fun Storage.coinsPlugin(at: String, requires: List<String> = emptyList()) =
    plugin(at, kind = if (at.contains("/adventures/")) "adventure" else "rules", requires = requires, system = "coins")

/** The files of the adventure in [root] that tell its story, which are not its content. */
internal fun Storage.story(root: String) {
    file("$root/adventure.yaml", "title: Test\nstartScene: start\n")
    file("$root/scenes.yaml", "- { id: start, text: The end. }\n")
}

/** The content of a run of [requested], one of the plugins under the root `plugins`, read through [files]. */
internal fun Storage.content(
    requested: String,
    files: CardFiles = CardFiles(),
): Content<Card, GainLuck, HasLuck, D6Check, D6Encounter> {
    val catalog = scan("plugins")
    val selected = when (val selection = Selection.of(catalog.installed, PluginId.of(requested), listOf(coins))) {
        is Selection.Selected -> selection
        is Selection.Refused -> error("Refused: ${selection.findings}")
    }
    return readContent(Folders(folder), catalog, selected, files, D6Story())
}

/**
 * What a run's author is told. Why a file could not be read is in the YAML reader's own words, so it is compared
 * only as "cannot read", but for a file that leads out of the storage.
 */
internal fun Content<*, *, *, *, *>.issues(): List<Issue> = when (this) {
    is Content.Read -> emptyList()
    is Content.Refused -> issues.map {
        val unread = it.message.startsWith("cannot read: ") && !it.message.contains("path escapes storage root")
        if (unread) it.copy(message = "cannot read") else it
    }
}

/** The name of the card that plays for each of [ids], or null for an id no card plays for. */
internal fun Content<Card, *, *, *, *>.plays(ids: List<String>): Map<String, String?> = cards(ids).mapValues { it.value?.name }

/** The card that plays for each of [ids], or null for an id no card plays for. */
internal fun Content<Card, *, *, *, *>.cards(ids: List<String>): Map<String, Card?> = when (this) {
    is Content.Read -> ids.associateWith { library.entry(requireNotNull(ContentId.parse(it))) }
    is Content.Refused -> error("Refused: $issues")
}

internal fun issue(plugin: String, file: String, message: String) = Issue(plugin, file, message)
