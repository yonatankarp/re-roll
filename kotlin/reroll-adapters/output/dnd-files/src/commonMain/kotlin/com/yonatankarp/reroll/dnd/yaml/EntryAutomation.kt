package com.yonatankarp.reroll.dnd.yaml

/** How much of this entry the rules play, as its file says; null for any entry but a feature. */
val DndEntry.automation: FeatureEntry.Automation?
    get() = when (this) {
        is FeatureEntry -> automation
        is BackgroundEntry, is ClassEntry, is EquipmentEntry, is FeatEntry, is MonsterEntry, is PregenEntry,
        is SpeciesEntry, is SpellEntry, is SubclassEntry, is DungeonFeatureEntry,
        is EnvironmentalEffectEntry, is DiseaseEntry, is SupernaturalGiftEntry, is UnplayedEntry,
        -> null
    }
