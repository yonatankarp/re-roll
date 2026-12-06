package com.yonatankarp.reroll.dnd.equipment

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.damage.Damage as AttackDamage

/** A weapon as the rules describe it: whether it is simple or martial, its damage, its properties and its range. */
class Weapon(val category: Category, private val damage: Damage, properties: Set<Property>, private val range: Range?) {
    val properties: Set<Property> = properties.toSet()

    init {
        val reachesFar = Property.Ammunition in this.properties || Property.Thrown in this.properties
        require(reachesFar == (range != null)) { "A weapon has a range exactly when it fires ammunition or is thrown" }
    }

    /**
     * The attack it makes. Ammunition is fired with Dexterity; a Finesse weapon uses Dexterity when that modifier is
     * the greater, else Strength. [twoHanded]: a Versatile weapon held in both hands rolls a larger die.
     */
    fun attack(abilities: AbilityScores, proficient: Boolean, twoHanded: Boolean): Attack {
        val ability = abilityFor(abilities)
        val range = when {
            Property.Ammunition in properties -> requireNotNull(range)
            else -> null
        }
        val reach = if (Property.Reach in properties) REACH else MELEE
        return Attack(
            ability = ability,
            proficient = proficient,
            range = range?.long ?: reach,
            normalRange = range?.disadvantagePast,
            damage = damage.dealt(ability, twoHanded && Property.Versatile in properties),
        )
    }

    /** The attack it makes thrown, held in one hand, out to its long range; null for a weapon that is not thrown. */
    fun thrown(abilities: AbilityScores, proficient: Boolean): Attack? {
        if (Property.Thrown !in properties) return null
        val range = requireNotNull(range)
        val ability = abilityFor(abilities)
        return Attack(ability, proficient, range.long, range.disadvantagePast, damage.dealt(ability, larger = false))
    }

    private fun abilityFor(abilities: AbilityScores): Ability {
        val finesse = Property.Finesse in properties &&
            abilities[Ability.Dexterity].modifier > abilities[Ability.Strength].modifier
        return if (Property.Ammunition in properties || finesse) Ability.Dexterity else Ability.Strength
    }

    enum class Category { Simple, Martial }

    /** The properties the rules read so far; the others arrive with the rules that read them. */
    enum class Property { Ammunition, Finesse, Light, Reach, Thrown, Versatile }

    /** What a hit with the weapon deals before any modifier: dice, or a flat number as a Blowgun's 1. */
    sealed interface Damage {
        class Rolled(private val dice: DiceExpression, private val type: DamageType) : Damage {
            override fun dealt(ability: Ability, larger: Boolean): AttackDamage {
                val rolled = if (larger) DiceExpression(dice.count, dice.die.larger) else dice
                return AttackDamage(Amount(Amount.Rolled(rolled, null), modifierOf(ability, base = 0)), type)
            }
        }

        class Flat(private val points: Int, private val type: DamageType) : Damage {
            init {
                require(points >= 1) { "Flat damage is at least 1, not $points" }
            }

            override fun dealt(ability: Ability, larger: Boolean): AttackDamage =
                AttackDamage(Amount(null, modifierOf(ability, base = points)), type)
        }

        /** The damage of an attack made with [ability]; [larger] rolls a die one size larger. */
        fun dealt(ability: Ability, larger: Boolean): AttackDamage
    }

    /** How far a fired or thrown weapon reaches: [normal] feet, and out to [long] feet with Disadvantage. */
    class Range(private val normal: Int, val long: Int) {
        init {
            require(normal >= 5) { "A weapon reaches at least 5 feet, not $normal" }
            require(long >= normal) { "A weapon's long range is at least its normal range, not $long under $normal" }
        }

        /** The feet past which an attack has Disadvantage; null when there is no long range beyond the normal one. */
        val disadvantagePast: Int? get() = normal.takeIf { it < long }
    }

    /** An attack a weapon makes: the ability it is made with, how far it reaches, and the damage of a hit. */
    class Attack internal constructor(
        val ability: Ability,
        val proficient: Boolean,
        val range: Int,
        val normalRange: Int?,
        val damage: AttackDamage,
    )

    companion object {
        private const val MELEE = 5
        private const val REACH = 10
        private val UNARMED = Weapon(Category.Simple, Damage.Flat(1, DamageType.Bludgeoning), emptySet(), null)

        /** The Unarmed Strike every creature can make: 1 plus its Strength modifier in Bludgeoning damage. */
        fun unarmedStrike(abilities: AbilityScores): Attack = UNARMED.attack(abilities, proficient = true, twoHanded = false)
    }
}

private fun modifierOf(ability: Ability, base: Int) = Formula(base, listOf(Formula.Term.AbilityMod(ability)), null)
