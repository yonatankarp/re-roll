package com.yonatankarp.reroll.dnd.spellcasting

import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.jvm.JvmInline

/**
 * A spell that makes a spell attack: its level, the dice of damage a hit deals and their type, for a cantrip the dice
 * it adds each time it grows with its caster's level, and its [range] in feet (5 for a touch).
 */
class Spell(
    val id: Id,
    private val level: Level,
    private val dice: DiceExpression,
    private val type: DamageType,
    private val upgrade: DiceExpression?,
    val range: Int,
) {
    init {
        require(upgrade == null || level.isCantrip) { "Only a cantrip grows with its caster's level" }
        require(range >= TOUCH) { "A spell attack reaches at least $TOUCH feet, not $range" }
    }

    /** A cantrip, cast without a spell slot. */
    val isCantrip: Boolean get() = level.isCantrip

    /** The damage a hit deals at [tier]: the upgrade's dice added once for each time grown, when they are alike. */
    fun damageAt(tier: CantripTier): Damage {
        val grown = upgrade?.takeIf { it.die == dice.die }
            ?.let { DiceExpression(dice.count + it.count * tier.upgrades, dice.die) }
            ?: dice
        return Damage(Amount(Amount.Rolled(grown, null), null), type)
    }

    @JvmInline
    value class Id(private val id: ContentId) {
        override fun toString(): String = id.toString()
    }

    /** A spell's level: 0 for a cantrip, else 1 to 9. */
    @JvmInline
    value class Level private constructor(private val value: Int) {
        val isCantrip: Boolean get() = value == 0

        companion object {
            fun parse(value: Int): Level? = if (value in 0..9) Level(value) else null

            fun of(value: Int): Level = requireNotNull(parse(value)) { "A spell's level is 0 to 9, not $value" }
        }
    }
}

private const val TOUCH = 5
