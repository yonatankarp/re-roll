package com.yonatankarp.reroll.dnd.yaml

/** This entry as a feat, for the features it grants and its own rules; null for any entry but a feat. */
val DndEntry.asFeat: FeatEntry?
    get() = when (this) {
        is FeatEntry -> this
        is BackgroundEntry, is ClassEntry, is EquipmentEntry, is FeatureEntry, is MonsterEntry, is PregenEntry,
        is SpeciesEntry, is SpellEntry, is SubclassEntry, is DungeonFeatureEntry,
        is EnvironmentalEffectEntry, is DiseaseEntry, is SupernaturalGiftEntry, is UnplayedEntry,
        -> null
    }
