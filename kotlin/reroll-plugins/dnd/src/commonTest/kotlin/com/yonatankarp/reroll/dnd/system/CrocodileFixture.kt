package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.kernel.content.ContentId

// A giant crocodile as the SRD prints it, without its riders: Armor Class 14, 85 Hit Points, a Bite +8 at 5 feet for
// 3d10 + 5 Piercing, and a Tail +8 at 10 feet for 3d8 + 5 Bludgeoning that may not target the creature it grapples; its
// Multiattack makes one of each. Nothing here reads the other fixture files.

/** The id of the giant crocodile made up for its Tail. */
val A_CROCODILE: ContentId = requireNotNull(ContentId.parse("test:monster/giant-crocodile"))

/** The giant crocodile, by its id. */
val CROCODILES: Map<Monster.Id, Monster> = mapOf(
    Monster.Id(A_CROCODILE) to Monster(
        14, 85, abilityScores(21, 9, 17, 2, 10, 7), 3, 2,
        listOf(
            action("Bite", 8, 5, printed("3d10", 5, DamageType.Piercing)),
            action("Tail", 8, 10, printed("3d8", 5, DamageType.Bludgeoning)).let { Monster.Action(it.name, it.attack, sparesItsGrappled = true) },
        ),
        "Multiattack. The crocodile makes one Bite attack and one Tail attack.",
        initiative = -1,
        speed = 30,
        damageResponse = DamageResponse.None,
        advantageDamage = null,
        bonusTactics = emptySet(),
        creatureType = CreatureType.Beast,
    ),
)
