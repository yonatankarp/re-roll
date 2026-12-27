package com.yonatankarp.reroll.dnd.yaml

/**
 * What this entry says of itself, its rules text as its file prints it: a spell's, a feature's, a feat's, a species', and
 * an item's where it has one; null for an item with none, as a weapon, and for every other entry.
 */
val DndEntry.text: String?
    get() = when (this) {
        is EquipmentEntry -> text
        is FeatureEntry -> text
        is SpellEntry -> text
        is FeatEntry -> text
        is SpeciesEntry -> text
        is BackgroundEntry, is ClassEntry, is MonsterEntry, is PregenEntry, is SubclassEntry, is DungeonFeatureEntry,
        is EnvironmentalEffectEntry, is DiseaseEntry, is SupernaturalGiftEntry, is UnplayedEntry,
        -> null
    }
