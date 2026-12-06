package com.yonatankarp.reroll.dnd.action

import com.yonatankarp.reroll.dnd.damage.Damage

/** An attack roll as a stat block prints it: its bonus to hit, and the damage a hit deals, each part with its type. */
class Attack(val bonus: Int, damage: List<Damage>) {
    val damage: List<Damage> = damage.toList()

    init {
        require(this.damage.isNotEmpty()) { "An attack deals at least one kind of damage" }
    }
}
