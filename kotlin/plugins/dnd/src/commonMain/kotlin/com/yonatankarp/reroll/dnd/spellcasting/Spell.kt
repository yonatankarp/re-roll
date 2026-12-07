package com.yonatankarp.reroll.dnd.spellcasting

import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.jvm.JvmInline

/**
 * A spell that makes a spell attack: its level, the dice of damage a hit deals and their type, for a cantrip the dice
 * it adds each time it grows with its caster's level, its [range] in feet (5 for a touch), and for a levelled spell the
 * dice its damage gains for each level of a higher slot it is cast with ([upcast]).
 */
class Spell(
    val id: Id,
    val level: Level,
    private val dice: DiceExpression,
    private val type: DamageType,
    private val upgrade: DiceExpression?,
    val range: Int,
    val upcast: DiceExpression? = null,
) {
    init {
        require(upgrade == null || level.isCantrip) { "Only a cantrip grows with its caster's level" }
        require(upcast == null || !level.isCantrip) { "A cantrip is cast without a slot, so no higher slot adds to it" }
        require(range >= TOUCH) { "A spell attack reaches at least $TOUCH feet, not $range" }
    }

    /** A cantrip, cast without a spell slot. */
    val isCantrip: Boolean get() = level.isCantrip

    /** The damage a hit deals at [tier]: the upgrade's dice added once for each time grown, when they are alike. */
    fun damageAt(tier: CantripTier): Damage {
        return Damage(Amount(Amount.Rolled(added(upgrade, tier.upgrades), null), null), type)
    }

    /**
     * The damage a hit deals cast with a slot of [slot], its own level or higher: the upcast dice added once for each
     * level above its own, when they are alike.
     */
    fun damageWith(slot: Level): Damage {
        require(slot >= level) { "A spell of level ${level.value} is cast with a slot of its level or higher, not ${slot.value}" }
        return Damage(Amount(Amount.Rolled(added(upcast, slot.value - level.value), null), null), type)
    }

    // The dice with [more] added [times] over, when they roll the same die; else the dice as they are.
    private fun added(more: DiceExpression?, times: Int): DiceExpression =
        more?.takeIf { it.die == dice.die }?.let { DiceExpression(dice.count + it.count * times, dice.die) } ?: dice

    @JvmInline
    value class Id(private val id: ContentId) {
        override fun toString(): String = id.toString()
    }

    /** A spell's level: 0 for a cantrip, else 1 to 9; also the level of the slot a spell is cast with. */
    @JvmInline
    value class Level private constructor(val value: Int) : Comparable<Level> {
        val isCantrip: Boolean get() = value == 0

        override fun compareTo(other: Level): Int = value.compareTo(other.value)

        companion object {
            fun parse(value: Int): Level? = if (value in 0..9) Level(value) else null

            fun of(value: Int): Level = requireNotNull(parse(value)) { "A spell's level is 0 to 9, not $value" }
        }
    }
}

private const val TOUCH = 5
