package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.feature.Feat

/**
 * Whether this character, as it stands, may take [feat]: it meets the feat's prerequisite at its character level, with
 * its ability scores, casting spells where any class it has taken casts them, Spellcasting and Pact Magic alike, and it
 * has one of what the feat requires, where it requires anything: its species, a feature it has, or a feat it has taken.
 */
internal fun CharacterBuild.mayTake(feat: Feat): Boolean {
    val casts = classes.any { it.spellcastingAbility != null }
    val had = setOf(species.id) + features.map { it.id.content } + feats.map { it.id.content }
    return feat.prerequisite.metBy(level, abilities, casts) && (feat.requires.isEmpty() || feat.requires.any { it in had })
}
