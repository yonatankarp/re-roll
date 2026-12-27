package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.kernel.content.ContentId

// Goblin warriors made up with a Reaction that cuts a hit's damage by 1d6 + 3: Armor Class 15, 10 Hit Points, a
// Scimitar (+4, reach 5 feet, 1d6 + 2 Slashing) and a Shortbow (+4, range 80/320 feet, 1d6 + 2 Piercing), the cut
// printed after them, at place 2, a Flaming Bolt (+4, range 80/320 feet, 1d6 + 2 Piercing and 1d6 Fire) after it, and
// a Long Pike (+4, reach 15 feet, 1d6 + 2 Piercing) last.

/** The goblin warrior made up with a Deflect Missile against a ranged attack dealing Piercing damage, on a recharge of 5. */
val DEFLECTING_GOBLIN: ContentId = requireNotNull(ContentId.parse("test:monster/deflecting"))

/** The goblin warrior made up with a Brace against any attack that hits, of any damage, as often as it has a Reaction. */
val BRACING_GOBLIN: ContentId = requireNotNull(ContentId.parse("test:monster/bracing"))

/** The goblin warrior made up with a Brace against any attack dealing Slashing damage alone. */
val SLASH_BRACING_GOBLIN: ContentId = requireNotNull(ContentId.parse("test:monster/slash-bracing"))

/**
 * The goblin warrior made up with a Deflect Missile against a ranged attack dealing Bludgeoning, Piercing or Slashing
 * damage, as the stone giant prints it, on a recharge of 5.
 */
val RANGED_DEFLECTING_GOBLIN: ContentId = requireNotNull(ContentId.parse("test:monster/ranged-deflecting"))

/** The made-up goblins' Flaming Bolt, of two types of damage, printed after their cut. */
val FLAMING_BOLT = KnownAction.Id.Printed(3)

/** The made-up goblins' Long Pike, a melee attack reaching 15 feet, printed last. */
val LONG_PIKE = KnownAction.Id.Printed(4)

/** The pool a use of the deflecting goblin's Deflect Missile spends. */
val DEFLECT_MISSILE_USES: Pool = Pool.of("recharge:deflect-missile")

private val ONE_D6_PLUS_3 = Amount(Amount.Rolled(DiceExpression.of("1d6"), null), Formula(3, emptyList(), null))

private fun aCuttingGoblinWarrior(cut: Monster.DamageCut) = Monster(
    15, 10, abilityScores(8, 15, 10, 10, 8, 8), 2, 1,
    listOf(
        action("Scimitar", 4, 5, printed("1d6", 2, DamageType.Slashing)),
        Monster.Action("Shortbow", Attack(4, listOf(printed("1d6", 2, DamageType.Piercing)), Attack.Range(320, normal = 80))),
        cut,
        Monster.Action(
            "Flaming Bolt",
            Attack(4, listOf(printed("1d6", 2, DamageType.Piercing), printed("1d6", null, DamageType.Fire)), Attack.Range(320, normal = 80)),
        ),
        action("Long Pike", 4, 15, printed("1d6", 2, DamageType.Piercing)),
    ),
    null,
    initiative = 2,
    speed = 30,
    damageResponse = DamageResponse.None,
    advantageDamage = DiceExpression.of("1d4"),
    bonusTactics = emptySet(),
    creatureType = CreatureType.Fey,
)

/** The goblin warriors made up with a damage cut, under their test ids. */
val CUTTING_GOBLINS: Map<Monster.Id, Monster> = mapOf(
    Monster.Id(DEFLECTING_GOBLIN) to aCuttingGoblinWarrior(
        Monster.DamageCut(
            "Deflect Missile", ONE_D6_PLUS_3, ranged = true, setOf(DamageType.Piercing),
            Monster.Action.Uses.Recharge(DEFLECT_MISSILE_USES, 5),
        ),
    ),
    Monster.Id(RANGED_DEFLECTING_GOBLIN) to aCuttingGoblinWarrior(
        Monster.DamageCut(
            "Deflect Missile", ONE_D6_PLUS_3, ranged = true, setOf(DamageType.Bludgeoning, DamageType.Piercing, DamageType.Slashing),
            Monster.Action.Uses.Recharge(DEFLECT_MISSILE_USES, 5),
        ),
    ),
    Monster.Id(BRACING_GOBLIN) to aCuttingGoblinWarrior(Monster.DamageCut("Brace", ONE_D6_PLUS_3, ranged = false, emptySet())),
    Monster.Id(SLASH_BRACING_GOBLIN) to
        aCuttingGoblinWarrior(Monster.DamageCut("Brace", ONE_D6_PLUS_3, ranged = false, setOf(DamageType.Slashing))),
)
