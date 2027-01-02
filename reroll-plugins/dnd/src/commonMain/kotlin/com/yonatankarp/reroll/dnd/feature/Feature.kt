package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.formula.Numbers
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.jvm.JvmInline

/**
 * A class's, species' or feat's feature, as far as the rules read it: its [name], what it does all the time, the
 * [uses] it counts, if any, the ways it can be used on a turn, in the order its content lists them (Channel
 * Divinity's Divine Spark, then its Radiant and Necrotic sparks), and the [variants] a character picks one of, as Divine
 * Order's Protector or Thaumaturge, and the character level it [starts] at, as a goliath's Large Form at 5: granted
 * earlier, the character has it from then. A character has a feature once, however many times it is granted.
 */
class Feature(
    val id: Id,
    val name: String,
    passives: List<Passive>,
    val uses: Uses?,
    activations: List<Activation>,
    variants: List<Variant> = emptyList(),
    val starts: Level = Level.of(1),
) {
    val passives: List<Passive> = passives.toList()

    val activations: List<Activation> = activations.toList()

    val variants: List<Variant> = variants.toList()

    /**
     * What the feature does all the time with the variants [picked] among its own joined in, or with none of its own
     * picked, its first: its own passives, then each variant's in the order the feature lists them.
     */
    fun passivesWith(picked: Collection<Variant>): List<Passive> {
        val chosen = variants.filter { it in picked }.ifEmpty { variants.take(1) }
        return passives + chosen.flatMap { it.passives }
    }

    /**
     * One of the ways a feature can be taken, as Divine Order's Thaumaturge: the [id] its content gives it, its [name]
     * and what it does all the time.
     */
    class Variant(val id: String, val name: String, passives: List<Passive>) {
        val passives: List<Passive> = passives.toList()
    }

    @JvmInline
    value class Id(private val id: ContentId) {
        /** The content entry the feature is. */
        val content: ContentId get() = id

        override fun toString(): String = id.toString()
    }

    /**
     * The uses a feature counts in its [pool], as Second Wind's: at most [most] of them, worked out from the creature,
     * and given back as each rest of [recharges] ends.
     */
    class Uses(val pool: Pool, private val most: Formula, recharges: Map<Rest, Recharge>) {
        val recharges: Map<Rest, Recharge> = recharges.toMap()

        /** How many uses the creature whose [numbers] these are has between rests. */
        fun most(numbers: Numbers): Int = most.evaluate(numbers)

        /** What a rest gives back: one use, as Second Wind's Short Rest, or all of them. */
        enum class Recharge { One, All }
    }

    /**
     * Using a feature on a turn: the part of the turn it takes, the uses of pools it [spends], in the order written
     * (Second Wind's one of its own; Wild Resurgence's one of Wild Shape's and one of its own; a Lay On Hands cure's
     * five of its pool), what it does, the [label] it is known by among the feature's ways of being used, if any
     * (Channel Divinity's Divine Spark), whom it [reaches], and whether its action is the Magic action ([magic]), as
     * Divine Spark's, which the action Action Surge gives can't be. One used
     * [insteadOf] another feature's pool, as Sorcery Incarnate's paid Innate Sorcery, is offered only once every use of
     * that pool is spent, and what it leaves is that feature's own, so the two never stack.
     */
    class Activation(
        val cost: Cost,
        spends: List<Spend>,
        val effect: Effect,
        val label: String?,
        val reaches: Reach,
        val magic: Boolean = false,
        val insteadOf: Pool? = null,
    ) {
        val spends: List<Spend> = spends.toList()

        init {
            require(effect !is Effect.Tactics || cost == Cost.BonusAction) { "Tactics a feature gives take the Bonus Action" }
        }

        /** One that spends one use of [pool], or nothing where it is null. */
        constructor(cost: Cost, pool: Pool?, effect: Effect, label: String?, reaches: Reach, magic: Boolean = false) :
            this(cost, listOfNotNull(pool?.let { Spend(it, 1) }), effect, label, reaches, magic)

        /** [count] uses of [pool], spent each time it is used. */
        data class Spend(val pool: Pool, val count: Int) {
            init {
                require(count >= 1) { "A feature spends at least one use of a pool, not $count" }
            }
        }

        /**
         * The part of the turn using it takes: the action, as Divine Spark's, the Bonus Action, as Second Wind's, or
         * none, as Action Surge's.
         */
        enum class Cost { Action, BonusAction, Free }

        /**
         * Whom it works on: the one using it, one creature of its side within [Ally.feet], itself included unless [Ally.notSelf], one foe
         * within [Foe.feet], or up to [BloodiedAllies.count] creatures of its side within [BloodiedAllies.feet] that
         * are Bloodied, itself included unless [BloodiedAllies.notSelf], chosen one by one.
         */
        sealed interface Reach {
            data object Itself : Reach

            /** One creature of its side within [feet]; with [notSelf] another than its user, with [seen] one its user sees. */
            data class Ally(val feet: Int, val notSelf: Boolean = false, val seen: Boolean = false) : Reach {
                init {
                    require(feet >= 1) { "A feature reaches at least 1 foot, not $feet" }
                }
            }

            /** One foe within [feet]; with [seen], one its user sees. */
            data class Foe(val feet: Int, val seen: Boolean = false) : Reach {
                init {
                    require(feet >= 1) { "A feature reaches at least 1 foot, not $feet" }
                }
            }

            /** Up to [count] Bloodied creatures of its side within [feet], with [notSelf] and [seen] as [Ally]'s. */
            data class BloodiedAllies(val feet: Int, val count: Int, val notSelf: Boolean = false, val seen: Boolean = false) : Reach {
                init {
                    require(feet >= 1) { "A feature reaches at least 1 foot, not $feet" }
                    require(count >= 1) { "A feature works on at least one creature, not $count" }
                }
            }
        }

        /** What using it does to the creature it reaches. */
        sealed interface Effect {
            /**
             * It regains Hit Points, as Second Wind's 1d10 plus the Fighter level or Divine Spark's 1d8 plus the
             * cleric's Wisdom modifier, worked out from the one using it.
             */
            class Heal(val amount: Amount) : Effect

            /** Its user gains Temporary Hit Points, as Tireless' 1d8 plus the ranger's Wisdom modifier. */
            class TempHp(val amount: Amount) : Effect

            /**
             * The [amount], worked out from the one using it and rolled once, is shared out among the creatures it
             * works on, the one with the most room first, each healed up to half its Hit Point maximum, as Preserve
             * Life's five times the Cleric level.
             */
            class SharedHeal(val amount: Amount) : Effect

            /**
             * It makes a saving throw of [ability] against the user's spell save DC, taking the [damage], worked out
             * from the user, on a failure and half of it on a success, as Divine Spark's Radiant and Necrotic sparks.
             */
            class SaveDamage(val ability: Ability, val damage: Damage) : Effect

            /**
             * The user makes an Unarmed Strike at the foe it reaches, as Martial Arts' Bonus Unarmed Strike, offered and
             * made only while the user wears no armour, holds no Shield and wields only Monk weapons.
             */
            data object UnarmedStrike : Effect

            /**
             * It regains Hit Points from the user's [pool]: as many as it has room for, up to what the pool has left,
             * each one spent from the pool, as Lay On Hands heals. shortcut: the user can't pick fewer than that;
             * upgrade when an amount can be asked for.
             */
            data class PoolHeal(val pool: Pool) : Effect

            /** Each of [conditions] it has ends, as Lay On Hands ends Poisoned. */
            class EndConditions(conditions: Set<Condition>) : Effect {
                val conditions: Set<Condition> = conditions.toSet()

                init {
                    require(this.conditions.isNotEmpty()) { "An effect ends at least one condition" }
                }
            }

            /**
             * The user takes each of [tactics] with its Bonus Action, which the activation takes, as Patient Defense's
             * Disengage and Dodge.
             */
            class Tactics(tactics: Set<Tactic>) : Effect {
                val tactics: Set<Tactic> = tactics.toSet()

                init {
                    require(this.tactics.isNotEmpty()) { "An effect takes at least one tactic" }
                }
            }

            /** The user gets back one of what [regained] names, of what it has spent, as Wild Resurgence's spell slot. */
            data class Regain(val regained: Regained) : Effect {
                /** What comes back: a spell slot of a [Slot.level], or one use of a [Use.pool]. */
                sealed interface Regained {
                    data class Slot(val level: Int) : Regained {
                        init {
                            require(level in 1..HIGHEST_SLOT) { "A spell slot is of level 1 to $HIGHEST_SLOT, not $level" }
                        }
                    }

                    data class Use(val pool: Pool) : Regained
                }

                private companion object {
                    const val HIGHEST_SLOT = 9
                }
            }

            /** It takes one more action this turn, as Action Surge gives, once a turn. */
            data object ExtraAction : Effect

            /**
             * Before it has moved this turn, it gives its next attack Advantage and can't move until the turn ends, as
             * Steady Aim does.
             */
            data object SteadyAim : Effect

            /**
             * It is changed as each of [changes] says, in their order, for [minutes] of a fight, as Rage changes the
             * barbarian; when it [endsConcentration], the user's Concentration ends too. One [extended] turn by turn,
             * as Rage is, lasts only until the end of the user's next turn unless the user extends it, and ends early
             * when the user is Incapacitated. One of no [minutes] lasts [untilNextTurn], as Reckless Attack: it is decided by
             * the user's first attack roll of its turn, and lasts from that roll until the user's next turn starts.
             */
            class Lasting(
                changes: List<Change>,
                val minutes: Int?,
                val endsConcentration: Boolean,
                val extended: Boolean,
            ) : Effect {
                val changes: List<Change> = changes.toList()

                init {
                    require(this.changes.isNotEmpty()) { "A lasting effect changes something" }
                    require(minutes == null || minutes >= 1) { "A lasting effect lasts at least a minute, not $minutes" }
                    require(this.changes.all { (it is Change.UntilNextTurn) == (minutes == null) }) {
                        "What lasts until its user's next turn starts lasts no minutes, and nothing else does"
                    }
                }

                /** Whether it lasts until its user's next turn starts, and not for minutes. */
                val untilNextTurn: Boolean get() = minutes == null

                /** One way a lasting effect changes the creature it works on. */
                sealed interface Change {
                    /** It has Resistance to damage of [type]. */
                    data class Resistance(val type: DamageType) : Change

                    /**
                     * Its weapon attacks made with [ability] deal [bonus] more damage, worked out from the user when it
                     * is used, as Rage Damage.
                     */
                    class DamageBonus(val ability: Ability, val bonus: Formula) : Change

                    /** Its checks of [ability] have Advantage. */
                    data class AdvantageOnChecks(val ability: Ability) : Change

                    /** Its saving throws of [ability] have Advantage. */
                    data class AdvantageOnSaves(val ability: Ability) : Change

                    /** It can't cast spells. */
                    data object NoSpells : Change

                    /** The attack rolls of its spells of the class that grants the feature have Advantage. */
                    data object AdvantageOnSpellAttacks : Change

                    /**
                     * The save DC of its spells of the class that grants the feature is [bonus] higher, worked out from
                     * the user when it is used.
                     */
                    class SpellSaveDcBonus(val bonus: Formula) : Change

                    /** A change from the user's attack roll until its next turn starts. */
                    sealed interface UntilNextTurn : Change

                    /** Its attack rolls made with [ability] have Advantage, as Reckless Attack gives Strength's. */
                    data class AdvantageOnAttacks(val ability: Ability) : UntilNextTurn

                    /** Attack rolls against it have Advantage. */
                    data object OpenToAttacks : UntilNextTurn
                }
            }
        }
    }
}
