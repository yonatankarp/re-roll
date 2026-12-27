package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.yaml.adventure.D6Content
import com.yonatankarp.reroll.yaml.plugin.Storage
import com.yonatankarp.reroll.yaml.plugin.aStorage

/**
 * The adventure tale, which requires the books zed and amber, each a d6 plugin under the root `plugins`, their
 * manifests ending with [taleSays], [zedSays] and [amberSays], and each requiring what [requires] says of it, by id,
 * when it says anything. Zed's file of tricks is listed before its file of foes
 * and holds its tricks out of the order of their ids, as amber's does; tale's trick x replaces zed's trick b. Then
 * whatever else [write] writes.
 */
internal fun aShelfOfBooks(
    taleSays: String = "",
    zedSays: String = "",
    amberSays: String = "",
    requires: Map<String, List<String>> = emptyMap(),
    write: Storage.() -> Unit = {},
): Storage = aStorage {
    book("plugins/rules/zed", zedSays, requires["zed"].orEmpty())
    file("plugins/rules/zed/tricks/b.yaml", "- { id: zed:trick/b, name: B }\n- { id: zed:trick/a, name: A }\n")
    file("plugins/rules/zed/foes/a.yaml", "- { id: zed:foe/m, name: M, menace: 1 }\n")
    book("plugins/rules/amber", amberSays, requires["amber"].orEmpty())
    file("plugins/rules/amber/tricks/a.yaml", "- { id: amber:trick/z, name: Z }\n- { id: amber:trick/c, name: C }\n")
    book("plugins/adventures/tale", taleSays, requires["tale"] ?: listOf("zed", "amber"))
    file(
        "plugins/adventures/tale/tricks/a.yaml",
        "- { id: tale:trick/y, name: Y }\n- { id: tale:trick/x, name: X, replaces: zed:trick/b }\n",
    )
    file("plugins/adventures/tale/adventure.yaml", "title: T\nstartScene: start\n")
    file("plugins/adventures/tale/scenes.yaml", "- { id: start, text: S }\n")
    write()
}

// A manifest of a d6 plugin in [at], whose id is its folder's name, ending with [says].
private fun Storage.book(at: String, says: String, requires: List<String>) {
    val kind = if (at.contains("/adventures/")) "adventure" else "rules"
    val listed = requires.joinToString("") { "  - { plugin: $it, version: ^1 }\n" }
    file(
        "$at/plugin.yaml",
        "id: ${at.substringAfterLast('/')}\nkind: $kind\nversion: 1.0.0\nsdk: ^1\nsystem: d6@^1\n" +
            (if (listed.isEmpty()) "" else "requires:\n$listed") + "distribution: shipped\n" + says,
    )
}

/** The id of each entry the run plays under its own id, in the order they are listed. */
internal fun D6Content.entryIds(): List<String> = when (this) {
    is Content.Read -> entries.map { "${it.id}" }
    is Content.Refused -> error("Refused: $issues")
}

/** Each piece of the run's content not played yet, in the order told. */
internal fun D6Content.notPlayed(): List<Content.NotPlayed> = when (this) {
    is Content.Read -> notPlayed
    is Content.Refused -> error("Refused: $issues")
}
