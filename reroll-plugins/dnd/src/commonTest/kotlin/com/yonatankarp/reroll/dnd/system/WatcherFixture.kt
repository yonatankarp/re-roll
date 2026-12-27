package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.kernel.content.ContentId

// A watcher made up for an attack printed only at a creature it can see: Armor Class 12, 30 Hit Points, a Gaze +5 at 30
// feet for 1d4 Psychic made only at a creature it sees, and a Slam +5 at 30 feet for 1d4 Bludgeoning at any creature.
// Nothing here reads the other fixture files.

/** The id of the watcher made up for its Gaze. */
val A_WATCHER: ContentId = requireNotNull(ContentId.parse("test:monster/watcher"))

/** The watcher, by its id. */
val WATCHERS: Map<Monster.Id, Monster> = mapOf(
    Monster.Id(A_WATCHER) to Monster(
        12, 30, abilityScores(10, 10, 10, 10, 10, 10), 2, 1,
        listOf(
            action("Gaze", 5, 30, printed("1d4", null, DamageType.Psychic)).let { Monster.Action(it.name, it.attack, seen = true) },
            action("Slam", 5, 30, printed("1d4", null, DamageType.Bludgeoning)),
        ),
        null,
        initiative = 0,
        speed = 30,
        damageResponse = DamageResponse.None,
        advantageDamage = null,
        bonusTactics = emptySet(),
        creatureType = CreatureType.Aberration,
    ),
)
