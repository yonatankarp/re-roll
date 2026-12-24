package com.yonatankarp.reroll.dnd.spellcasting

/** A level 1 ward like Mage Armor's, with the Ritual tag: none of the SRD's rituals does something between fights yet. */
val A_WARDING_RITUAL = Spell(spellId("warding-ritual"), Spell.Level.of(1), 5, MAGE_ARMOR.resolves, ritual = true)
