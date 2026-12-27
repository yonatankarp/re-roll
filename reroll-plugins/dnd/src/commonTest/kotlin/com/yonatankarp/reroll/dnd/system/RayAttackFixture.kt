package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.kernel.content.ContentId

// Stat blocks made up with a Scorching Ray their Spellcasting casts, three rays at +8 within 120 feet for 2d6 Fire each,
// beside a Rend at +11 within 10 feet for 2d8 + 6 Slashing. Nothing here reads the other fixture files, so the
// rulebooks that hold them may be built in any order.

/** A Multiattack of two printing no sentence, and Scorching Ray its only action, at 0. */
val LONE_SCORCHING_RAY: ContentId = requireNotNull(ContentId.parse("test:monster/lone-scorching-ray"))

/** Three Rends, one of which Scorching Ray can replace: Rend at 0, Scorching Ray at 1. */
val RENDS_OR_SCORCHING_RAY: ContentId = requireNotNull(ContentId.parse("test:monster/rends-or-scorching-ray"))

/** Scorching Ray once a day, its only action, at 0, with a Multiattack of two printing no sentence. */
val DAILY_SCORCHING_RAY: ContentId = requireNotNull(ContentId.parse("test:monster/daily-scorching-ray"))

/** The pool the daily Scorching Ray spends. */
private val SCORCHING_RAYS_A_DAY: Pool = Pool.of("day:scorching-ray")

private fun scorchingRay(uses: Monster.Action.Uses? = null) = Monster.Action(
    "Scorching Ray", Attack(8, listOf(printed("2d6", null, DamageType.Fire)), Attack.Range(120, normal = null)),
    uses = uses, spell = true, projectiles = 3,
)

/** A stat block of 200 Hit Points whose Multiattack makes [multiattack] attacks, printing [printed] and [text]. */
private fun aRayCaster(multiattack: Int, text: String?, vararg printed: Monster.Printed) = Monster(
    15, 200, abilityScores(10, 10, 10, 10, 10, 10), 2, multiattack,
    printed.toList(),
    text,
    initiative = 0,
    speed = 30,
    damageResponse = DamageResponse.None,
    advantageDamage = null,
    bonusTactics = emptySet(),
    creatureType = CreatureType.Dragon,
)

/** The stat blocks made up with a Scorching Ray. */
val RAY_CASTERS: Map<Monster.Id, Monster> = mapOf(
    Monster.Id(LONE_SCORCHING_RAY) to aRayCaster(2, null, scorchingRay()),
    Monster.Id(RENDS_OR_SCORCHING_RAY) to aRayCaster(
        3,
        "Multiattack. The creature makes three Rend attacks. It can replace one attack with a use of Spellcasting to cast Scorching Ray.",
        action("Rend", 11, 10, printed("2d8", 6, DamageType.Slashing)), scorchingRay(),
    ),
    Monster.Id(DAILY_SCORCHING_RAY) to aRayCaster(2, null, scorchingRay(Monster.Action.Uses.PerDay(SCORCHING_RAYS_A_DAY, 1))),
)
