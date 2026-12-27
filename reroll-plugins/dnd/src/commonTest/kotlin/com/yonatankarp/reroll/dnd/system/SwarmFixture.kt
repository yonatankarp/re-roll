package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.kernel.content.ContentId

// A swarm of rats as the SRD prints it, without its defences and saves: Armor Class 10, 14 Hit Points, Bites +2 at 5
// feet for 2d4 Piercing damage, or 1d4 while it is Bloodied. Nothing here reads the other fixture files, so the
// rulebooks that hold it may be built in any order.

/** The id of the swarm of rats made up for its two damages. */
val A_SWARM: ContentId = requireNotNull(ContentId.parse("test:monster/swarm-of-rats"))

/** The swarm of rats, by its id. */
val SWARMS: Map<Monster.Id, Monster> = mapOf(
    Monster.Id(A_SWARM) to Monster(
        10, 14, abilityScores(9, 11, 9, 2, 10, 3), 2, 1,
        listOf(
            action("Bites", 2, 5, printed("1d4", null, DamageType.Piercing)).let {
                Monster.Action(it.name, it.attack, unbloodiedDamage = listOf(printed("2d4", null, DamageType.Piercing)))
            },
        ),
        null,
        initiative = 0,
        speed = 30,
        damageResponse = DamageResponse.None,
        advantageDamage = null,
        bonusTactics = emptySet(),
        creatureType = CreatureType.Beast,
    ),
)
