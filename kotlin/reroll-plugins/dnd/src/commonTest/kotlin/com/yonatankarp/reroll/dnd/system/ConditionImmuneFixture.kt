package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.kernel.content.ContentId

// Goblin warriors made up immune to one condition each, as many stat blocks print, for the rules that give conditions.
// Nothing here reads the other fixture files, so the rulebooks that hold these goblins may be built in any order.

/** The id of the goblin warrior made up immune to [condition]: `test:monster/immune-to-<condition>`. */
fun immuneTo(condition: Condition): ContentId =
    requireNotNull(ContentId.parse("test:monster/immune-to-${condition.name.lowercase()}"))

/** A goblin warrior, its Scimitar and Shortbow as printed, immune to [condition] and to nothing else. */
private fun aGoblinWarriorImmuneTo(condition: Condition) = Monster(
    15, 10, abilityScores(8, 15, 10, 10, 8, 8), 2, 1,
    listOf(
        action("Scimitar", 4, 5, printed("1d6", 2, DamageType.Slashing)),
        action("Shortbow", 4, 80, printed("1d6", 2, DamageType.Piercing)),
    ),
    null,
    initiative = 2,
    speed = 30,
    damageResponse = DamageResponse.None,
    advantageDamage = DiceExpression.of("1d4"),
    bonusTactics = emptySet(),
    creatureType = CreatureType.Fey,
    conditionImmunities = setOf(condition),
)

/** The goblins made up immune to Poisoned, Prone, Grappled, Incapacitated, Unconscious, Restrained and Blinded, each to that one alone. */
val CONDITION_IMMUNE_GOBLINS: Map<Monster.Id, Monster> =
    listOf(
        Condition.Poisoned, Condition.Prone, Condition.Grappled, Condition.Incapacitated, Condition.Unconscious, Condition.Restrained,
        Condition.Blinded,
    )
        .associate { Monster.Id(immuneTo(it)) to aGoblinWarriorImmuneTo(it) }
