package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.kernel.content.ContentId

// A goblin warrior made up with its Scimitar used twice a day, counted in the pool `day:scimitar`, and its Shortbow as
// printed. Nothing here reads the other fixture files, so the rulebooks that hold it may be built in any order.

/** The id of the goblin warrior made up with its Scimitar used twice a day. */
val TWICE_A_DAY: ContentId = requireNotNull(ContentId.parse("test:monster/twice-a-day"))

/** The goblins made up with an action of limited use. */
val LIMITED_USE_GOBLINS: Map<Monster.Id, Monster> = mapOf(
    Monster.Id(TWICE_A_DAY) to Monster(
        15, 10, abilityScores(8, 15, 10, 10, 8, 8), 2, 1,
        listOf(
            Monster.Action(
                "Scimitar",
                Attack(4, listOf(printed("1d6", 2, DamageType.Slashing)), Attack.Range(5, normal = null)),
                Monster.Action.Uses.PerDay(Pool.of("day:scimitar"), 2),
            ),
            action("Shortbow", 4, 80, printed("1d6", 2, DamageType.Piercing)),
        ),
        null,
        initiative = 2,
        speed = 30,
        damageResponse = DamageResponse.None,
        advantageDamage = DiceExpression.of("1d4"),
        bonusTactics = emptySet(),
        creatureType = Monster.CreatureType.Fey,
    ),
)
