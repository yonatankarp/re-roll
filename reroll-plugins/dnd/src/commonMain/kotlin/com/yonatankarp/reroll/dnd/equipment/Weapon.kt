package com.yonatankarp.reroll.dnd.equipment

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula

/**
 * A weapon as the rules describe it: whether it is simple or martial, its damage, its properties, its range, and the
 * [mastery] property a character who has mastered it can use (null for one these rules do not play yet), and whether
 * it is a [magical] weapon, whose attacks are magical. A magic weapon's [plus] adds to its attack and damage rolls.
 */
class Weapon(
    val category: Category,
    val baseDamage: BaseDamage,
    properties: Set<Property>,
    private val range: Range?,
    val mastery: Mastery?,
    val magical: Boolean = false,
    private val plus: Plus = Plus.NONE,
) {
    val properties: Set<Property> = properties.toSet()

    init {
        val reachesFar = Property.Ammunition in this.properties || Property.Thrown in this.properties
        require(reachesFar == (range != null)) { "A weapon has a range exactly when it fires ammunition or is thrown" }
    }

    /** The same weapon wielded without the attunement its magic needs: a plain one, with no [plus] and not [magical]. */
    fun unattuned(): Weapon = Weapon(category, baseDamage, properties, range, mastery)

    /** What a magic weapon adds: [attack] to its attack rolls and [damage] to its damage rolls, as a +1 Weapon's. */
    data class Plus(val attack: Int, val damage: Int) {
        init {
            require(attack >= 0 && damage >= 0) { "A weapon's bonuses are at least 0, not $attack and $damage" }
        }

        companion object {
            val NONE = Plus(0, 0)
        }
    }

    /**
     * The attack it makes. Ammunition is fired with Dexterity, out to the long range; a Finesse weapon uses Dexterity
     * when that modifier is the greater, else Strength. [twoHanded]: a Versatile weapon held in both hands rolls a
     * die one size larger. With a [martialArts] die, as a Monk weapon under Martial Arts, Dexterity when that modifier is
     * the greater, and that die when it rolls more on average than the weapon's own.
     */
    fun attack(abilities: AbilityScores, proficient: Boolean, twoHanded: Boolean, martialArts: Die? = null): Attack {
        val ability = abilityFor(abilities, dexterous = martialArts != null)
        val damage = baseDamage.dealt(ability, larger = twoHanded && Property.Versatile in properties, atLeast = martialArts, plus = plus.damage)
        val fired = range.takeIf { Property.Ammunition in properties }
        if (fired != null) {
            return Attack(ability, proficient, range = fired.long, normalRange = fired.disadvantagePast, damage = damage, plus = plus.attack)
        }
        val reach = if (Property.Reach in properties) REACH else MELEE
        return Attack(ability, proficient, reach, normalRange = null, damage = damage, plus = plus.attack)
    }

    /**
     * The attack it makes thrown, held in one hand, out to its long range, with a [martialArts] die as [attack] says;
     * null for a weapon that is not thrown.
     */
    fun thrown(abilities: AbilityScores, proficient: Boolean, martialArts: Die? = null): Attack? {
        val thrown = range.takeIf { Property.Thrown in properties } ?: return null
        val ability = abilityFor(abilities, dexterous = martialArts != null)
        return Attack(
            ability,
            proficient,
            range = thrown.long,
            normalRange = thrown.disadvantagePast,
            damage = baseDamage.dealt(ability, larger = false, atLeast = martialArts, plus = plus.damage),
            plus = plus.attack,
        )
    }

    /** The damage a hit deals on average before any modifier: each die's middle, or the flat number. */
    val averageDamage: Double get() = baseDamage.average

    /**
     * The ability its attacks use: Dexterity for ammunition, the better of the two for Finesse or when [dexterous], as
     * Martial Arts makes a Monk weapon, else Strength.
     */
    fun abilityFor(abilities: AbilityScores, dexterous: Boolean = false): Ability {
        val finesse = (Property.Finesse in properties || dexterous) &&
            abilities[Ability.Dexterity].modifier > abilities[Ability.Strength].modifier
        return if (Property.Ammunition in properties || finesse) Ability.Dexterity else Ability.Strength
    }

    /**
     * Whether a creature of [abilities] attacks with it at Disadvantage: a Heavy weapon in want of a Strength score of
     * 13 (melee) or a Dexterity score of 13 (ranged, the one that fires ammunition).
     */
    fun tooHeavyFor(abilities: AbilityScores): Boolean {
        val needs = if (Property.Ammunition in properties) Ability.Dexterity else Ability.Strength
        return Property.Heavy in properties && abilities[needs].value < HEAVY_NEEDS
    }

    /**
     * Whether it is a Monk weapon: a Simple Melee weapon, or a Martial Melee weapon with Light. A weapon firing
     * Ammunition is a ranged one.
     */
    // shortcut: the content has no melee or ranged field, so a Thrown weapon that is neither Light nor Versatile counts
    // as ranged: a Dart rightly, a Javelin too (weaker than printed); upgrade when weapons carry a melee/ranged field.
    val isMonkWeapon: Boolean
        get() = (category == Category.Simple || Property.Light in properties) && Property.Ammunition !in properties &&
            !(Property.Thrown in properties && Property.Light !in properties && Property.Versatile !in properties)

    enum class Category { Simple, Martial }

    /**
     * A mastery property. On a hit: Cleave (an attack at another foe beside the target, once a turn), Push (the target
     * pushed 10 feet away), Sap (the target's next attack has Disadvantage), Slow (the target's speed 10 feet less),
     * Topple (a Constitution save or the target falls Prone) and Vex (the attacker's next attack has Advantage). Graze
     * deals the ability's modifier on a miss; Nick's use is the off-hand attack's.
     */
    enum class Mastery { Cleave, Graze, Nick, Push, Sap, Slow, Topple, Vex }

    /**
     * The properties the rules read so far; the others arrive with the rules that read them. Loading fires one piece
     * of ammunition an action, Bonus Action or Reaction, which every attack played already is; it tells a crossbow
     * from a bow.
     */
    enum class Property { Ammunition, Finesse, Heavy, Light, Loading, Reach, Thrown, TwoHanded, Versatile }

    /** What a hit with the weapon deals before any modifier: dice, or a flat number as a Blowgun's 1. */
    sealed interface BaseDamage {
        /**
         * The damage of an attack made with [ability]; [larger] rolls a die one size larger, and one die of [atLeast]
         * is rolled instead when that rolls more on average; [plus] is added, as a magic weapon's bonus to damage.
         */
        fun dealt(ability: Ability, larger: Boolean, atLeast: Die? = null, plus: Int = 0): Damage

        /** What a hit deals on average before any modifier. */
        val average: Double

        class Rolled(val dice: DiceExpression, val type: DamageType) : BaseDamage {
            override val average: Double get() = dice.count * (dice.die.sides + 1) / 2.0

            override fun dealt(ability: Ability, larger: Boolean, atLeast: Die?, plus: Int): Damage {
                val own = if (larger) DiceExpression(dice.count, oneSizeLarger(dice.die)) else dice
                val rolled = atLeast?.let { DiceExpression(1, it) }?.takeIf { it.count * (it.die.sides + 1) > own.count * (own.die.sides + 1) } ?: own
                return Damage(Amount(Amount.Rolled(rolled, null), modifierOf(ability, base = plus)), type)
            }
        }

        class Flat(val points: Int, val type: DamageType) : BaseDamage {
            init {
                require(points >= 1) { "Flat damage is at least 1, not $points" }
            }

            override val average: Double get() = points.toDouble()

            override fun dealt(ability: Ability, larger: Boolean, atLeast: Die?, plus: Int): Damage =
                atLeast?.takeIf { it.sides + 1 > 2 * points }?.let { Damage(Amount(Amount.Rolled(DiceExpression(1, it), null), modifierOf(ability, base = plus)), type) }
                    ?: Damage(Amount(null, modifierOf(ability, base = points + plus)), type)
        }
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

    /**
     * An attack a weapon makes: the ability it is made with, how far it reaches, the damage of a hit, and a magic
     * weapon's [plus] to the attack roll.
     */
    class Attack internal constructor(
        val ability: Ability,
        val proficient: Boolean,
        val range: Int,
        val normalRange: Int?,
        val damage: Damage,
        val plus: Int = 0,
    )

    companion object {
        private const val MELEE = 5
        private const val REACH = 10
        private const val HEAVY_NEEDS = 13
        private val UNARMED = Weapon(Category.Simple, BaseDamage.Flat(1, DamageType.Bludgeoning), emptySet(), null, null)

        /**
         * The Unarmed Strike every creature can make: 1 plus its Strength modifier in Bludgeoning damage; with a
         * [martialArts] die, as Martial Arts makes it, that die plus the better of Strength and Dexterity.
         */
        fun unarmedStrike(abilities: AbilityScores, martialArts: Die? = null): Attack =
            UNARMED.attack(abilities, proficient = true, twoHanded = false, martialArts = martialArts)
    }
}

private fun modifierOf(ability: Ability, base: Int) = Formula(base, listOf(Formula.Term.AbilityMod(ability)), null)

/** A Versatile weapon's die in both hands: the next size up to the d12, which stays, as do the d20 and the d100. */
private fun oneSizeLarger(die: Die): Die = when (die) {
    Die.D4 -> Die.D6
    Die.D6 -> Die.D8
    Die.D8 -> Die.D10
    Die.D10 -> Die.D12
    Die.D12 -> Die.D12
    Die.D20 -> Die.D20
    Die.D100 -> Die.D100
}
