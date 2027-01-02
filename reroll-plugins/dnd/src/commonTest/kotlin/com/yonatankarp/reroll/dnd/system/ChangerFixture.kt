package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.kernel.content.ContentId

// Stat blocks made up to change their shape: Armor Class 12, 30 Hit Points, speed 30, Medium; a Claw at monster:0
// (+4, 5 feet, 1d4 + 2 Slashing, its true shape only), a Maul at monster:1 (+4, 5 feet, 2d8 + 2 Bludgeoning, its bear
// shape only), a Shape-Shift (bear) at monster:2 and a Shape-Shift (true) at monster:3, each its Bonus Action; its shapes
// "true" (as the stat block) and "bear" (Large, speed 40, climbing 30). The slow changer's shifts take its action
// instead, and the recharging changer's Maul is used once, then on a 5 or 6, counted in `recharge:maul`. Nothing here
// reads the other fixture files.

/** The shape-changer whose shifts take its Bonus Action. */
val A_CHANGER: ContentId = requireNotNull(ContentId.parse("test:monster/changer"))

/** The shape-changer whose shifts take its action. */
val A_SLOW_CHANGER: ContentId = requireNotNull(ContentId.parse("test:monster/slow-changer"))

/** The shape-changer whose Maul, in its bear shape only, recharges. */
val A_RECHARGING_CHANGER: ContentId = requireNotNull(ContentId.parse("test:monster/recharging-changer"))

/** The pool the recharging changer's Maul is counted in. */
val THE_MAULS: Pool = Pool.of("recharge:maul")

/** The shape-changers, by their ids. */
val CHANGERS: Map<Monster.Id, Monster> = mapOf(
    Monster.Id(A_CHANGER) to aChanger(bonusAction = true),
    Monster.Id(A_SLOW_CHANGER) to aChanger(bonusAction = false),
    Monster.Id(A_RECHARGING_CHANGER) to aChanger(bonusAction = true, maulUses = Monster.Action.Uses.Recharge(THE_MAULS, 5)),
)

private fun aChanger(bonusAction: Boolean, maulUses: Monster.Action.Uses? = null) = Monster(
    12, 30, abilityScores(14, 12, 12, 10, 10, 10), 2, 1,
    listOf(
        action("Claw", 4, 5, printed("1d4", 2, DamageType.Slashing)),
        Monster.Action("Maul", Attack(4, listOf(printed("2d8", 2, DamageType.Bludgeoning)), Attack.Range(5, normal = null)), maulUses),
        Monster.SureAction("Shape-Shift (bear)", Monster.SureAction.Does.ShapeShift("bear"), bonusAction = bonusAction),
        Monster.SureAction("Shape-Shift (true)", Monster.SureAction.Does.ShapeShift("true"), bonusAction = bonusAction),
    ),
    null,
    initiative = 1,
    speed = 30,
    damageResponse = DamageResponse.None,
    advantageDamage = null,
    bonusTactics = emptySet(),
    creatureType = CreatureType.Monstrosity,
    size = Size.Medium,
    shapes = listOf(
        Monster.Shape("true", Size.Medium, 30),
        Monster.Shape("bear", Size.Large, 40, mapOf(Monster.Movement.Climb to 30)),
    ),
    printedFor = mapOf(0 to listOf("true"), 1 to listOf("bear")),
)
