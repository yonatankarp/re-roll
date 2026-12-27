package com.yonatankarp.reroll.yaml.install

import com.yonatankarp.reroll.yaml.plugin.Kind

/**
 * A folder of the content folder that a zip installs into, a part of it at a time: its [word], the [kind] of plugin
 * it holds, none for a book's pictures or text, and the file [types] it may hold, data only, so nothing installed can
 * run.
 */
internal enum class PartFolder(val word: String, val kind: Kind?, val types: Set<String>) {
    Adventures("adventures", Kind.Adventure, PLUGIN_FILES),
    Rules("rules", Kind.Rules, PLUGIN_FILES),
    Worlds("worlds", Kind.World, PLUGIN_FILES),

    /** A book's pictures and the index that names them. */
    Assets("assets", null, setOf(".png", ".jpg", ".jpeg", ".webp", ".gif", ".json")),

    /** A book's text and its index. */
    Library("library", null, setOf(".md", ".json")),
    ;

    companion object {
        fun named(word: String?): PartFolder? = entries.firstOrNull { it.word == word }

        /** The folder a plugin of [kind] is installed in. */
        fun of(kind: Kind): PartFolder = when (kind) {
            Kind.Adventure -> Adventures
            Kind.Rules -> Rules
            Kind.World -> Worlds
        }
    }
}

/** What a plugin may hold: the files the scan reads. */
private val PLUGIN_FILES = setOf(".yaml", ".md", ".txt", ".png", ".jpg", ".jpeg", ".webp", ".mp3", ".ogg", ".wav", ".json")

/** The one file installed outside a part's folder: the glossary every book's rules terms are explained from. */
internal const val GLOSSARY = "library/glossary.json"
