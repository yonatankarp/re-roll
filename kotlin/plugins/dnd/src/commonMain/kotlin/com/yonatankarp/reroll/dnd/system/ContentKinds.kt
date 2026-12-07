package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.kernel.content.ContentKind

/**
 * The kinds of entry the rules play, each by the content folder that holds its entries and the kind its entries' ids
 * carry: classes and their subclasses, species, backgrounds, feats, features, spells, the items of the equipment
 * folder, monsters and pregens.
 */
internal val CONTENT_KINDS: Map<String, ContentKind> = mapOf(
    "classes" to ContentKind("class"),
    "subclasses" to ContentKind("subclass"),
    "species" to ContentKind("species"),
    "backgrounds" to ContentKind("background"),
    "feats" to ContentKind("feat"),
    "features" to ContentKind("feature"),
    "spells" to ContentKind("spell"),
    "equipment" to ContentKind("item"),
    "monsters" to ContentKind("monster"),
    "pregens" to ContentKind("pregen"),
)
