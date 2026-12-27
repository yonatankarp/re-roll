package com.yonatankarp.reroll.dnd.yaml

/** What the content calls this entry, as its file prints it; null for an entry of a kind the rules do not play. */
val DndEntry.name: String?
    get() = when (this) {
        is BackgroundEntry -> name
        is ClassEntry -> name
        is EquipmentEntry -> item.name
        is FeatEntry -> name
        is FeatureEntry -> name
        is MonsterEntry -> name
        is PregenEntry -> name
        is SpeciesEntry -> name
        is SpellEntry -> name
        is DiseaseEntry -> name
        is SubclassEntry -> name
        is DungeonFeatureEntry, is EnvironmentalEffectEntry, is SupernaturalGiftEntry, is UnplayedEntry -> null
    }
