package com.yonatankarp.reroll.dnd.spellcasting

// Slot tables transcribed from plugins/rules/srd52/classes (cleric.yaml, wizard.yaml, paladin.yaml, ranger.yaml).

fun slots(vararg counts: Int) = SpellSlots.of(counts.toList())

/** A full caster's slots at levels 1 to 20, as the Cleric and Wizard have them. */
val FULL_CASTER = listOf(
    slots(2), slots(3), slots(4, 2), slots(4, 3), slots(4, 3, 2), slots(4, 3, 3), slots(4, 3, 3, 1),
    slots(4, 3, 3, 2), slots(4, 3, 3, 3, 1), slots(4, 3, 3, 3, 2), slots(4, 3, 3, 3, 2, 1), slots(4, 3, 3, 3, 2, 1),
    slots(4, 3, 3, 3, 2, 1, 1), slots(4, 3, 3, 3, 2, 1, 1), slots(4, 3, 3, 3, 2, 1, 1, 1),
    slots(4, 3, 3, 3, 2, 1, 1, 1), slots(4, 3, 3, 3, 2, 1, 1, 1, 1), slots(4, 3, 3, 3, 3, 1, 1, 1, 1),
    slots(4, 3, 3, 3, 3, 2, 1, 1, 1), slots(4, 3, 3, 3, 3, 2, 2, 1, 1),
)

/** A half caster's slots at levels 1 to 20, as the Paladin and Ranger have them. */
val HALF_CASTER = listOf(
    slots(2), slots(2), slots(3), slots(3), slots(4, 2), slots(4, 2), slots(4, 3), slots(4, 3), slots(4, 3, 2),
    slots(4, 3, 2), slots(4, 3, 3), slots(4, 3, 3), slots(4, 3, 3, 1), slots(4, 3, 3, 1), slots(4, 3, 3, 2),
    slots(4, 3, 3, 2), slots(4, 3, 3, 3, 1), slots(4, 3, 3, 3, 1), slots(4, 3, 3, 3, 2), slots(4, 3, 3, 3, 2),
)

/** The Warlock's Pact Magic slots at levels 1 to 20 (warlock.yaml). */
val PACT_MAGIC = listOf(slots(1), slots(2), slots(0, 2), slots(0, 2), slots(0, 0, 2), slots(0, 0, 2)) +
    List(2) { slots(0, 0, 0, 2) } + List(2) { slots(0, 0, 0, 0, 2) } + List(6) { slots(0, 0, 0, 0, 3) } +
    List(4) { slots(0, 0, 0, 0, 4) }
