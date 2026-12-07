package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.equipment.Weapon

/** An attack as a creature sees it: the ability, how far it reaches, and its damage's type and doubled average. */
data class AttackSeen(val ability: Ability, val range: Int, val normalRange: Int?, val type: DamageType, val doubledAverage: Int)

/**
 * A weapon as [ACreature] sees it: its category, properties and mastery, its average damage, the attack it makes in one
 * hand and in two, and thrown, if it can be.
 */
data class WeaponSeen(
    val category: Weapon.Category,
    val properties: Set<Weapon.Property>,
    val mastery: Weapon.Mastery?,
    val average: Double,
    val oneHanded: AttackSeen,
    val twoHanded: AttackSeen,
    val thrown: AttackSeen?,
)

/** Armour as it is worn: its type, the Armor Class it gives at each Dexterity modifier from -1 to 4, whom it slows, and Stealth. */
data class ArmorSeen(val type: Armor.Type, val armorClass: List<Int>, val slows: List<Boolean>, val hampersStealth: Boolean)

fun Weapon.seen(): WeaponSeen = WeaponSeen(
    category, properties, mastery, averageDamage,
    attack(ACreature.abilities, proficient = true, twoHanded = false).seen(),
    attack(ACreature.abilities, proficient = true, twoHanded = true).seen(),
    thrown(ACreature.abilities, proficient = true)?.seen(),
)

fun Armor.seen(): ArmorSeen = ArmorSeen(
    type,
    (-1..4).map(::armorClass),
    listOf(12, 13, 15).map { slows(Ability.Score.of(it)) },
    hampersStealth,
)

private fun Weapon.Attack.seen() =
    AttackSeen(ability, range, normalRange, damage.type, damage.amount.doubledAverage(ACreature))
