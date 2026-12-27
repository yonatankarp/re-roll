package com.yonatankarp.reroll.dnd.spellcasting

import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Automatic

/** A level 1 ward like Mage Armor's, with the Ritual tag: none of the SRD's rituals does something between fights yet. */
val A_WARDING_RITUAL = Spell(spellId("warding-ritual"), Spell.Level.of(1), 5, MAGE_ARMOR.resolves, ritual = true)

/** A level 1 ward like Mage Armor's that lasts only 30 minutes, under the hour the clock counts in. */
val A_SHORT_WARD = Spell(
    spellId("short-ward"), Spell.Level.of(1), 5,
    Automatic.Gives(Spell.Side.Allies, Spell.Targets.Creatures(1), Automatic.Ward.BaseArmorClass(13, minutes = 30)),
)
