package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType

/**
 * A made-up beast whose Multiattack makes [multiattack] attacks, each name an attack of 1d6 Slashing at +3, and whose
 * printed [text] holds its Multiattack sentence.
 */
fun aBeast(multiattack: Int, vararg attacks: String, text: String?) = Monster(
    12, 10, abilityScores(), 2, multiattack,
    attacks.map { action(it, 3, 5, printed("1d6", null, DamageType.Slashing)) },
    text,
    initiative = 0,
    speed = 30,
    damageResponse = DamageResponse.None,
    advantageDamage = null,
    bonusTactics = emptySet(),
    creatureType = CreatureType.Beast,
)

/** The printed action at [place], the first being 0. */
fun place(place: Int): KnownAction.Id = KnownAction.Id.Printed(place)
