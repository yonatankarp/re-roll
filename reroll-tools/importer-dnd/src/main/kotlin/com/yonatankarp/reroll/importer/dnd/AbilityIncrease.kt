package com.yonatankarp.reroll.importer.dnd

/** What a feat's Ability Score Increase is read as: the abilities it raises by 1, or a sentence naming none it can be. */
sealed interface AbilityIncrease {
    /** The abilities, by their content keys, the player picks one of to raise by 1. */
    data class Raises(val abilities: List<String>) : AbilityIncrease

    /** An increase naming no ability and not offering any of them, so which it raises is not known. */
    data object Unread : AbilityIncrease
}
