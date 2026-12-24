package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.formula.ScalingKey

// The Monk's Martial Arts of plugins/rules/srd52 (features/monk.yaml), as far as the rules read it.

/** The Monk table's number for the sides of the Martial Arts die. */
val MARTIAL_ARTS_DIE: ScalingKey = ScalingKey.of("martialArtsDie")

/**
 * Martial Arts: Dexterity and the Martial Arts die for Unarmed Strikes and Monk weapons, and the Bonus Unarmed Strike
 * at a foe within 5 feet, all out of armour and a Shield with only Monk weapons wielded.
 */
val MARTIAL_ARTS = Feature(
    featureId("martial-arts"),
    "Martial Arts",
    listOf(Passive.MartialArts(MARTIAL_ARTS_DIE)),
    null,
    listOf(
        Feature.Activation(
            Feature.Activation.Cost.BonusAction, null, Feature.Activation.Effect.UnarmedStrike, null, Feature.Activation.Reach.Foe(5),
        ),
    ),
)
