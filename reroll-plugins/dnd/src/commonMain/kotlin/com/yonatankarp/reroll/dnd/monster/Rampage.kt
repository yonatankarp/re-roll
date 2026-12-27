package com.yonatankarp.reroll.dnd.monster

/**
 * A stat block's Bonus Action set off right after it deals damage to a creature that was already Bloodied before that
 * damage, as a gnoll warrior's Rampage: used its [uses] times a day, it moves up to half its Speed, then makes one attack
 * with its action printed at [attack] (the first being 0), one it can use every turn.
 */
data class Rampage(val uses: Monster.Action.Uses.PerDay, val attack: Int) {
    init {
        require(attack >= 0) { "A Rampage's attack is printed at a place of 0 or more, not $attack" }
    }
}
