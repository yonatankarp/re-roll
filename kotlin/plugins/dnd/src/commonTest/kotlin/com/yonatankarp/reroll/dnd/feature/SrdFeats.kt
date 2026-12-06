package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.kernel.content.ContentId

// Feats of plugins/rules/srd52 (feats/*.yaml, features/core.yaml), as far as the rules read them.

fun featureId(name: String) = Feature.Id(requireNotNull(ContentId.parse("srd52:feature/$name")))

/** The Defense fighting style: +1 to Armor Class while wearing armour. */
/** Two-Weapon Fighting, whose extra attack with a Light weapon keeps the ability modifier. */
val TWO_WEAPON_FIGHTING = Feat(Feature(featureId("two-weapon-fighting"), listOf(Passive.TwoWeaponFighting)))

val DEFENSE = Feat(Feature(featureId("defense"), listOf(Passive.ArmorClassInArmor(1))))

/** Savage Attacker, the Soldier's feat: once a turn, a weapon's damage dice rolled twice and the higher kept. */
val SAVAGE_ATTACKER = Feat(Feature(featureId("savage-attacker"), listOf(Passive.SavageAttacker)))

/** Magic Initiate, the Acolyte's and the Sage's feat, which changes nothing the rules read yet. */
val MAGIC_INITIATE = Feat(Feature(featureId("magic-initiate"), emptyList()))

/** Alert: the proficiency bonus added to Initiative. */
val ALERT = Feat(Feature(featureId("alert"), listOf(Passive.ProficiencyToInitiative)))
