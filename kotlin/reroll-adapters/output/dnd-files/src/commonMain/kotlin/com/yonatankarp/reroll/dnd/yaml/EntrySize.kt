package com.yonatankarp.reroll.dnd.yaml

/** The size this entry is written as, such as medium; null for any entry but a species. */
val DndEntry.size: String?
    get() = when (this) {
        is SpeciesEntry -> size
        is BackgroundEntry, is ClassEntry, is EquipmentEntry, is FeatEntry, is FeatureEntry, is MonsterEntry,
        is PregenEntry, is SpellEntry, is SubclassEntry, is DungeonFeatureEntry,
        is EnvironmentalEffectEntry, is DiseaseEntry, is SupernaturalGiftEntry, is UnplayedEntry,
        -> null
    }
