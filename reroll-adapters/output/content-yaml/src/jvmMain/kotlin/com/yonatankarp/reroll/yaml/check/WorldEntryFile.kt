package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.yaml.content.UnreadKind
import com.yonatankarp.reroll.yaml.library.WORLD_KINDS
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Values

/**
 * Each world kind as a kind no rule reads, its entries held to the shape of a world's entry: what every entry may
 * write first, its name, its book, its page and its text, then where the book puts it (`place`, which a keyed area must
 * name), a deity's pantheon, an NPC's faction and another book's fuller entry for it (`see`); a ruling may name what it
 * rules on (`about`).
 */
internal val WORLD_UNREAD: Map<String, UnreadKind> = WORLD_KINDS.mapValues { (folder, kind) ->
    UnreadKind(kind) { item -> worldEntry(item, area = folder == "areas", ruling = folder == "rulings") }
}

private fun worldEntry(item: Yaml, area: Boolean, ruling: Boolean): Decoded<Unit> = Keys.entry(item) {
    val read = listOf(
        required("id", Values.contentId),
        required("name", Values.words),
        required("source", Values.words),
        required("text", Values.text),
    )
    listOf("replaces", "playsAs", "reprint", "pantheon", "faction", "see").forEach { optional(it, Values.contentId) }
    optional("library", Values.list(Values.text))
    optional("page", Values.whole(least = 1))
    val place = if (area) required("place", Values.contentId) else optional("place", Values.contentId)
    if (ruling) optional("about", Values.list(Values.contentId))
    if (read.all { it != null } && (place != null || !area)) Unit else null
}
