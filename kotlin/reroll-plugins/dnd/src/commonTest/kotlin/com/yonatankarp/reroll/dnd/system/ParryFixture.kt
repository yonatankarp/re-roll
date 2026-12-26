package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.kernel.content.ContentId

// Goblin warriors made up with a Parry: Armor Class 15, 10 Hit Points, a Scimitar (+4, reach 5 feet) and a Shortbow (+4,
// range 80 feet), and a Parry adding 2 to their Armor Class against a melee attack that hits them, or against any
// attack. No value here is made from another fixture file's, so the rulebooks that hold them may be built in any order.

/** The goblin warrior made up with a Parry of +2 against a melee attack. */
val PARRYING_GOBLIN: ContentId = requireNotNull(ContentId.parse("test:monster/parrying"))

/** The goblin warrior made up with a Parry of +2 against any attack. */
val PARRYING_ANY_HIT_GOBLIN: ContentId = requireNotNull(ContentId.parse("test:monster/parrying-any-hit"))

private fun aParryingGoblinWarrior(melee: Boolean) = Monster(
    15, 10, abilityScores(8, 15, 10, 10, 8, 8), 2, 1,
    listOf(
        action("Scimitar", 4, 5, printed("1d6", 2, DamageType.Slashing)),
        action("Shortbow", 4, 80, printed("1d6", 2, DamageType.Piercing)),
        Monster.Parry("Parry", 2, melee),
    ),
    null,
    initiative = 2,
    speed = 30,
    damageResponse = DamageResponse.None,
    advantageDamage = DiceExpression.of("1d4"),
    bonusTactics = emptySet(),
    creatureType = CreatureType.Fey,
)

/** The goblin warriors made up with a Parry, under their test ids. */
val PARRYING_GOBLINS: Map<Monster.Id, Monster> = mapOf(
    Monster.Id(PARRYING_GOBLIN) to aParryingGoblinWarrior(melee = true),
    Monster.Id(PARRYING_ANY_HIT_GOBLIN) to aParryingGoblinWarrior(melee = false),
)
