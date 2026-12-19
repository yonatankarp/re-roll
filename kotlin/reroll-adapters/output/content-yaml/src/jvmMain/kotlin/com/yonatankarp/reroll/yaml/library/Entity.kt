package com.yonatankarp.reroll.yaml.library

/**
 * An entry of a plugin, as coverage reads it: its [id] (`plugin:kind/name`), its [plugin], the [book] a world plugin's
 * entry belongs to (the rules plugin that requires it) or null for its plugin's own, the [kind] its id names, its
 * [name], its plugin's [edition], the library headings it says it describes ([library]), the entries a ruling rules on
 * ([about]), another book's fuller entry for the same thing ([see]), whether it is a system's [lore], linked only where
 * a rule asks, its version in another edition ([reprint]), and whether it is an adventure's own, linked only by its
 * [library] and never by name ([linkOnly]).
 */
data class Entity(
    val id: String,
    val plugin: String,
    val book: String? = null,
    val kind: String,
    val name: String,
    val edition: String,
    val library: List<String> = emptyList(),
    val about: List<String> = emptyList(),
    val see: String? = null,
    val lore: Boolean = false,
    val reprint: String? = null,
    val linkOnly: Boolean = false,
) {
    /** The book the entry belongs to: a world plugin's entry its owning book's, any other its plugin's. */
    val ofBook: String get() = book ?: plugin
}
