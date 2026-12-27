package com.yonatankarp.reroll.dnd.yaml

/** This entry as a spell, for its school, casting time and range; null for any entry but a spell. */
val DndEntry.asSpell: SpellEntry?
    get() = when (this) {
        is SpellEntry -> this
        is BackgroundEntry, is ClassEntry, is EquipmentEntry, is FeatEntry, is FeatureEntry, is MonsterEntry,
        is PregenEntry, is SpeciesEntry, is SubclassEntry, is DungeonFeatureEntry,
        is EnvironmentalEffectEntry, is DiseaseEntry, is SupernaturalGiftEntry, is UnplayedEntry,
        -> null
    }
