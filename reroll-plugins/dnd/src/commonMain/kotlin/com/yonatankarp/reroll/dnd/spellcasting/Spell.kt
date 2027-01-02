package com.yonatankarp.reroll.dnd.spellcasting

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.jvm.JvmInline

/**
 * A spell: its level, its [range] in feet (5 for a touch), how it [resolves] (with a spell attack roll, with a saving
 * throw, or landing on its targets without a roll), the part of a turn [castingTime] spends, for one its caster
 * keeps up with Concentration, the most minutes it lasts ([concentration]), for one that strikes only creatures of
 * some types, those types ([creatureTypes]; empty for any creature), and whether it strikes only creatures its caster
 * can see ([seen]), as one aimed at "a creature you can see" does, the costly [material] components its caster
 * must have, if any, for one cast with the Reaction what it answers ([trigger]), an attack roll hitting its caster
 * unless written otherwise, whether casting it [takesAHand], with a Somatic or a Material component, and whether it has
 * the Ritual tag ([ritual]), so it may be cast between fights without a slot, whether it is cast [onlyBetweenFights],
 * as one that takes longer to cast than a fight leaves, or that its activation keeps for outside a fight, and for a
 * cantrip whose range doubles each time it grows, that it does ([doublesRange]), and whether it has a Material
 * component at all ([materialComponent]), costly or not, and for one that spends a second slot besides its own, as
 * Contingency spends the slot of the spell it stores, the least level of that slot ([alsoSpends]).
 */
class Spell(
    override val id: Id,
    override val level: Level,
    val range: Int,
    val resolves: Resolution,
    val castingTime: CastingTime = CastingTime.Action,
    val concentration: Int? = null,
    creatureTypes: Set<CreatureType> = emptySet(),
    val seen: Boolean = false,
    val material: Material? = null,
    val trigger: Trigger? = if (castingTime == CastingTime.Reaction) Trigger.HIT else null,
    val takesAHand: Boolean = false,
    val ritual: Boolean = false,
    val onlyBetweenFights: Boolean = false,
    val doublesRange: Boolean = false,
    val materialComponent: Boolean = false,
    val alsoSpends: Level? = null,
) : ListedSpell {
    val creatureTypes: Set<CreatureType> = creatureTypes.toSet()

    init {
        require(range >= TOUCH) { "A spell reaches at least $TOUCH feet, not $range" }
        require((trigger != null) == (castingTime == CastingTime.Reaction)) { "Exactly a spell cast with the Reaction answers a trigger" }
        val grows = when (resolves) {
            is Resolution.Attack -> resolves.upgrade != null || resolves.moreBeams > 0
            is Resolution.Save -> when (val failed = resolves.onFail) {
                is Resolution.Save.OnFail.Damages -> failed.upgrade != null
                is Resolution.Save.OnFail.Afflicts, is Resolution.Save.OnFail.Commanded, is Resolution.Save.OnFail.Modifies,
                is Resolution.Save.OnFail.Picked,
                is Resolution.Save.OnFail.Polymorphs,
                -> false
            }
            is Resolution.Automatic -> false
        }
        require(!(grows || doublesRange) || level.isCantrip) { "Only a cantrip grows with its caster's level" }
        require(!upcasts || !level.isCantrip) { "A cantrip is cast without a slot, so no higher slot adds to it" }
        require((resolves as? Resolution.Attack)?.leap == null || !level.isCantrip) {
            "Only a levelled spell's attack leaps, as often as the level of its slot"
        }
        // A second slot is spent only where its own is: a levelled spell cast with its slot on the turn, never a ritual,
        // a Reaction or a spell attack, whose casts spend one slot.
        require(
            alsoSpends == null || (!level.isCantrip && !ritual && castingTime != CastingTime.Reaction && resolves !is Resolution.Attack),
        ) { "Only a levelled spell cast on the turn, neither a ritual nor a spell attack, spends a second slot" }
        require(concentration == null || concentration >= 1) { "A spell held with Concentration lasts a minute or more" }
        require((concentration != null) == lingers) {
            "A spell is held with Concentration exactly when what it leaves on creatures lasts: bonuses, a ward held up, a mark or a condition"
        }
    }

    /**
     * Whether what it leaves on the creatures it strikes lasts: bonuses given, a ward held up, or a condition or dice off
     * rolls from a failed save.
     */
    private val lingers: Boolean
        get() = when (resolves) {
            is Resolution.Attack -> false
            is Resolution.Save -> when (val failed = resolves.onFail) {
                is Resolution.Save.OnFail.Afflicts -> failed.minutes == null
                is Resolution.Save.OnFail.Picked -> failed.options.first().minutes == null
                is Resolution.Save.OnFail.Modifies -> true
                is Resolution.Save.OnFail.Polymorphs -> true
                is Resolution.Save.OnFail.Damages, is Resolution.Save.OnFail.Commanded -> false
            }
            is Resolution.Automatic -> resolves.lingers
        }

    /** A spell the rules cast always does something. */
    override val acts: Boolean get() = true

    /** How far it reaches at [tier]: its [range], doubled each time it grows where it [doublesRange]. */
    fun rangeAt(tier: CantripTier): Int = if (doublesRange) range shl tier.upgrades else range

    /** A cantrip, cast without a spell slot. */
    val isCantrip: Boolean get() = level.isCantrip

    /** Whether a higher slot adds anything to it: dice to its damage, its healing or what its mark or favor deals, or targets. */
    val upcasts: Boolean
        get() = when (resolves) {
            is Resolution.Attack -> resolves.upcast != null || resolves.laterUpcast != null || resolves.upcastBeams > 0
            is Resolution.Save -> (resolves.onFail as? Resolution.Save.OnFail.Damages)?.upcast != null || resolves.moreTargets > 0
            is Resolution.Automatic -> resolves.moreTargets > 0 || when (val gift = (resolves as? Resolution.Automatic.Gives)?.gift) {
                is Resolution.Automatic.Healing -> true
                is Resolution.Automatic.Toughness -> gift.upcast > 0
                is Resolution.Automatic.Mark -> gift.upcast != null
                is Resolution.Automatic.Favor -> gift.upcast != null
                is Resolution.Automatic.Bonuses, is Resolution.Automatic.Guidance, is Resolution.Automatic.Ward, is Resolution.Automatic.Cure,
                is Resolution.Automatic.Revival, is Resolution.Automatic.Glows,
                Resolution.Automatic.Stabilize, null,
                -> false
            }
        }

    /**
     * How many beams its spell attack makes at [tier], each its own attack roll: the [Resolution.Attack.beams] it makes
     * at first and [Resolution.Attack.moreBeams] more each time it grows. One for any other spell.
     */
    fun beamsAt(tier: CantripTier): Int = when (resolves) {
        is Resolution.Attack -> resolves.beams + resolves.moreBeams * tier.upgrades
        is Resolution.Save, is Resolution.Automatic -> 1
    }

    /**
     * How many beams its spell attack makes at [tier] cast [levelsAbove] its own level: those it makes at the tier and
     * [Resolution.Attack.upcastBeams] more for each level of a higher slot. One for any other spell.
     */
    fun beamsAt(tier: CantripTier, levelsAbove: Int): Int = beamsAt(tier) + when (resolves) {
        is Resolution.Attack -> resolves.upcastBeams * levelsAbove
        is Resolution.Save, is Resolution.Automatic -> 0
    }

    /** What its spell attack's dice come to on average at [tier], over all its beams. Nothing for any other spell. */
    fun averageDamageAt(tier: CantripTier): Double = when (resolves) {
        is Resolution.Attack -> resolves.average(tier.upgrades) * beamsAt(tier)
        is Resolution.Save, is Resolution.Automatic -> 0.0
    }

    /** How many levels a slot of [slot], its own level or higher, is above the spell's. */
    fun levelsAbove(slot: Level): Int {
        require(slot >= level) { "A spell of level ${level.value} is cast with a slot of its level or higher, not ${slot.value}" }
        return slot.value - level.value
    }

    /**
     * A spell's costly Material components: what they are [worth] together, which its caster must have to cast it, and
     * the part of that the spell [consumes], spent each time it is cast. A carried one of the [items] worth as much is
     * the component: kept, or used up when the spell consumes it all; none of them for a spell consuming only a part.
     */
    data class Material(val worth: Coins, val consumes: Coins = Coins.None, val items: Set<ContentId> = emptySet()) {
        init {
            require(worth > Coins.None) { "A costly component is worth something" }
            require(consumes <= worth) { "A spell consumes at most what its components are worth, not $consumes of $worth" }
            require(items.isEmpty() || consumes == Coins.None || consumes == worth) { "An item is the component kept or used up whole" }
        }
    }

    /**
     * The part of a turn a caster spends casting a spell: its action, its Bonus Action, or its Reaction, taken when its
     * [trigger] comes.
     */
    enum class CastingTime { Action, BonusAction, Reaction }

    /**
     * What a spell cast with the Reaction answers: an attack roll hitting its caster ([On.Hit]), or its caster taking
     * damage from a creature ([On.Damaged]), only one it can see where [seen] says so; and besides, its caster targeted by
     * the spell [targetedBy], as Shield answers Magic Missile, if any.
     */
    data class Trigger(val on: On, val seen: Boolean = false, val targetedBy: Id? = null) {
        enum class On { Hit, Damaged }

        companion object {
            /** Being hit by an attack roll, as Shield answers. */
            val HIT: Trigger = Trigger(On.Hit)
        }
    }

    /**
     * Which side of the caster a spell strikes, or the caster alone. [OtherAllies] is the caster's own side without
     * the caster, as "another creature" is printed.
     */
    enum class Side { Foes, Allies, OtherAllies, Itself }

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
         * [moreBeams] more each time it grows. Where its caster picks the damage's type from [types], a hit deals the
         * one of them its target takes the most from, whatever type it is written with; and where it [leap]s, a hit
         * whose dice show the same number twice goes on to another creature. A levelled spell's beams grow by
         * [upcastBeams] for each level of a higher slot. What a higher slot adds to what a hit leaves for later,
         * [laterUpcast], is what it adds to the hit unless the spell grows one of the two alone.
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
            types: List<DamageType> = emptyList(),
            val leap: Leap? = null,
            val upcastBeams: Int = 0,
            val laterUpcast: DiceExpression? = upcast,
        ) : Resolution {
            /** The damage types its caster picks from, in the order written; none where it deals the one it is written with. */
            val types: List<DamageType> = types.toList()

            init {
                require(beams >= 1) { "A spell attack makes at least one beam, not $beams" }
                require(moreBeams >= 0) { "A spell attack grows by no fewer beams, not $moreBeams" }
                require(this.types.distinct() == this.types) { "Each damage type a caster may pick is offered once" }
                require(leap == null || (beams == 1 && moreBeams == 0 && upcastBeams == 0)) { "A spell attack that leaps makes one attack roll" }
                require(upcastBeams >= 0) { "A higher slot adds no fewer beams, not $upcastBeams" }
            }

            /**
             * Where two or more of a hit's damage dice show the same number, the attack leaps to another creature within
             * [feet] of the one it hit, never one this casting struck before, with an attack roll and a damage roll of its
             * own; as often as the level of the slot it was cast with.
             */
            data class Leap(val feet: Int) {
                init {
                    require(feet >= TOUCH) { "An attack leaps at least $TOUCH feet, not $feet" }
                }
            }

            /** The damage a hit deals at [tier]: the upgrade's dice added once for each time it has grown. */
            fun damageAt(tier: CantripTier): Damage = scaled(dice, upgrade, tier.upgrades, type)

            /** The damage a hit deals cast [levelsAbove] its own level: the upcast dice added once for each level. */
            fun damageWith(levelsAbove: Int): Damage = scaled(dice, upcast, levelsAbove, type)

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

                /** The target has [condition] until the end of the caster's next turn. */
                data class Afflicts(val condition: Condition) : OnHit
            }

            /**
             * What its hit leaves [onHit] deals at the end of the target's turn, cast [levelsAbove] its own level: the
             * dice a higher slot adds to it added once for each level when they roll the same die. None for a hit leaving
             * no damage.
             */
            fun laterDamageWith(levelsAbove: Int): OnHit.DamageAtItsTurnEnd? = when (val later = onHit) {
                is OnHit.DamageAtItsTurnEnd -> later.copy(dice = added(later.dice, laterUpcast, levelsAbove))
                OnHit.OpenToTheNextAttack, OnHit.NoHealing, OnHit.NoOpportunityAttacks, is OnHit.Afflicts, null -> null
            }
        }

        /**
         * A saving throw of [ability] against the caster's spell save DC, made by up to [targets] foes, and by
         * [moreTargets] more for each level of a higher slot, each chosen by the caster and kept [together] where it
         * says so; or by every creature an [area] catches: a failure does what [onFail] says, a success nothing unless
         * the failure's damage is [OnFail.Damages.halved].
         */
        class Save(
            val ability: Ability,
            val onFail: OnFail,
            val area: Area? = null,
            val moreTargets: Int = 0,
            val targets: Int = 1,
            val together: Together? = null,
        ) : Resolution {
            init {
                require(moreTargets >= 0) { "A higher slot adds no fewer targets, not $moreTargets" }
                require(targets >= 1) { "A save strikes at least one foe, not $targets" }
                require(area == null || moreTargets == 0) { "An area catches whom it catches; a higher slot adds no target to it" }
                require(area == null || (targets == 1 && together == null)) { "An area catches whom it catches, not foes chosen" }
            }

            /** Whom it strikes cast [levelsAbove] its own level: its [targets] foes, and [moreTargets] more for each level. */
            fun targetsAbove(levelsAbove: Int): Targets.Creatures = Targets.Creatures(targets + moreTargets * levelsAbove)

            /** How the foes a caster chooses must stand. */
            sealed interface Together {
                /** The first within the spell's range, and every other within [feet] of the first. */
                data class NearTheFirst(val feet: Int) : Together {
                    init {
                        require(feet >= TOUCH) { "Targets kept near the first are kept at least $TOUCH feet off, not $feet" }
                    }
                }

                /** Each within the spell's range, and every two within [feet] of each other. */
                data class WithinEachOther(val feet: Int) : Together {
                    init {
                        require(feet >= TOUCH) { "Targets kept within reach of each other are kept at least $TOUCH feet off, not $feet" }
                    }
                }

                /** All inside one cube [side] feet across, aimed at a square within the spell's range. */
                data class InACube(val side: Int) : Together {
                    init {
                        require(side >= TOUCH) { "A cube is at least $TOUCH feet across, not $side" }
                    }
                }
            }

            /** What a failed save does. */
            sealed interface OnFail {
                /**
                 * [dice] of [type], for a cantrip with the [upgrade] dice added each time it grows with its caster's
                 * level, for a levelled spell with the [upcast] dice added for each level of a higher slot; half of it,
                 * rounded down, on a success when it is [halved]; and what a failure leaves on the creature besides
                 * ([rider]), if anything.
                 */
                class Damages(
                    internal val dice: DiceExpression,
                    internal val type: DamageType,
                    internal val upgrade: DiceExpression?,
                    val rider: Rider? = null,
                    val upcast: DiceExpression? = null,
                    val halved: Boolean = false,
                ) : OnFail {
                    /** The damage a failure takes at [tier]: the upgrade's dice added once for each time it has grown. */
                    fun damageAt(tier: CantripTier): Damage = scaled(dice, upgrade, tier.upgrades, type)

                    /** The damage a failure takes cast [levelsAbove] its own level: the upcast dice added once for each level. */
                    fun damageWith(levelsAbove: Int): Damage = scaled(dice, upcast, levelsAbove, type)

                    /** What a failure leaves on the creature besides the damage. */
                    sealed interface Rider {
                        /** Its next attack roll before the end of its own next turn has Disadvantage. */
                        data object DisadvantageOnItsNextAttack : Rider

                        /**
                         * It is pushed [feet] straight away from the caster, as far as walls and other creatures let it,
                         * only where it is no larger than the [largest] size the spell prints, if it prints one.
                         */
                        data class PushedAway(val feet: Int, val largest: Size? = null) : Rider {
                            init {
                                require(feet >= TOUCH) { "A push moves a creature at least $TOUCH feet, not $feet" }
                            }
                        }

                        /**
                         * It takes its Reaction, if it has one and can, to move as far away from the caster as its Speed
                         * takes it, its own move, provoking Opportunity Attacks as one does.
                         */
                        data object FleesWithItsReaction : Rider

                        /** It returns to its true form: a form or another shape of its own it is in ends. */
                        data object RevertsShape : Rider
                    }
                }

                /**
                 * The creature has each of [conditions] while the caster keeps Concentration. It saves again at the end
                 * of each of its turns: a success ends them all, and a failure leaves them, or with a [worse] condition
                 * leaves it that instead, with no more saves. Any damage ends them when they [endsOnDamage]; another
                 * creature can shake it out of them when they are [shaken]; and damage that hurts it gives it the save
                 * again, with Advantage, when it [savesOnDamage]. One it [breaksFree] of makes no saves again: it can
                 * take its action to make a check with that skill against the caster's spell save DC instead, a success
                 * ending them all. A creature immune to the condition one of them is given [immuneWith] is not given
                 * that one either. One of them that [endsWith] another of them lasts only while the creature has that
                 * other from the same save: a cure that ends the other ends it too, and a creature immune to the other
                 * is not given it. A creature of one of the [sparedTypes], or a character of one of the [sparedPeoples]
                 * (its species, by the name of its id), succeeds on the save without a roll, as does a creature
                 * immune to Exhaustion where the affliction [sparesExhaustionImmune]. With [minutes], they are not held
                 * with Concentration but last that many minutes, whatever the caster does.
                 */
                class Afflicts(
                    conditions: List<Condition>,
                    val worse: Condition? = null,
                    val endsOnDamage: Boolean = false,
                    val shaken: Boolean = false,
                    val savesOnDamage: Boolean = false,
                    val breaksFree: Skill? = null,
                    immuneWith: Map<Condition, Condition> = emptyMap(),
                    sparedTypes: Set<CreatureType> = emptySet(),
                    sparedPeoples: Set<String> = emptySet(),
                    val sparesExhaustionImmune: Boolean = false,
                    endsWith: Map<Condition, Condition> = emptyMap(),
                    val minutes: Int? = null,
                ) : OnFail {
                    val conditions: List<Condition> = conditions.toList()

                    val immuneWith: Map<Condition, Condition> = immuneWith.toMap()

                    val endsWith: Map<Condition, Condition> = endsWith.toMap()

                    val sparedTypes: Set<CreatureType> = sparedTypes.toSet()

                    val sparedPeoples: Set<String> = sparedPeoples.toSet()

                    init {
                        require(this.conditions.isNotEmpty()) { "A failed save afflicts with at least one condition" }
                        require(this.conditions.distinct() == this.conditions) { "A failed save gives each condition once" }
                        require(breaksFree == null || (worse == null && !savesOnDamage)) {
                            "A creature that breaks free of a condition makes no saves against it again"
                        }
                        require(this.immuneWith.keys.all { it in this.conditions }) { "Only a condition the save gives is kept off with another" }
                        require(this.endsWith.all { (tied, root) -> tied in this.conditions && root in this.conditions && tied != root }) {
                            "A condition the save gives ends only with another it gives"
                        }
                        require(minutes == null || minutes >= 1) { "A condition held without Concentration lasts a minute or more, not $minutes" }
                    }

                    override fun equals(other: Any?): Boolean = other is Afflicts && other.conditions == conditions &&
                        other.worse == worse && other.endsOnDamage == endsOnDamage && other.shaken == shaken &&
                        other.savesOnDamage == savesOnDamage && other.breaksFree == breaksFree && other.immuneWith == immuneWith &&
                        other.sparedTypes == sparedTypes && other.sparedPeoples == sparedPeoples &&
                        other.sparesExhaustionImmune == sparesExhaustionImmune && other.endsWith == endsWith && other.minutes == minutes

                    override fun hashCode(): Int =
                        listOf(
                            conditions, worse, endsOnDamage, shaken, savesOnDamage, breaksFree, immuneWith, sparedTypes, sparedPeoples,
                            sparesExhaustionImmune, endsWith, minutes,
                        ).hashCode()
                }

                /**
                 * The creature is afflicted with one of the [options], whichever condition its caster picks once it
                 * fails, as Blindness/Deafness leaves it Blinded or Deafened: each gives one condition of its own, and
                 * all are held and spare creatures alike.
                 */
                class Picked(options: List<Afflicts>) : OnFail {
                    val options: List<Afflicts> = options.toList()

                    init {
                        require(this.options.isNotEmpty()) { "A condition is picked from at least one" }
                        require(this.options.all { it.conditions.size == 1 }) { "Each condition picked is given alone" }
                        require(this.options.map { it.conditions.single() }.distinct().size == this.options.size) { "Each condition is offered once" }
                        require(this.options.all { it.minutes == this.options.first().minutes }) { "The conditions picked from last alike" }
                        require(this.options.all { it.sparedTypes.isEmpty() && it.sparedPeoples.isEmpty() && !it.sparesExhaustionImmune }) {
                            "A condition picked once the save fails spares no one its save"
                        }
                    }

                    /** The option that gives [condition]. */
                    fun of(condition: Condition): Afflicts? = options.find { it.conditions.single() == condition }

                    override fun equals(other: Any?): Boolean = other is Picked && other.options == options

                    override fun hashCode(): Int = options.hashCode()
                }

                /**
                 * The creature's rolls of the kinds the [bonuses] name take their dice, or lose them where they subtract,
                 * while the caster keeps Concentration, as Bane takes a d4 off its attack rolls and saving throws.
                 */
                class Modifies(bonuses: List<RollBonus>) : OnFail {
                    val bonuses: List<RollBonus> = bonuses.toList()

                    init {
                        require(this.bonuses.isNotEmpty()) { "A failed save that modifies rolls modifies at least one kind" }
                        require(this.bonuses.distinctBy { it.to } == this.bonuses) { "A failed save modifies each kind of roll once" }
                    }

                    override fun equals(other: Any?): Boolean = other is Modifies && other.bonuses == bonuses

                    override fun hashCode(): Int = bonuses.hashCode()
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

                /**
                 * The creature takes the form of a stat block of one of the [types], or of any type where it names
                 * none, of a challenge rating no higher than its own, which its caster picks, keeping of its own what
                 * it [keeps], for as long as the caster keeps Concentration: it gains Temporary Hit Points of the
                 * form's Hit Points, the form ends once none are left where it ends [untilNoTempHp], and those left
                 * vanish as it ends.
                 */
                class Polymorphs(types: Set<CreatureType>, keeps: Set<Kept>, val untilNoTempHp: Boolean = true) : OnFail {
                    val types: Set<CreatureType> = types.toSet()

                    val keeps: Set<Kept> = keeps.toSet()

                    override fun equals(other: Any?): Boolean =
                        other is Polymorphs && other.types == types && other.keeps == keeps && other.untilNoTempHp == untilNoTempHp

                    override fun hashCode(): Int = listOf(types, keeps, untilNoTempHp).hashCode()
                }
            }

            /** Where the creatures that save stand: an area that catches them. */
            sealed interface Area

            /**
             * A sphere of [radius] feet round a point in range, which catches every creature within it, its caster and
             * the caster's own side too, or where [chosen] only the foes of the caster's choice within it.
             */
            data class Sphere(val radius: Int, val chosen: Boolean) : Area {
                init {
                    require(radius >= TOUCH) { "A sphere's radius is at least $TOUCH feet, not $radius" }
                }
            }

            /**
             * A cube [side] feet across that starts at its caster and lies just past it on one side, which catches every
             * creature within it, the caster's own side too.
             */
            @JvmInline
            value class Cube(val side: Int) : Area {
                init {
                    require(side >= TOUCH) { "A cube is at least $TOUCH feet across, not $side" }
                }
            }

            /**
             * A cone [length] feet long from its caster toward a square it picks, as wide at any point as it is far from
             * the caster there, which catches every creature within it, the caster's own side too.
             */
            @JvmInline
            value class Cone(val length: Int) : Area {
                init {
                    require(length >= TOUCH) { "A cone is at least $TOUCH feet long, not $length" }
                }
            }

            /**
             * A line [length] feet long and [width] feet wide from its caster toward a square it picks, which catches
             * every creature within it, the caster's own side too.
             */
            data class Line(val length: Int, val width: Int) : Area {
                init {
                    require(length >= TOUCH) { "A line is at least $TOUCH feet long, not $length" }
                    require(width >= TOUCH) { "A line is at least $TOUCH feet wide, not $width" }
                }
            }

            /**
             * A cube [side] feet across round a point in range, whose ground is Difficult Terrain while its caster
             * keeps Concentration, and which catches every creature within it as it is cast but the caster, the
             * caster's own side too. On the grid it spans its side in whole squares round the square aimed at: centred
             * on it for an odd number, and for an even number with it the north-west of the four middle squares.
             */
            @JvmInline
            value class RoughCube(val side: Int) : Area {
                init {
                    require(side >= TOUCH) { "A cube is at least $TOUCH feet across, not $side" }
                }
            }
        }

        /**
         * No roll: it strikes creatures on one [side] of the caster as its [targets] say, [Darts] each dealing their
         * damage, or creatures each given one [Gift]. A higher slot adds [moreTargets] for each level above its own.
         */
        sealed interface Automatic : Resolution {
            val side: Side
            val targets: Targets
            val moreTargets: Int

            /** Whether what it leaves on the creatures it strikes lasts while its caster keeps Concentration. */
            val lingers: Boolean

            /** What it strikes cast [levelsAbove] its own level: [moreTargets] more darts or creatures for each. */
            fun targetsAbove(levelsAbove: Int): Targets

            /** Darts at foes, each dealing [damage] and leaving nothing lasting. */
            class Darts(override val targets: Targets.Darts, val damage: Damage, override val moreTargets: Int = 0) : Automatic {
                init {
                    requireMoreTargets(moreTargets)
                }

                override val side: Side get() = Side.Foes

                override val lingers: Boolean get() = false

                override fun targetsAbove(levelsAbove: Int): Targets.Darts = Targets.Darts(targets.count + moreTargets * levelsAbove)
            }

            /** Creatures on [side], each given the [gift]. */
            class Gives(
                override val side: Side,
                override val targets: Targets.Creatures,
                val gift: Gift,
                override val moreTargets: Int = 0,
            ) : Automatic {
                init {
                    requireMoreTargets(moreTargets)
                }

                override val lingers: Boolean get() = gift.lingers

                override fun targetsAbove(levelsAbove: Int): Targets.Creatures =
                    Targets.Creatures(targets.count + moreTargets * levelsAbove)
            }

            /**
             * What a spell landing without a roll gives each creature it strikes: [Bonuses], [Guidance], [Healing], a
             * [Ward], [Toughness], a [Cure], a [Mark], a [Favor], a [Revival], [Glows] or [Stabilize].
             */
            sealed interface Gift {
                /** Whether it lasts while its caster keeps Concentration. */
                val lingers: Boolean
            }

            /** Each of [bonuses], added to its rolls while its caster keeps Concentration. */
            class Bonuses(bonuses: List<RollBonus>) : Gift {
                val bonuses: List<RollBonus> = bonuses.toList()

                init {
                    require(this.bonuses.isNotEmpty()) { "A spell's bonuses are at least one" }
                }

                override val lingers: Boolean get() = true
            }

            /**
             * [dice] added to its checks with the one of the [skills] its caster picks as it lands, while its caster
             * keeps Concentration.
             */
            class Guidance(val dice: DiceExpression, skills: List<Skill>) : Gift {
                /** The skills its caster picks from, in the order written. */
                val skills: List<Skill> = skills.toList()

                init {
                    require(this.skills.isNotEmpty()) { "A skill is picked from at least one" }
                    require(this.skills.distinct() == this.skills) { "Each skill a caster may pick is offered once" }
                }

                override val lingers: Boolean get() = true
            }

            /** What a spell does to the Armor Class of each creature it strikes. */
            sealed interface Ward : Gift {
                /**
                 * While it wears no armour its Armor Class is [base] plus its Dexterity modifier, for [minutes], through
                 * the fights and the time between them, as Mage Armor's eight hours.
                 */
                data class BaseArmorClass(val base: Int, val minutes: Int) : Ward {
                    init {
                        require(base >= 10) { "A base Armor Class is at least the 10 of no armour, not $base" }
                        require(minutes >= 1) { "A base Armor Class lasts a minute or more, not $minutes" }
                    }

                    override val lingers: Boolean get() = false
                }

                /** Its Armor Class is [bonus] higher until its caster's next turn starts. */
                data class RaisedArmorClass(val bonus: Int) : Ward {
                    init {
                        require(bonus >= 1) { "A ward raises Armor Class by 1 or more, not $bonus" }
                    }

                    override val lingers: Boolean get() = false
                }

                /** Its Armor Class is [bonus] higher while its caster keeps Concentration on the spell. */
                data class HeldArmorClass(val bonus: Int) : Ward {
                    init {
                        require(bonus >= 1) { "A ward raises Armor Class by 1 or more, not $bonus" }
                    }

                    override val lingers: Boolean get() = true
                }
            }

            /**
             * Its Hit Point maximum rises by [points] until the fight ends, and it regains [points] Hit Points, more
             * with its caster's features for healing cast with a slot, as Aid gives; [upcast] more of both for each
             * level of a higher slot.
             */
            data class Toughness(val points: Int, val upcast: Int = 0) : Gift {
                init {
                    require(points >= 1) { "Toughness raises Hit Points by 1 or more, not $points" }
                    require(upcast >= 0) { "A higher slot raises Hit Points by no less, not $upcast" }
                }

                override val lingers: Boolean get() = false

                /** The points it gives cast [levelsAbove] its own level. */
                fun pointsAbove(levelsAbove: Int): Int = points + upcast * levelsAbove
            }

            /**
             * It is marked: each hit its caster's attack rolls land on it deals [dice] of [type] more while the caster
             * keeps Concentration. Where the mark [hinders] abilities, the caster picks one of them as it lands, and
             * the creature's checks with that ability have Disadvantage for as long. Where it [moves], the caster may
             * move it with its Bonus Action to another creature in range once no creature still standing bears it; one
             * that moves on a [laterTurn] only on a turn after the one its bearer dropped on, as Hex's. A higher slot adds
             * [upcast] dice of the same die for each level.
             */
            data class Mark(
                val dice: DiceExpression,
                val type: DamageType,
                val hinders: List<Ability> = emptyList(),
                val moves: Boolean = false,
                val laterTurn: Boolean = false,
                val upcast: DiceExpression? = null,
            ) : Gift {
                init {
                    requireSameDie(upcast, dice)
                    require(hinders.distinct() == hinders) { "Each ability a mark may hinder is offered once" }
                    require(moves || !laterTurn) { "Only a mark that moves waits for a later turn to move" }
                }

                override val lingers: Boolean get() = true

                /** The dice each hit deals more, cast [levelsAbove] its own level. */
                fun diceAbove(levelsAbove: Int): DiceExpression = added(dice, upcast, levelsAbove)
            }

            /**
             * Its attacks with weapons (not its Unarmed Strike) deal [dice] of [type] more on each hit for [minutes],
             * with no Concentration, as Divine Favor's. A higher slot adds [upcast] dice of the same die for each level.
             */
            data class Favor(
                val dice: DiceExpression,
                val type: DamageType,
                val minutes: Int,
                val upcast: DiceExpression? = null,
            ) : Gift {
                init {
                    requireSameDie(upcast, dice)
                    require(minutes >= 1) { "A favor lasts a minute or more, not $minutes" }
                }

                override val lingers: Boolean get() = false

                /** The dice each hit deals more, cast [levelsAbove] its own level. */
                fun diceAbove(levelsAbove: Int): DiceExpression = added(dice, upcast, levelsAbove)
            }

            /** A dying creature not yet Stable becomes Stable, with no check, as Spare the Dying makes it. */
            data object Stabilize : Gift {
                override val lingers: Boolean get() = false
            }

            /** It is rid of the worst of these [conditions] it has, if any, as Lesser Restoration ends one. */
            class Cure(conditions: Set<Condition>) : Gift {
                val conditions: Set<Condition> = conditions.toSet()

                init {
                    require(this.conditions.isNotEmpty()) { "A cure ends at least one condition" }
                }

                override val lingers: Boolean get() = false

                /** The worst of its conditions among those a creature [has], or null when it has none of them. */
                fun worstOf(has: (Condition) -> Boolean): Condition? =
                    Condition.worstFirst.firstOrNull { it in conditions && has(it) }
            }

            /**
             * A member of its caster's side that died in this fight fewer than [withinRounds] rounds ago, as a minute is
             * ten, returns to life with [hp] Hit Points. Nothing in play dies of old age, so none is kept from it for that.
             */
            data class Revival(val hp: Int, val withinRounds: Int) : Gift {
                init {
                    require(hp >= 1) { "A creature revives with 1 or more Hit Points, not $hp" }
                    require(withinRounds >= 1) { "A revival reaches back a round or more, not $withinRounds" }
                }

                override val lingers: Boolean get() = false
            }

            /**
             * Its caster sheds [glow]: from wherever it stands while it [follows] it, as a light it holds; else from the
             * square it stood on as it cast, as a darkness spread there. It [lingers] while its caster keeps
             * Concentration, and otherwise until the fight ends.
             */
            data class Glows(val glow: Glow, val follows: Boolean, override val lingers: Boolean) : Gift

            /**
             * Hit Points a creature regains: [dice] plus its caster's spellcasting ability modifier, and [upcast] more
             * dice of the same die for each level of a higher slot.
             */
            class Healing(private val dice: DiceExpression, val upcast: DiceExpression) : Gift {
                init {
                    require(upcast.die == dice.die) { "A higher slot heals with dice of the spell's own die" }
                }

                override val lingers: Boolean get() = false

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

/** A higher slot adds no fewer than no targets. */
private fun requireMoreTargets(moreTargets: Int) {
    require(moreTargets >= 0) { "A higher slot adds no fewer targets, not $moreTargets" }
}

/** What a higher slot adds to a mark's or a favor's [dice] rolls their die. */
private fun requireSameDie(upcast: DiceExpression?, dice: DiceExpression) {
    require(upcast == null || upcast.die == dice.die) { "A higher slot adds dice of the spell's own die, not $upcast to $dice" }
}

private const val TOUCH = 5
