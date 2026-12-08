package com.yonatankarp.reroll.dnd.equipment

import com.yonatankarp.reroll.dnd.ability.Ability

/**
 * Armour worn on the body: its type, the Armor Class it gives, how much of the wearer's Dexterity it lets in, whether
 * it [hampersStealth] (Disadvantage on Dexterity (Stealth) checks), and the Strength score below which it slows its
 * wearer, if any.
 */
class Armor(
    val type: Type,
    private val base: Int,
    private val dexterity: Dexterity,
    val hampersStealth: Boolean,
    private val strength: Ability.Score? = null,
) {
    init {
        require(base >= 1) { "Armour gives an Armor Class of at least 1, not $base" }
    }

    /** The Armor Class it gives a wearer with this Dexterity modifier. */
    fun armorClass(dexterityModifier: Int): Int = base + dexterity.allowed(dexterityModifier)

    /** Whether a wearer with this Strength score is too weak for it and loses 10 feet of speed. */
    fun slows(strength: Ability.Score): Boolean = this.strength != null && strength.value < this.strength.value

    enum class Type { Light, Medium, Heavy }

    /** How much of the Dexterity modifier, good or bad, the armour adds. */
    sealed interface Dexterity {
        fun allowed(modifier: Int): Int

        /** None of it, as heavy armour. */
        object Ignored : Dexterity {
            override fun allowed(modifier: Int): Int = 0
        }

        /** All of it, as light armour. */
        object Added : Dexterity {
            override fun allowed(modifier: Int): Int = modifier
        }

        /** All of it up to [max], as medium armour's +2; a penalty in full. */
        class AddedUpTo(private val max: Int) : Dexterity {
            init {
                require(max >= 0) { "Armour lets in a Dexterity modifier of at least 0, not $max" }
            }

            override fun allowed(modifier: Int): Int = minOf(modifier, max)
        }
    }
}
