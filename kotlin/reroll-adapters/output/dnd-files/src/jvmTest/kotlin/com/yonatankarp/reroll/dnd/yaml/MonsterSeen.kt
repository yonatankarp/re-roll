package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.Stats
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageTaken
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.monster.Monster

/**
 * A stat block as it plays: its numbers, what it adds to each saving throw, the conditions it is immune to, each
 * action's attack, what its Multiattack makes, what 10 damage of each type comes to, its Bonus Action tactics and what
 * it deals besides with Advantage, so a stat block read from a file is compared with one the rules are tested with,
 * whose printed text may be shorter and print no senses.
 */
data class MonsterSeen(
    val armorClass: Int,
    val maxHp: Int,
    val proficiency: Int,
    val initiative: Int,
    val speed: Int,
    val creatureType: CreatureType?,
    val saves: Map<Ability, Int>,
    val conditionImmunities: Set<Condition>,
    val multiattack: Int,
    val actions: List<ActionSeen>,
    val routines: Map<KnownAction.Id, List<KnownAction.Id>>?,
    val tenDamage: Map<DamageType, DamageTaken>,
    val tactics: Set<Tactic>,
    val advantageDamage: DiceExpression?,
)

/**
 * An action's attack: its place, its bonus to hit, how far it reaches, each part of its damage, how often it is used,
 * whether it is a spell attack, and how many projectiles it throws.
 */
data class ActionSeen(
    val id: KnownAction.Id,
    val bonus: Int,
    val feet: Int,
    val normal: Int?,
    val damage: List<DamageSeen>,
    val uses: Monster.Action.Uses?,
    val spell: Boolean,
    val projectiles: Int = 1,
)

/** Damage as it is rolled: its type, the sides of each die, and what it comes to when every die shows 1. */
data class DamageSeen(val type: DamageType, val dice: List<Int>, val lowest: Int)

/** What [monster] plays as, as [MonsterSeen] sees it. */
fun seen(monster: Monster): MonsterSeen {
    val stats = monster.stats()
    return MonsterSeen(
        stats.armorClass, stats.maxHp, stats.proficiency, monster.initiative, monster.speed, monster.creatureType,
        Ability.entries.associateWith(monster::saveModifier),
        Condition.entries.filter(monster::immuneTo).toSet(),
        stats.multiattack,
        stats.actions.zip(monster.actions) { it, printed ->
            ActionSeen(
                it.id, it.attack.bonus, it.attack.range.feet, it.attack.range.normal, it.attack.damage.map { part -> part.seen(stats) },
                printed.uses, printed.spell, printed.projectiles,
            )
        },
        stats.routines,
        DamageType.entries.associateWith { monster.damageResponse.taken(TEN, it) },
        monster.bonusTactics,
        monster.advantageDamage,
    )
}

/** [this] damage as it is rolled, with [stats]'s numbers. */
fun Damage.seen(stats: Stats): DamageSeen {
    val dice = LowestDice()
    val lowest = amount.roll(stats, dice, 1)
    return DamageSeen(type, dice.sides, lowest)
}

private const val TEN = 10
