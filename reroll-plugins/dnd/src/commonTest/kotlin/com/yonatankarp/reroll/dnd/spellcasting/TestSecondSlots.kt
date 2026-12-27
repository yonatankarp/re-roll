package com.yonatankarp.reroll.dnd.spellcasting

/**
 * A level 1 ward like Mage Armor's that spends a second slot of level 1 or higher besides its own, as Contingency spends
 * the slot of the spell it stores.
 */
val A_TWO_SLOT_WARD = Spell(spellId("two-slot-ward"), Spell.Level.of(1), 5, MAGE_ARMOR.resolves, alsoSpends = Spell.Level.of(1))

/** A level 1 ward like Mage Armor's that spends a second slot of level 2 or higher besides its own. */
val A_WARD_SPENDING_A_LEVEL_2_SLOT =
    Spell(spellId("ward-and-level-2-slot"), Spell.Level.of(1), 5, MAGE_ARMOR.resolves, alsoSpends = Spell.Level.of(2))

/** Healing like Cure Wounds's, 2d8 more for each higher slot, that spends a second slot of level 2 or higher besides its own. */
val A_HEALING_SPENDING_A_LEVEL_2_SLOT =
    Spell(spellId("healing-and-level-2-slot"), Spell.Level.of(1), 5, CURE_WOUNDS.resolves, alsoSpends = Spell.Level.of(2))
