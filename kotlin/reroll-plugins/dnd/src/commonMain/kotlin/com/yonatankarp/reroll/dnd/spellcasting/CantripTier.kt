package com.yonatankarp.reroll.dnd.spellcasting

import com.yonatankarp.reroll.dnd.progression.Level

/** How many times a cantrip has grown with its caster's level: once at 5, again at 11 and at 17. */
enum class CantripTier(val upgrades: Int) {
    BelowFive(0),
    FromFive(1),
    FromEleven(2),
    FromSeventeen(3),
    ;

    companion object {
        /** The tier at a character's level, all its classes counted. */
        fun at(level: Level): CantripTier = when {
            level.value >= SEVENTEEN -> FromSeventeen
            level.value >= ELEVEN -> FromEleven
            level.value >= FIVE -> FromFive
            else -> BelowFive
        }
    }
}

private const val FIVE = 5
private const val ELEVEN = 11
private const val SEVENTEEN = 17
