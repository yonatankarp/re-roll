package com.yonatankarp.reroll.dnd.health

/** How hurt a creature looks, as a DM would say it: its Hit Points are the DM's to know. */
enum class Wounds {
    Unhurt,
    Wounded,
    Bloodied,
    Down,
    ;

    companion object {
        /** Wounded while more than half of [maxHp] is left, Bloodied at half or less. */
        fun of(hp: Int, maxHp: Int): Wounds = when {
            hp <= 0 -> Down
            hp >= maxHp -> Unhurt
            !bloodiedAt(hp, maxHp) -> Wounded
            else -> Bloodied
        }
    }
}

/** Bloodied: at [hp] that is half of [maxHp] or fewer (the rules glossary), down creatures included. */
fun bloodiedAt(hp: Int, maxHp: Int): Boolean = hp * 2 <= maxHp
