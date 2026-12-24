package com.yonatankarp.reroll.desktop

/**
 * What the line under a D&D hero's name says, read part by part: "Human Wizard 2 · Evoker · Sage · Level 2, 300 XP"
 * is the hero's [species], [classes] with their levels, [subclass] where one is chosen, [background], and the party's
 * [experience]. A part the line does not hold in its place is null, so a form or a page leaves it blank.
 */
data class DndHead(
    val species: String?,
    val classes: String?,
    val subclass: String?,
    val background: String?,
    val experience: String?,
) {
    companion object {
        /** The head [subtitle] says, the line D&D's sheet shows under the hero's name; all blank where there is none. */
        fun of(subtitle: String?): DndHead {
            val parts = subtitle?.split(" · ").orEmpty()
            val first = parts.firstOrNull()?.let { SPECIES_AND_CLASSES.matchEntire(it) }
            val last = parts.lastOrNull()?.let { LEVEL_AND_EXPERIENCE.matchEntire(it) }
            val middle = if (first != null && last != null) parts.drop(1).dropLast(1) else emptyList()
            return DndHead(
                species = first?.groupValues?.get(1),
                classes = first?.groupValues?.get(2),
                subclass = middle.takeIf { it.size == 2 }?.first(),
                background = middle.lastOrNull(),
                experience = last?.groupValues?.get(1),
            )
        }

        // A species of any number of words, then each class, one word and its level, "Fighter 1 / Wizard 2".
        private val SPECIES_AND_CLASSES = Regex("""(.+?) (\S+ \d+(?: / \S+ \d+)*)""")

        private val LEVEL_AND_EXPERIENCE = Regex("""Level \d+, (\d+) XP""")
    }
}
