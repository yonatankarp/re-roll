package com.yonatankarp.reroll.dnd.spellcasting

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.jvm.JvmInline

/**
 * A spell: its level, its [range] in feet (5 for a touch), how it [resolves] (with a spell attack roll, with a saving
 * throw, or landing on its targets without a roll), the part of a turn [castingTime] spends, and for one its caster
 * keeps up with Concentration, the most minutes it lasts ([concentration]).
 */
class Spell(
    val id: Id,
    val level: Level,
    val range: Int,
    val resolves: Resolution,
    val castingTime: CastingTime = CastingTime.Action,
    val concentration: Int? = null,
) {
    init {
        require(range >= TOUCH) { "A spell reaches at least $TOUCH feet, not $range" }
        val grows = when (resolves) {
            is Resolution.Attack -> resolves.upgrade != null
            is Resolution.Save -> when (val failed = resolves.onFail) {
                is Resolution.Save.OnFail.Damages -> failed.upgrade != null
                is Resolution.Save.OnFail.Afflicts -> false
            }
            is Resolution.Automatic -> false
        }
        require(!grows || level.isCantrip) { "Only a cantrip grows with its caster's level" }
        require(!upcasts || !level.isCantrip) { "A cantrip is cast without a slot, so no higher slot adds to it" }
        require(concentration == null || concentration >= 1) { "A spell held with Concentration lasts a minute or more" }
        require((concentration != null) == lingers) {
            "A spell is held with Concentration exactly when what it leaves on creatures lasts: bonuses or a condition"
        }
    }

    /** Whether what it leaves on the creatures it strikes lasts: bonuses given, or a condition from a failed save. */
    private val lingers: Boolean
        get() = when (resolves) {
            is Resolution.Attack -> false
            is Resolution.Save -> resolves.onFail is Resolution.Save.OnFail.Afflicts
            is Resolution.Automatic -> resolves.bonuses.isNotEmpty()
        }

    /** A cantrip, cast without a spell slot. */
    val isCantrip: Boolean get() = level.isCantrip

    /** Whether a higher slot adds anything to it: dice to its damage or healing, or targets. */
    val upcasts: Boolean
        get() = when (resolves) {
            is Resolution.Attack -> resolves.upcast != null
            is Resolution.Save -> false
            is Resolution.Automatic -> resolves.moreTargets > 0 || resolves.healing != null
        }

    /**
     * The damage a hit of its spell attack, or a failed save against it, deals at [tier]: the upgrade's dice added once
     * for each time grown.
     */
    fun damageAt(tier: CantripTier): Damage = when (resolves) {
        is Resolution.Attack -> resolves.damage(tier.upgrades) { it.upgrade }
        is Resolution.Save -> when (val failed = resolves.onFail) {
            is Resolution.Save.OnFail.Damages -> scaled(failed.dice, failed.upgrade, tier.upgrades, failed.type)
            is Resolution.Save.OnFail.Afflicts -> error("$id deals no damage")
        }
        is Resolution.Automatic -> error("$id deals no damage that grows")
    }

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
        is Resolution.Save, is Resolution.Automatic -> error("$id makes no spell attack")
    }

    /** The part of its turn a caster spends casting a spell. */
    enum class CastingTime { Action, BonusAction }

    /** Which side of the caster a spell strikes. */
    enum class Side { Foes, Allies }

    /** What a spell strikes. */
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
            val onHit: OnHit? = null,
        ) : Resolution {
            internal fun damage(times: Int, more: (Attack) -> DiceExpression?): Damage =
                scaled(dice, more(this), times, type)

            /** What a hit leaves on its target besides the damage. */
            enum class OnHit {
                /** The next attack roll against the target before the end of the caster's next turn has Advantage. */
                OpenToTheNextAttack,
            }
        }

        /**
         * A saving throw of [ability] against the caster's spell save DC, made by one foe, or by every foe an [area]
         * catches: a failure does what [onFail] says, a success nothing.
         */
        class Save(val ability: Ability, val onFail: OnFail, val area: Sphere? = null) : Resolution {
            /** What a failed save does. */
            sealed interface OnFail {
                /**
                 * [dice] of [type], for a cantrip with the [upgrade] dice added each time it grows with its caster's
                 * level.
                 */
                class Damages(
                    internal val dice: DiceExpression,
                    internal val type: DamageType,
                    internal val upgrade: DiceExpression?,
                ) : OnFail

                /**
                 * The creature has [condition] while the caster keeps Concentration, until it takes damage or another
                 * creature shakes it out of it. It saves again at the end of each of its turns: a success ends it, and a
                 * second failure leaves it [worse] instead, with no more saves.
                 */
                data class Afflicts(val condition: Condition, val worse: Condition) : OnFail
            }

            /** A sphere of [radius] feet round a point in range, which catches every creature within it. */
            @JvmInline
            value class Sphere(val radius: Int) {
                init {
                    require(radius >= TOUCH) { "A sphere's radius is at least $TOUCH feet, not $radius" }
                }
            }
        }

        /**
         * No roll: it strikes creatures on one [side] of the caster as its [targets] say, darts each dealing the
         * [damage], or creatures each given the [bonuses], which last while its caster keeps Concentration on it, or
         * each given the [healing]. A higher slot adds [moreTargets] for each level above its own.
         */
        class Automatic(
            val side: Side,
            val targets: Targets,
            val damage: Damage?,
            bonuses: List<RollBonus>,
            val moreTargets: Int = 0,
            val healing: Healing? = null,
        ) : Resolution {
            val bonuses: List<RollBonus> = bonuses.toList()

            init {
                when (targets) {
                    is Targets.Darts -> require(damage != null && this.bonuses.isEmpty() && healing == null) {
                        "Each dart deals damage, and leaves nothing lasting"
                    }
                    is Targets.Creatures -> require(damage == null && this.bonuses.isEmpty() != (healing == null)) {
                        "A spell that strikes creatures without darts gives them bonuses or healing, and deals no damage"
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

            /**
             * Hit Points a creature regains: [dice] plus its caster's spellcasting ability modifier, and [upcast] more
             * dice of the same die for each level of a higher slot.
             */
            class Healing(private val dice: DiceExpression, private val upcast: DiceExpression) {
                init {
                    require(upcast.die == dice.die) { "A higher slot heals with dice of the spell's own die" }
                }

                /** The dice rolled cast [levelsAbove] its own level. */
                fun diceAbove(levelsAbove: Int): DiceExpression = DiceExpression(dice.count + upcast.count * levelsAbove, dice.die)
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

/** [dice] with [more] added [times] over, when they roll the same die; dice of another die add nothing. */
private fun scaled(dice: DiceExpression, more: DiceExpression?, times: Int, type: DamageType): Damage {
    val added = more?.takeIf { it.die == dice.die }?.let { DiceExpression(dice.count + it.count * times, dice.die) } ?: dice
    return Damage(Amount(Amount.Rolled(added, null), null), type)
}

private const val TOUCH = 5
