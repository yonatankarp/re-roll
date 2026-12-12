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
    override val id: Id,
    override val level: Level,
    val range: Int,
    val resolves: Resolution,
    val castingTime: CastingTime = CastingTime.Action,
    val concentration: Int? = null,
) : ListedSpell {
    init {
        require(range >= TOUCH) { "A spell reaches at least $TOUCH feet, not $range" }
        val grows = when (resolves) {
            is Resolution.Attack -> resolves.upgrade != null || resolves.moreBeams > 0
            is Resolution.Save -> when (val failed = resolves.onFail) {
                is Resolution.Save.OnFail.Damages -> failed.upgrade != null
                is Resolution.Save.OnFail.Afflicts, is Resolution.Save.OnFail.Commanded -> false
            }
            is Resolution.Automatic -> false
        }
        require(!grows || level.isCantrip) { "Only a cantrip grows with its caster's level" }
        require(!upcasts || !level.isCantrip) { "A cantrip is cast without a slot, so no higher slot adds to it" }
        require(concentration == null || concentration >= 1) { "A spell held with Concentration lasts a minute or more" }
        require((concentration != null) == lingers) {
            "A spell is held with Concentration exactly when what it leaves on creatures lasts: bonuses, a ward held up, a mark or a condition"
        }
    }

    /** Whether what it leaves on the creatures it strikes lasts: bonuses given, a ward held up, or a condition from a failed save. */
    private val lingers: Boolean
        get() = when (resolves) {
            is Resolution.Attack -> false
            is Resolution.Save -> resolves.onFail is Resolution.Save.OnFail.Afflicts
            is Resolution.Automatic ->
                resolves.bonuses.isNotEmpty() || resolves.ward is Resolution.Automatic.Ward.HeldArmorClass || resolves.mark != null
        }

    /** A spell the rules cast always does something. */
    override val acts: Boolean get() = true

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
     * How many beams its spell attack makes at [tier], each its own attack roll: the [Resolution.Attack.beams] it makes
     * at first and [Resolution.Attack.moreBeams] more each time it grows. One for any other spell.
     */
    fun beamsAt(tier: CantripTier): Int = when (resolves) {
        is Resolution.Attack -> resolves.beams + resolves.moreBeams * tier.upgrades
        is Resolution.Save, is Resolution.Automatic -> 1
    }

    /** What its spell attack's dice come to on average at [tier], over all its beams. Nothing for any other spell. */
    fun averageDamageAt(tier: CantripTier): Double = when (resolves) {
        is Resolution.Attack -> resolves.average(tier.upgrades) * beamsAt(tier)
        is Resolution.Save, is Resolution.Automatic -> 0.0
    }

    /**
     * The damage a hit of its spell attack, or a failed save against it, deals at [tier]: the upgrade's dice added once
     * for each time grown.
     */
    fun damageAt(tier: CantripTier): Damage = when (resolves) {
        is Resolution.Attack -> resolves.damage(tier.upgrades) { it.upgrade }
        is Resolution.Save -> when (val failed = resolves.onFail) {
            is Resolution.Save.OnFail.Damages -> scaled(failed.dice, failed.upgrade, tier.upgrades, failed.type)
            is Resolution.Save.OnFail.Afflicts, is Resolution.Save.OnFail.Commanded -> error("$id deals no damage")
        }
        is Resolution.Automatic -> error("$id deals no damage that grows")
    }

    /**
     * The damage a hit of its spell attack deals cast with a slot of [slot], its own level or higher: the upcast dice
     * added once for each level above its own.
     */
    fun damageWith(slot: Level): Damage = attack().damage(levelsAbove(slot)) { it.upcast }

    /**
     * What a hit of its spell attack, cast with a slot of [slot], leaves to deal at the end of the target's next turn:
     * the later dice with the upcast dice added once for each level above its own. None for a spell leaving no damage.
     */
    fun laterDamageWith(slot: Level): Resolution.Attack.OnHit.DamageAtItsTurnEnd? = attack().laterDamage(levelsAbove(slot))

    /** How many levels a slot of [slot], its own level or higher, is above the spell's. */
    fun levelsAbove(slot: Level): Int {
        require(slot >= level) { "A spell of level ${level.value} is cast with a slot of its level or higher, not ${slot.value}" }
        return slot.value - level.value
    }

    private fun attack(): Resolution.Attack = when (resolves) {
        is Resolution.Attack -> resolves
        is Resolution.Save, is Resolution.Automatic -> error("$id makes no spell attack")
    }

    /**
     * The part of a turn a caster spends casting a spell: its action, its Bonus Action, or its Reaction, taken when an
     * attack roll hits it.
     */
    enum class CastingTime { Action, BonusAction, Reaction }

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
         * grows with its caster's level, for a levelled spell the dice it adds for each level of a higher slot, to the
         * hit and to what it leaves alike. Dice of another die than its own add nothing. A miss deals half the hit's
         * damage, rounded down, when it [halvesOnAMiss]. It makes [beams] attack rolls, each its own beam, and a cantrip
         * [moreBeams] more each time it grows.
         */
        class Attack(
            private val dice: DiceExpression,
            private val type: DamageType,
            internal val upgrade: DiceExpression?,
            val upcast: DiceExpression? = null,
            val onHit: OnHit? = null,
            val halvesOnAMiss: Boolean = false,
            val beams: Int = 1,
            val moreBeams: Int = 0,
        ) : Resolution {
            init {
                require(beams >= 1) { "A spell attack makes at least one beam, not $beams" }
                require(moreBeams >= 0) { "A spell attack grows by no fewer beams, not $moreBeams" }
            }

            internal fun damage(times: Int, more: (Attack) -> DiceExpression?): Damage =
                scaled(dice, more(this), times, type)

            /** What one beam's dice come to on average, grown [times]. */
            internal fun average(times: Int): Double = added(dice, upgrade, times).let { it.count * (it.die.sides + 1) / 2.0 }

            /** What a hit leaves on its target besides the damage. */
            sealed interface OnHit {
                /** The next attack roll against the target before the end of the caster's next turn has Advantage. */
                data object OpenToTheNextAttack : OnHit

                /** At the end of the target's next turn it takes [dice] of [type], once. */
                data class DamageAtItsTurnEnd(val dice: DiceExpression, val type: DamageType) : OnHit

                /** The target regains no Hit Points until the end of the caster's next turn. */
                data object NoHealing : OnHit

                /** The target makes no Opportunity Attacks until its own next turn starts. */
                data object NoOpportunityAttacks : OnHit
            }

            /**
             * What its hit leaves [onHit] deals at the end of the target's turn, cast [levelsAbove] its own level: the
             * upcast dice added once for each level when they roll the same die.
             */
            internal fun laterDamage(levelsAbove: Int): OnHit.DamageAtItsTurnEnd? = when (val later = onHit) {
                is OnHit.DamageAtItsTurnEnd -> later.copy(dice = added(later.dice, upcast, levelsAbove))
                OnHit.OpenToTheNextAttack, OnHit.NoHealing, OnHit.NoOpportunityAttacks, null -> null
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
                 * The creature has each of [conditions] while the caster keeps Concentration. It saves again at the end
                 * of each of its turns: a success ends them all, and a failure leaves them, or with a [worse] condition
                 * leaves it that instead, with no more saves. Any damage ends them when they [endsOnDamage]; another
                 * creature can shake it out of them when they are [shaken]; and damage that hurts it gives it the save
                 * again, with Advantage, when it [savesOnDamage].
                 */
                class Afflicts(
                    conditions: List<Condition>,
                    val worse: Condition? = null,
                    val endsOnDamage: Boolean = false,
                    val shaken: Boolean = false,
                    val savesOnDamage: Boolean = false,
                ) : OnFail {
                    val conditions: List<Condition> = conditions.toList()

                    init {
                        require(this.conditions.isNotEmpty()) { "A failed save afflicts with at least one condition" }
                        require(this.conditions.distinct() == this.conditions) { "A failed save gives each condition once" }
                    }

                    override fun equals(other: Any?): Boolean = other is Afflicts && other.conditions == conditions &&
                        other.worse == worse && other.endsOnDamage == endsOnDamage && other.shaken == shaken &&
                        other.savesOnDamage == savesOnDamage

                    override fun hashCode(): Int = listOf(conditions, worse, endsOnDamage, shaken, savesOnDamage).hashCode()
                }

                /** The creature follows one of the [commands] on its next turn, whichever its caster picks. */
                class Commanded(commands: List<Command>) : OnFail {
                    val commands: List<Command> = commands.toList()

                    init {
                        require(this.commands.isNotEmpty()) { "A command is picked from at least one" }
                        require(this.commands.distinct() == this.commands) { "Each command is offered once" }
                    }

                    override fun equals(other: Any?): Boolean = other is Commanded && other.commands == commands

                    override fun hashCode(): Int = commands.hashCode()

                    /**
                     * A command a creature follows on its next turn: to halt, taking no action or Bonus Action and not
                     * moving, or to grovel, falling Prone and then doing the same.
                     */
                    enum class Command { Halt, Grovel }
                }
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
         * each given the [healing], the [ward], the [toughness] or the [cure]. A higher slot adds [moreTargets] for each
         * level above its own.
         */
        class Automatic(
            val side: Side,
            val targets: Targets,
            val damage: Damage?,
            bonuses: List<RollBonus>,
            val moreTargets: Int = 0,
            val healing: Healing? = null,
            val ward: Ward? = null,
            val toughness: Toughness? = null,
            val cure: Cure? = null,
            val mark: Mark? = null,
        ) : Resolution {
            val bonuses: List<RollBonus> = bonuses.toList()

            init {
                val gives = listOf(this.bonuses.isNotEmpty(), healing != null, ward != null, toughness != null, cure != null, mark != null)
                    .count { it }
                when (targets) {
                    is Targets.Darts -> require(damage != null && gives == 0) {
                        "Each dart deals damage, and leaves nothing lasting"
                    }
                    is Targets.Creatures -> require(damage == null && gives == 1) {
                        "A spell that strikes creatures without darts gives them one of bonuses, healing, a ward, toughness, a cure or a mark, and deals no damage"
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

            /** What a spell does to the Armor Class of each creature it strikes. */
            sealed interface Ward {
                /** While it wears no armour its Armor Class is [base] plus its Dexterity modifier, until the fight ends. */
                data class BaseArmorClass(val base: Int) : Ward {
                    init {
                        require(base >= 10) { "A base Armor Class is at least the 10 of no armour, not $base" }
                    }
                }

                /** Its Armor Class is [bonus] higher until its caster's next turn starts. */
                data class RaisedArmorClass(val bonus: Int) : Ward {
                    init {
                        require(bonus >= 1) { "A ward raises Armor Class by 1 or more, not $bonus" }
                    }
                }

                /** Its Armor Class is [bonus] higher while its caster keeps Concentration on the spell. */
                data class HeldArmorClass(val bonus: Int) : Ward {
                    init {
                        require(bonus >= 1) { "A ward raises Armor Class by 1 or more, not $bonus" }
                    }
                }
            }

            /**
             * Its Hit Point maximum rises by [points] until the fight ends, and it regains [points] Hit Points, more
             * with its caster's features for healing cast with a slot, as Aid gives.
             */
            data class Toughness(val points: Int) {
                init {
                    require(points >= 1) { "Toughness raises Hit Points by 1 or more, not $points" }
                }
            }

            /**
             * It is marked: each hit its caster's attack rolls land on it deals [dice] of [type] more while the caster
             * keeps Concentration, and the caster may move the mark with its Bonus Action once it drops.
             */
            data class Mark(val dice: DiceExpression, val type: DamageType)

            /** It is rid of the worst of these [conditions] it has, if any, as Lesser Restoration ends one. */
            class Cure(conditions: Set<Condition>) {
                val conditions: Set<Condition> = conditions.toSet()

                init {
                    require(this.conditions.isNotEmpty()) { "A cure ends at least one condition" }
                }

                /** The worst of its conditions among those a creature [has], or null when it has none of them. */
                fun worstOf(has: (Condition) -> Boolean): Condition? =
                    Condition.worstFirst.firstOrNull { it in conditions && has(it) }
            }

            /**
             * Hit Points a creature regains: [dice] plus its caster's spellcasting ability modifier, and [upcast] more
             * dice of the same die for each level of a higher slot.
             */
            class Healing(private val dice: DiceExpression, val upcast: DiceExpression) {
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
        /** The content entry it names. */
        val content: ContentId get() = id

        /** Its name within its plugin's content, the same in every book that prints it. */
        internal val name: String get() = id.name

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
private fun added(dice: DiceExpression, more: DiceExpression?, times: Int): DiceExpression =
    more?.takeIf { it.die == dice.die }?.let { DiceExpression(dice.count + it.count * times, dice.die) } ?: dice

/** [added] dice of [type] as damage. */
private fun scaled(dice: DiceExpression, more: DiceExpression?, times: Int, type: DamageType): Damage =
    Damage(Amount(Amount.Rolled(added(dice, more, times), null), null), type)

private const val TOUCH = 5
