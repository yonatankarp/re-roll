package com.yonatankarp.reroll.dnd.yaml

/**
 * The words D&D content writes for six of the rules' closed sets, exactly as [DndFiles] reads them and in the order the
 * content lists them, so a tool that writes content spells each as the readers do. A word outside its set is refused
 * wherever the content names one of that set.
 */
object DndWords {
    /** The six abilities: str, dex, con, int, wis and cha. */
    val abilities: List<String> = Words.abilities.keys.toList()

    /** The thirteen damage types. */
    val damageTypes: List<String> = Words.damageTypes.keys.toList()

    /**
     * The fourteen conditions, as a condition is named where the content gives, ends or wards off one. Exhaustion is
     * not one of them: it is counted in levels, and has its own effect.
     */
    val conditions: List<String> = Words.conditions.keys.toList()

    /** The eight schools of magic, as a spell's school is written. */
    val spellSchools: List<String> = Words.spellSchools

    /** The six sizes, smallest first, as a stat block's size is written; a species' size is Tiny to Large. */
    val sizes: List<String> = Words.sizes

    /** The fourteen creature types, lowercase; a stat block's creature type is read in any case. */
    val creatureTypes: List<String> = Words.creatureTypes.keys.toList()
}
