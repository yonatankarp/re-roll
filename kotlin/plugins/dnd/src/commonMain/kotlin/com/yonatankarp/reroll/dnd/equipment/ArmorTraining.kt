package com.yonatankarp.reroll.dnd.equipment

/** The armour a creature is trained with: some types of armour, and shields or not. */
class ArmorTraining(types: Set<Armor.Type>, val shields: Boolean) {
    private val types: Set<Armor.Type> = types.toSet()

    /** Whether the creature is trained with [armor]; untrained, it still gives its Armor Class. */
    fun covers(armor: Armor): Boolean = armor.type in types

    /** The training of a creature trained as both: every type either covers, and shields if either has them. */
    operator fun plus(other: ArmorTraining): ArmorTraining =
        ArmorTraining(types + other.types, shields || other.shields)
}
