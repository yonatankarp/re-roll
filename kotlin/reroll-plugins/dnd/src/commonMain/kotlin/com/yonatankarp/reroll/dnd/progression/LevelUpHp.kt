package com.yonatankarp.reroll.dnd.progression

/**
 * How a character's Hit Point maximum goes up at each level after its first: by the class's fixed value, by a roll of
 * its Hit Die, or as the player picks each time (companions then take the fixed value). Either adds the Constitution
 * modifier, and a level adds at least 1.
 */
enum class LevelUpHp {
    Average,
    Roll,
    Ask,
}
