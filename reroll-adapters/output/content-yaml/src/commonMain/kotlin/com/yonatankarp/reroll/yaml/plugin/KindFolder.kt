package com.yonatankarp.reroll.yaml.plugin

/** A folder of a root that holds plugins of one [kind], each in a folder named for its id. Scanned in this order. */
enum class KindFolder(val word: String, val kind: Kind) {
    Rules("rules", Kind.Rules),
    Adventures("adventures", Kind.Adventure),
    Worlds("worlds", Kind.World),
}
