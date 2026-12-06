package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.kernel.content.ContentId

// Feats of plugins/rules/srd52 (feats/*.yaml, features/core.yaml), as far as the rules read them.

fun featureId(name: String) = Feature.Id(requireNotNull(ContentId.parse("srd52:feature/$name")))

/** The Defense fighting style: +1 to Armor Class while wearing armour. */
val DEFENSE = Feat(Feature(featureId("defense"), listOf(Passive.ArmorClassInArmor(1))))

/** Alert, whose bonus to Initiative is nothing the rules read yet. */
val ALERT = Feat(Feature(featureId("alert"), emptyList()))
