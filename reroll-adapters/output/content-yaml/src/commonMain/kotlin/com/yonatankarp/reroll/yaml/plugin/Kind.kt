package com.yonatankarp.reroll.yaml.plugin

/** What a manifest says its plugin is, as its `kind` writes it. */
enum class Kind(val word: String) {
    Rules("rules"),
    Adventure("adventure"),

    /** A plugin of lore, which names no rule system and is read by none, in a root's `worlds/`. */
    World("world"),
}
