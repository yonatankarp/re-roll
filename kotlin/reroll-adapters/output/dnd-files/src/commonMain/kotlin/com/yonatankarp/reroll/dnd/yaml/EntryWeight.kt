package com.yonatankarp.reroll.dnd.yaml

/** What this entry weighs, in pounds, as its file writes it; null for an item with no weight written and any other entry. */
val DndEntry.weight: Double?
    get() = when (this) {
        is EquipmentEntry -> weight
        is BackgroundEntry, is ClassEntry, is FeatEntry, is FeatureEntry, is MonsterEntry, is PregenEntry,
        is SpeciesEntry, is SpellEntry, is SubclassEntry, is DungeonFeatureEntry,
        is EnvironmentalEffectEntry, is DiseaseEntry, is SupernaturalGiftEntry, is UnplayedEntry,
        -> null
    }
