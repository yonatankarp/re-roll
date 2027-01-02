package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.Occurrence

// Goblin warriors made up with Legendary Resistance (1/Day), one each immune to Prone, Grappled, Incapacitated or Blinded, one
// immune to Fire damage, one with it twice and one three times a day, one with it twice in its lair, and one with its
// Scimitar used twice a day. Their numbers
// are a goblin warrior's: 10 Hit Points, Strength -1, Dexterity +2, Constitution +0, Wisdom -1. No value here is made
// from another fixture file's, so the rulebooks that hold them may be built in any order, and the view's tests share it.

/** The goblin warrior made up with Legendary Resistance once a day. */
val LEGENDARY_GOBLIN: ContentId = legendaryId("legendary")

/** The goblin warrior made up with Legendary Resistance twice a day. */
val TWICE_LEGENDARY_GOBLIN: ContentId = legendaryId("legendary-twice")

/** The goblin warrior made up with Legendary Resistance three times a day. */
val THRICE_LEGENDARY_GOBLIN: ContentId = legendaryId("legendary-thrice")

/** The goblin warrior made up with Legendary Resistance once a day, and twice in its lair. */
val LAIR_LEGENDARY_GOBLIN: ContentId = legendaryId("legendary-in-lair")

/** The goblin warrior made up with Legendary Resistance once a day and its Scimitar used twice a day. */
val LIMITED_LEGENDARY_GOBLIN: ContentId = legendaryId("legendary-limited")

/** The pool of the limited legendary goblin's Scimitar. */
val LEGENDARY_SCIMITARS: Pool = Pool.of("day:scimitar")

/** The goblin warrior made up with Legendary Resistance once a day and immune to Fire damage. */
val FIREPROOF_LEGENDARY_GOBLIN: ContentId = legendaryId("legendary-fireproof")

/** The goblin warrior made up with Legendary Resistance once a day and immune to [condition]: Prone, Grappled, Incapacitated or Blinded. */
fun legendaryImmuneTo(condition: Condition): ContentId = legendaryId("legendary-immune-to-${condition.name.lowercase()}")

// A made-up stat block's id, `test:monster/<name>`.
private fun legendaryId(name: String): ContentId = requireNotNull(ContentId.parse("test:monster/$name"))

private fun aLegendaryGoblinWarrior(
    perDay: Int,
    immunities: Set<Condition> = emptySet(),
    damageResponse: DamageResponse = DamageResponse.None,
    inLair: Int? = null,
    scimitarUses: Monster.Action.Uses? = null,
) = Monster(
    15, 10, abilityScores(8, 15, 10, 10, 8, 8), 2, 1,
    listOf(
        Monster.Action("Scimitar", action("Scimitar", 4, 5, printed("1d6", 2, DamageType.Slashing)).attack, scimitarUses),
        action("Shortbow", 4, 80, printed("1d6", 2, DamageType.Piercing)),
    ),
    null,
    initiative = 2,
    speed = 30,
    damageResponse = damageResponse,
    advantageDamage = DiceExpression.of("1d4"),
    bonusTactics = emptySet(),
    creatureType = CreatureType.Fey,
    conditionImmunities = immunities,
    legendaryResistance = Monster.LegendaryResistance(perDay, inLair),
)

/** The goblin warriors made up with Legendary Resistance, under their test ids. */
val LEGENDARY_GOBLINS: Map<Monster.Id, Monster> = mapOf(
    Monster.Id(LEGENDARY_GOBLIN) to aLegendaryGoblinWarrior(1),
    Monster.Id(TWICE_LEGENDARY_GOBLIN) to aLegendaryGoblinWarrior(2),
    Monster.Id(THRICE_LEGENDARY_GOBLIN) to aLegendaryGoblinWarrior(3),
    Monster.Id(LAIR_LEGENDARY_GOBLIN) to aLegendaryGoblinWarrior(1, inLair = 2),
    Monster.Id(LIMITED_LEGENDARY_GOBLIN) to aLegendaryGoblinWarrior(1, scimitarUses = Monster.Action.Uses.PerDay(LEGENDARY_SCIMITARS, 2)),
    Monster.Id(legendaryImmuneTo(Condition.Prone)) to aLegendaryGoblinWarrior(1, setOf(Condition.Prone)),
    Monster.Id(legendaryImmuneTo(Condition.Grappled)) to aLegendaryGoblinWarrior(1, setOf(Condition.Grappled)),
    Monster.Id(legendaryImmuneTo(Condition.Incapacitated)) to aLegendaryGoblinWarrior(1, setOf(Condition.Incapacitated)),
    Monster.Id(legendaryImmuneTo(Condition.Blinded)) to aLegendaryGoblinWarrior(1, setOf(Condition.Blinded)),
    Monster.Id(FIREPROOF_LEGENDARY_GOBLIN) to aLegendaryGoblinWarrior(
        1, damageResponse = DamageResponse(emptyList(), emptySet(), emptySet(), setOf(DamageType.Fire), emptySet()),
    ),
)

/** A goblin with Legendary Resistance from [statBlock], once a day unless it says otherwise, as [id], having spent [spent] uses. */
fun aLegendaryGoblin(
    id: ActorId = GOBLIN,
    statBlock: ContentId = LEGENDARY_GOBLIN,
    spent: Int = 0,
    hp: Int = 10,
): Actor = Actor(
    id, Actor.Side.Enemy, hp, 0, Actor.DeathSaves(0, 0), emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole,
    emptyList(), if (spent == 0) Actor.Spent.Nothing else Actor.Spent(mapOf(LEGENDARY_RESISTANCE to spent)),
    Actor.Inventory(emptyList(), emptyList()), build = null, heroicInspiration = false, monster = Monster.Id(statBlock),
)

/** [actor]'s use of Legendary Resistance, spent to succeed on a save it failed. */
fun aResistanceSpent(actor: ActorId = GOBLIN) = DndEvent.ResourceSpent(actor, LEGENDARY_RESISTANCE, 1)

/** [actor]'s use of Legendary Resistance, as the log keeps it. */
fun aResistanceUsed(actor: ActorId = GOBLIN): Occurrence<DndEvent> = Occurrence.Own(aResistanceSpent(actor))
