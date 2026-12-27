package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId

// Goblin warriors made up with Magic Resistance, one with Legendary Resistance (1/Day) besides. Their numbers are a
// goblin warrior's: 10 Hit Points, Strength -1, Dexterity +2, Constitution +0, Wisdom -1. No value here is made from
// another fixture file's, so the rulebooks that hold them may be built in any order.

/** The goblin warrior made up with Magic Resistance. */
val MAGIC_RESISTANT_GOBLIN: ContentId = requireNotNull(ContentId.parse("test:monster/magic-resistant"))

/** The goblin warrior made up with Magic Resistance and Legendary Resistance once a day. */
val MAGIC_RESISTANT_LEGENDARY_GOBLIN: ContentId = requireNotNull(ContentId.parse("test:monster/magic-resistant-legendary"))

private fun aMagicResistantGoblinWarrior(legendaryResistance: Monster.LegendaryResistance? = null) = Monster(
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
    legendaryResistance = legendaryResistance,
    magicResistance = true,
)

/** The goblin warriors made up with Magic Resistance, under their test ids. */
val MAGIC_RESISTANT_GOBLINS: Map<Monster.Id, Monster> = mapOf(
    Monster.Id(MAGIC_RESISTANT_GOBLIN) to aMagicResistantGoblinWarrior(),
    Monster.Id(MAGIC_RESISTANT_LEGENDARY_GOBLIN) to aMagicResistantGoblinWarrior(Monster.LegendaryResistance(1)),
)

/** A goblin with Magic Resistance, as [id]. */
fun aMagicResistantGoblin(id: ActorId = GOBLIN): Actor = Actor(
    id, Actor.Side.Enemy, 10, 0, Actor.DeathSaves(0, 0), emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole,
    emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), build = null, heroicInspiration = false,
    monster = Monster.Id(MAGIC_RESISTANT_GOBLIN),
)
