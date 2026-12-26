package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.kernel.content.ContentId

// Two beasts made up for the damage their stat blocks print for a moment of the hit: Armor Class 10, 14 Hit Points,
// Bites +2 at 5 feet for 1d4 Piercing damage, or 2d4 against a Bloodied target (the hunter) or with Advantage (the
// pouncer). Nothing here reads the other fixture files, so the rulebooks that hold them may be built in any order.

/** The id of the beast that bites harder at a Bloodied target. */
val A_HUNTER: ContentId = requireNotNull(ContentId.parse("test:monster/hunter"))

/** The id of the beast that bites harder with Advantage. */
val A_POUNCER: ContentId = requireNotNull(ContentId.parse("test:monster/pouncer"))

private fun aBeastBitingHarder(on: Monster.Action.Occasional.On): Monster = Monster(
    10, 14, abilityScores(9, 11, 9, 2, 10, 3), 2, 1,
    listOf(
        action("Bites", 2, 5, printed("1d4", null, DamageType.Piercing)).let {
            Monster.Action(it.name, it.attack, occasional = Monster.Action.Occasional(on, listOf(printed("2d4", null, DamageType.Piercing))))
        },
    ),
    null,
    initiative = 0,
    speed = 30,
    damageResponse = DamageResponse.None,
    advantageDamage = null,
    bonusTactics = emptySet(),
    creatureType = CreatureType.Beast,
)

/** The hunter and the pouncer, by their ids. */
val OCCASIONAL_BITERS: Map<Monster.Id, Monster> = mapOf(
    Monster.Id(A_HUNTER) to aBeastBitingHarder(Monster.Action.Occasional.On.BloodiedTarget),
    Monster.Id(A_POUNCER) to aBeastBitingHarder(Monster.Action.Occasional.On.Advantage),
)
