package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.kernel.content.ContentKind

/**
 * The kinds of entry the rules play, each by the content folder that holds its entries and the kind its entries' ids
 * carry: classes and their subclasses, species, backgrounds, feats, features, spells, the items of the equipment
 * folder, monsters, pregens, the dungeon features a scene's check may be made against, the environmental effects a
 * scene puts the party in, the supernatural gifts a scene grants, and the diseases a scene exposes the party to; and the kinds the rules
 * know of and do not play yet, whose entries the content reader tells as not played: the conditions' glossary text
 * and the companions' stat blocks.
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
    "conditions" to ContentKind("condition"),
    "companions" to ContentKind("companion"),
    "dungeon-features" to ContentKind("dungeon-feature"),
    "environmental-effects" to ContentKind("environmental-effect"),
    "diseases" to ContentKind("disease"),
    "supernatural-gifts" to ContentKind("supernatural-gift"),
)
