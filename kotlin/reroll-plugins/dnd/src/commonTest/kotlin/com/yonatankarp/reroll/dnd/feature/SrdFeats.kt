package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.ability.Skill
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

/** What each version of Magic Initiate grants, which changes nothing the rules read yet. */
private val MAGIC_INITIATE = Feature(featureId("magic-initiate"), "Magic Initiate", emptyList(), null, emptyList())

/** Magic Initiate (Cleric), the Acolyte's feat, which teaches spells. */
val MAGIC_INITIATE_CLERIC = Feat(featId("magic-initiate-cleric"), MAGIC_INITIATE, teachesSpells = true)

/** Magic Initiate (Druid), which teaches spells. */
val MAGIC_INITIATE_DRUID = Feat(featId("magic-initiate-druid"), MAGIC_INITIATE, teachesSpells = true)

/** Magic Initiate (Wizard), the Sage's feat, which teaches spells. */
val MAGIC_INITIATE_WIZARD = Feat(featId("magic-initiate-wizard"), MAGIC_INITIATE, teachesSpells = true)

/** Skilled, which asks three skills as it is taken. */
val SKILLED = Feat(
    featId("skilled"),
    Feature(featureId("skilled"), "Skilled", emptyList(), null, emptyList()),
    listOf(OriginChoice.Skills("skilled", 3, Skill.entries)),
)

/** Alert: the proficiency bonus added to Initiative. */
val ALERT =
    Feat(featId("alert"), Feature(featureId("alert"), "Alert", listOf(Passive.ProficiencyToInitiative, Passive.InitiativeSwap), null, emptyList()))

/** The origin feats, in the content's order: those a human's Versatile is chosen among. */
val ORIGIN_FEATS = listOf(ALERT, MAGIC_INITIATE_CLERIC, MAGIC_INITIATE_DRUID, MAGIC_INITIATE_WIZARD, SAVAGE_ATTACKER, SKILLED)
