package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.equipment.WeaponTraining
import com.yonatankarp.reroll.dnd.feature.MARTIAL_ARTS
import com.yonatankarp.reroll.dnd.feature.MARTIAL_ARTS_DIE
import com.yonatankarp.reroll.dnd.progression.Level

// A level 1 monk with Martial Arts, as far as the rules read the srd52 Monk's first level for it: trained with Simple
// weapons and Martial weapons with Light, its Martial Arts die a d6.

/** The Monk's first level with Martial Arts, and its d6 Martial Arts die. */
val MONK_WITH_MARTIAL_ARTS = characterClass(
    "srd52:class/monk",
    weapons = WeaponTraining(setOf(Weapon.Category.Simple, Weapon.Category.Martial), setOf(Weapon.Property.Light)),
    grants = mapOf(Level.of(1) to listOf(MARTIAL_ARTS)),
    scaling = mapOf(Level.of(1) to mapOf(MARTIAL_ARTS_DIE to 6)),
)

/** A level 1 monk of Strength [strength] and Dexterity [dexterity] plus 2 (10 and 16 unless said), of [characterClass]. */
fun monkPregen(strength: Int = 10, dexterity: Int = 14, characterClass: CharacterClass = MONK_WITH_MARTIAL_ARTS) =
    buildOf(abilityScores(strength, dexterity, 12, 10, 14, 10), SOLDIER, mapOf(Dexterity to 2, Constitution to 1), listOf(level(characterClass)))
