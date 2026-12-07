package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.kernel.content.ContentId

// Feats of plugins/rules/srd52 (feats/*.yaml, features/core.yaml), as far as the rules read them.

fun featureId(name: String) = Feature.Id(requireNotNull(ContentId.parse("srd52:feature/$name")))

fun featId(name: String) = Feat.Id(requireNotNull(ContentId.parse("srd52:feat/$name")))

/** Two-Weapon Fighting, whose extra attack with a Light weapon keeps the ability modifier. */
val TWO_WEAPON_FIGHTING = Feat(
    featId("two-weapon-fighting"),
    Feature(featureId("two-weapon-fighting"), "Two-Weapon Fighting", listOf(Passive.TwoWeaponFighting), null, emptyList()),
)

/** The Defense fighting style: +1 to Armor Class while wearing armour. */
val DEFENSE =
    Feat(featId("defense"), Feature(featureId("defense"), "Defense", listOf(Passive.ArmorClassInArmor(1)), null, emptyList()))

/** Savage Attacker, the Soldier's feat: once a turn, a weapon's damage dice rolled twice and the higher kept. */
val SAVAGE_ATTACKER = Feat(
    featId("savage-attacker"),
    Feature(featureId("savage-attacker"), "Savage Attacker", listOf(Passive.SavageAttacker), null, emptyList()),
)

/** Magic Initiate, the Acolyte's and the Sage's feat, which changes nothing the rules read yet. */
val MAGIC_INITIATE =
    Feat(featId("magic-initiate"), Feature(featureId("magic-initiate"), "Magic Initiate", emptyList(), null, emptyList()))

/** Alert: the proficiency bonus added to Initiative. */
val ALERT =
    Feat(featId("alert"), Feature(featureId("alert"), "Alert", listOf(Passive.ProficiencyToInitiative), null, emptyList()))
