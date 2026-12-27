package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.feature.LAY_ON_HANDS
import com.yonatankarp.reroll.dnd.progression.Level

// A paladin with Lay On Hands, as far as the rules read the srd52 Paladin's first level for it.

/** The Paladin's levels, with Lay On Hands at the first and a d10 Hit Die. */
val PALADIN_WITH_LAY_ON_HANDS = characterClass(
    "srd52:class/paladin",
    hitDie = CharacterClass.HitDie.D10,
    grants = mapOf(Level.of(1) to listOf(LAY_ON_HANDS)),
)

/** A paladin of [count] Paladin levels, Strength 17 and Constitution 15 after its background's increases. */
fun paladinPregen(count: Int = 1) =
    buildOf(abilityScores(15, 10, 14, 8, 10, 14), SOLDIER, mapOf(Strength to 2, Constitution to 1), levels(PALADIN_WITH_LAY_ON_HANDS, count))
