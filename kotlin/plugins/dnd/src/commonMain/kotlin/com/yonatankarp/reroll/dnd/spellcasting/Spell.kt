package com.yonatankarp.reroll.dnd.spellcasting

import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.jvm.JvmInline

/**
 * A spell: its level, its [range] in feet (5 for a touch), and how it [resolves]: with a spell attack roll, or landing
 * on its targets without a roll.
 */
class Spell(val id: Id, val level: Level, val range: Int, val resolves: Resolution) {
    init {
        require(range >= TOUCH) { "A spell reaches at least $TOUCH feet, not $range" }
        val upcasts = when (resolves) {
            is Resolution.Attack -> {
                require(resolves.upgrade == null || level.isCantrip) { "Only a cantrip grows with its caster's level" }
                resolves.upcast != null
            }
            is Resolution.Automatic -> resolves.moreTargets > 0
        }
        require(!upcasts || !level.isCantrip) { "A cantrip is cast without a slot, so no higher slot adds to it" }
    }

    /** A cantrip, cast without a spell slot. */
    val isCantrip: Boolean get() = level.isCantrip

    /** Whether a higher slot adds anything to it: dice to its damage, or targets. */
    val upcasts: Boolean
        get() = when (resolves) {
            is Resolution.Attack -> resolves.upcast != null
            is Resolution.Automatic -> resolves.moreTargets > 0
        }

    /** The damage a hit of its spell attack deals at [tier]: the upgrade's dice added once for each time grown. */
    fun damageAt(tier: CantripTier): Damage = attack().damage(tier.upgrades) { it.upgrade }

    /**
     * The damage a hit of its spell attack deals cast with a slot of [slot], its own level or higher: the upcast dice
     * added once for each level above its own.
     */
    fun damageWith(slot: Level): Damage = attack().damage(levelsAbove(slot)) { it.upcast }

    /** How many levels a slot of [slot], its own level or higher, is above the spell's. */
    fun levelsAbove(slot: Level): Int {
        require(slot >= level) { "A spell of level ${level.value} is cast with a slot of its level or higher, not ${slot.value}" }
        return slot.value - level.value
    }

    private fun attack(): Resolution.Attack = when (resolves) {
        is Resolution.Attack -> resolves
        is Resolution.Automatic -> error("$id makes no spell attack")
    }

    /** How a spell does what it does once cast. */
    sealed interface Resolution {
        /**
         * A spell attack roll at one creature: [dice] of [type] on a hit, for a cantrip the dice it adds each time it
         * grows with its caster's level, for a levelled spell the dice it adds for each level of a higher slot. Dice of
         * another die than its own add nothing.
         */
        class Attack(
            private val dice: DiceExpression,
            private val type: DamageType,
            internal val upgrade: DiceExpression?,
            internal val upcast: DiceExpression? = null,
        ) : Resolution {
            internal fun damage(times: Int, more: (Attack) -> DiceExpression?): Damage {
                val added = more(this)?.takeIf { it.die == dice.die }
                    ?.let { DiceExpression(dice.count + it.count * times, dice.die) } ?: dice
                return Damage(Amount(Amount.Rolled(added, null), null), type)
            }
        }

        /**
         * No roll: it strikes creatures on one [side] of the caster as its [targets] say, darts each dealing the
         * [damage], or creatures each given the [bonuses], which last while its caster keeps Concentration on it. A
         * higher slot adds [moreTargets] for each level above its own.
         */
        class Automatic(
            val side: Side,
            val targets: Targets,
            val damage: Damage?,
            bonuses: List<RollBonus>,
            val moreTargets: Int = 0,
        ) : Resolution {
            val bonuses: List<RollBonus> = bonuses.toList()

            init {
                when (targets) {
                    is Targets.Darts -> require(damage != null && this.bonuses.isEmpty()) {
                        "Each dart deals damage, and leaves nothing lasting"
                    }
                    is Targets.Creatures -> require(damage == null && this.bonuses.isNotEmpty()) {
                        "A spell that strikes creatures without darts gives them bonuses, and deals no damage"
                    }
                }
                require(moreTargets >= 0) { "A higher slot adds no fewer targets, not $moreTargets" }
            }

            /** What it strikes cast [levelsAbove] its own level: [moreTargets] more darts or creatures for each. */
            fun targetsAbove(levelsAbove: Int): Targets {
                val count = targets.count + moreTargets * levelsAbove
                return when (targets) {
                    is Targets.Darts -> Targets.Darts(count)
                    is Targets.Creatures -> Targets.Creatures(count)
                }
            }

            /** Which side of the caster a spell strikes. */
            enum class Side { Foes, Allies }

            /** What it strikes. */
            sealed interface Targets {
                val count: Int

                /** [count] darts, each striking a creature of the caster's choice; several may strike the same one. */
                data class Darts(override val count: Int) : Targets {
                    init {
                        require(count >= 1) { "A spell makes at least one dart, not $count" }
                    }
                }

                /** Up to [count] different creatures of the caster's choice. */
                data class Creatures(override val count: Int) : Targets {
                    init {
                        require(count >= 1) { "A spell strikes at least one creature, not $count" }
                    }
                }
            }
        }
    }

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
