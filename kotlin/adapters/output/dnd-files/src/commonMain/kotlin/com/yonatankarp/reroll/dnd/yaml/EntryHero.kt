package com.yonatankarp.reroll.dnd.yaml

/** The hero this entry is played as: a pregen's, when its file names one; null for every other entry. */
val DndEntry.hero: String?
    get() = when (this) {
        is PregenEntry -> hero
        is BackgroundEntry, is ClassEntry, is EquipmentEntry, is FeatEntry, is FeatureEntry, is MonsterEntry,
        is SpeciesEntry, is SpellEntry, is SubclassEntry, is UnplayedEntry,
        -> null
    }
