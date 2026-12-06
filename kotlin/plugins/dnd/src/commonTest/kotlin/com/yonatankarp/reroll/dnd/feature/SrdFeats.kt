package com.yonatankarp.reroll.dnd.feature

// Feats of plugins/rules/srd52 (feats/general.yaml, features/core.yaml), as far as the rules read them.

/** The Defense fighting style: +1 to Armor Class while wearing armour. */
val DEFENSE = Feat(listOf(Feature(listOf(Passive.ArmorClassInArmor(1)))))
