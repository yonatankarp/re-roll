package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.Rampage
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.kernel.content.ContentId

// Stat blocks made up with a spell attack that their Spellcasting casts, each under its test id: Ice Knife at +11 within
// 60 feet for 1d10 Piercing, a Ray at +4 within 60 feet for 4d8 Poison and a Shock at +4 within 5 feet for 1d8
// Lightning, beside a Rend at +11 within 10 feet for 2d8 + 6 Slashing and a Claw at +4 within 5 feet for 1d6 + 2
// Slashing, and a Rampage that makes the Shock. Nothing here reads the other fixture files, so the rulebooks that hold them may be built in any order.

/** Three Rends, one of which Ice Knife can replace, with a breath the rules leave out between them: Rend at 0, Ice Knife at 2. */
val RENDS_OR_ICE_KNIFE: ContentId = requireNotNull(ContentId.parse("test:monster/rends-or-ice-knife"))

/** Two Rends and Ice Knife, the Multiattack naming both: Rend at 0, Ice Knife at 1. */
val RENDS_AND_ICE_KNIFE: ContentId = requireNotNull(ContentId.parse("test:monster/rends-and-ice-knife"))

/** A Multiattack of two printing no sentence, and Ice Knife its only action, at 0. */
val LONE_ICE_KNIFE: ContentId = requireNotNull(ContentId.parse("test:monster/lone-ice-knife"))

/**
 * Ice Knife its only action, at 0, whose shard bursts round its target, hit or miss: a Dexterity save against DC 19 for
 * 2d6 Cold, none on a success, within 5 feet.
 */
val BURSTING_ICE_KNIFE: ContentId = requireNotNull(ContentId.parse("test:monster/bursting-ice-knife"))

/** The same Ice Knife, its shard bursting within 10 feet of its target. */
val WIDE_ICE_KNIFE: ContentId = requireNotNull(ContentId.parse("test:monster/wide-ice-knife"))

/** Two Claws, at 0, and a Ray the Multiattack doesn't name, at 1. */
val CLAWS_AND_RAY: ContentId = requireNotNull(ContentId.parse("test:monster/claws-and-ray"))

/** A Shock, at 0, printed before a Claw, at 1. */
val SHOCK_THEN_CLAW: ContentId = requireNotNull(ContentId.parse("test:monster/shock-then-claw"))

private val CASTERS_REND = action("Rend", 11, 10, printed("2d8", 6, DamageType.Slashing))
private val CASTERS_CLAW = action("Claw", 4, 5, printed("1d6", 2, DamageType.Slashing))

/** A spell attack its Spellcasting casts: [name] at [bonus] to hit within [range] feet, dealing [damage]. */
private fun spell(name: String, bonus: Int, range: Int, damage: String, type: DamageType) =
    Monster.Action(name, Attack(bonus, listOf(printed(damage, null, type)), Attack.Range(range, normal = null)), spell = true)

private val CASTERS_ICE_KNIFE = spell("Ice Knife", 11, 60, "1d10", DamageType.Piercing)

/** Ice Knife whose shard bursts within [radius] feet: a Dexterity save against DC 19 for 2d6 Cold. */
private fun aBurstingIceKnife(radius: Int) = Monster.Action(
    "Ice Knife", CASTERS_ICE_KNIFE.attack, spell = true,
    burst = Monster.Action.Burst(radius, Ability.Dexterity, Dc.of(19), listOf(printed("2d6", null, DamageType.Cold))),
)

/** A Shock, at 0, that its Rampage, once a day, makes again. */
val RAMPAGING_SHOCK: ContentId = requireNotNull(ContentId.parse("test:monster/rampaging-shock"))

/** The pool the rampaging Shock's Rampage spends. */
val SHOCK_RAMPAGES: Pool = Pool.of("day:rampage")

private val SHOCK = spell("Shock", 4, 5, "1d8", DamageType.Lightning)

/** A stat block of 200 Hit Points whose Multiattack makes [multiattack] attacks, printing [printed] and [text], and the [rampage] given. */
private fun aCaster(multiattack: Int, text: String?, vararg printed: Monster.Printed, rampage: Rampage? = null) = Monster(
    15, 200, abilityScores(10, 10, 10, 10, 10, 10), 2, multiattack,
    printed.toList(),
    text,
    initiative = 0,
    speed = 30,
    damageResponse = DamageResponse.None,
    advantageDamage = null,
    bonusTactics = emptySet(),
    creatureType = CreatureType.Dragon,
    rampage = rampage,
)

/** The stat blocks made up with a spell attack. */
val SPELL_ATTACKERS: Map<Monster.Id, Monster> = mapOf(
    Monster.Id(RENDS_OR_ICE_KNIFE) to aCaster(
        3,
        "Multiattack. The creature makes three Rend attacks. It can replace one attack with a use of Spellcasting to cast Ice Knife.",
        CASTERS_REND, Monster.Told("Cold Breath", attackWithTheAction = false), CASTERS_ICE_KNIFE,
    ),
    Monster.Id(RENDS_AND_ICE_KNIFE) to aCaster(3, "Multiattack. The creature makes two Rend attacks and uses Ice Knife.", CASTERS_REND, CASTERS_ICE_KNIFE),
    Monster.Id(LONE_ICE_KNIFE) to aCaster(2, null, CASTERS_ICE_KNIFE),
    Monster.Id(BURSTING_ICE_KNIFE) to aCaster(1, null, aBurstingIceKnife(5)),
    Monster.Id(WIDE_ICE_KNIFE) to aCaster(1, null, aBurstingIceKnife(10)),
    Monster.Id(CLAWS_AND_RAY) to aCaster(
        2, "Multiattack. The creature makes two Claw attacks.", CASTERS_CLAW, spell("Ray", 4, 60, "4d8", DamageType.Poison),
    ),
    Monster.Id(SHOCK_THEN_CLAW) to aCaster(1, null, SHOCK, CASTERS_CLAW),
    Monster.Id(RAMPAGING_SHOCK) to aCaster(1, null, SHOCK, rampage = Rampage(Monster.Action.Uses.PerDay(SHOCK_RAMPAGES, 1), 0)),
)
