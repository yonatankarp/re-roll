package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.grid.ground.LightSensitivity
import com.yonatankarp.reroll.dnd.sight.blindedTo
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.sight.frightenedInSight
import com.yonatankarp.reroll.dnd.sight.sees
import com.yonatankarp.reroll.dnd.sight.seesCreature
import com.yonatankarp.reroll.dnd.sight.squareOf
import com.yonatankarp.reroll.dnd.sight.unseenInvisible
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier

/**
 * A rule that gives an attack roll Advantage or Disadvantage ([gives]), asked of the roll as it is made ([exact]) and
 * of the roll as a judge of the fight weighs it before anyone moves ([estimate]). The two agree unless a rule says
 * otherwise.
 */
internal enum class EdgeRule(val gives: Edge) {
    /** Help, given by another than the attacker, a spell, or the attacker's own Vex opened the target to the next attack. */
    Opened(Edge.Advantage) {
        override fun exact(roll: Roll): Boolean = roll.target.openingsFor(roll.attacker.id).isNotEmpty()
    },

    /** An effect gives the attacker's next attack Advantage, as Steady Aim does. */
    Emboldened(Edge.Advantage) {
        override fun exact(roll: Roll): Boolean = roll.attacker.nextAttackHas(Modifier.AdvantageOnItsNextAttack)
    },

    /** The target can't see the attacker's square for the light on it. The judge leaves light out. */
    UnseenInTheDark(Edge.Advantage) {
        override fun exact(roll: Roll): Boolean = !roll.state.sees(roll.target, roll.state.squareOf(roll.attacker), roll.rulebook)

        override fun estimate(roll: Roll): Boolean = false
    },

    /** The attacker is Invisible to the target. */
    UnseenInvisible(Edge.Advantage) {
        override fun exact(roll: Roll): Boolean = roll.state.unseenInvisible(roll.attacker, roll.target, roll.rulebook)
    },

    /** The target is Blinded, and its Blindsight, if any, doesn't reach the attacker. */
    TargetBlinded(Edge.Advantage) {
        override fun exact(roll: Roll): Boolean = roll.state.blindedTo(roll.target, roll.attacker, roll.rulebook)
    },

    /**
     * A condition on the target opens it to attacks. A creature at 0 Hit Points is Unconscious too, but no attack roll
     * goes at one: the roll passes it over for another foe.
     */
    TargetOpen(Edge.Advantage) {
        override fun exact(roll: Roll): Boolean = roll.target.isOpenToAttacks
    },

    /** The target is outlined, as by Faerie Fire, and the attacker sees it. The judge leaves light out. */
    TargetOutlined(Edge.Advantage) {
        override fun exact(roll: Roll): Boolean =
            roll.target.isOutlined && roll.state.seesCreature(roll.attacker, roll.target, roll.rulebook)

        override fun estimate(roll: Roll): Boolean =
            roll.target.isOutlined && !roll.state.blindedTo(roll.attacker, roll.target, roll.rulebook)
    },

    /** The target is Prone within 5 feet. The judge takes a melee attack reaching 5 feet to step beside it. */
    ProneBeside(Edge.Advantage) {
        override fun exact(roll: Roll): Boolean = roll.target.has(Condition.Prone) && roll.beside

        override fun estimate(roll: Roll): Boolean = roll.target.has(Condition.Prone) && roll.likelyBeside
    },

    /**
     * The attacker's stat block has Pack Tactics (its form's, if it has taken one), and one of its allies in the fight,
     * other than the target, stands within 5 feet of the target and is not Incapacitated (nor at 0 Hit Points, which
     * leaves it Unconscious). Both need a square: a creature with none is beside no one here, though elsewhere it is 0
     * feet from all. shortcut: a character never has it, even in a beast's Wild Shape that prints it, weaker than printed;
     * upgrade when a character in a form takes the form's traits.
     */
    PackTactics(Edge.Advantage) {
        override fun exact(roll: Roll): Boolean {
            if (roll.attacker.build != null || !roll.attacker.statBlock(roll.rulebook).packTactics) return false
            if (roll.state.squareOf(roll.target) == null) return false
            return roll.attacker.alliesOf(roll.state).any {
                it.id != roll.target.id && !it.isIncapacitated && !it.isUnconscious && roll.state.squareOf(it) != null &&
                    roll.state.feetBetween(it, roll.target) <= BESIDE
            }
        }
    },

    /** The spell is one an effect favours the attacker's class's spells with, as Innate Sorcery does. */
    FavouredSpell(Edge.Advantage) {
        override fun exact(roll: Roll): Boolean {
            val id = roll.action.id
            return id is KnownAction.Id.Cast && roll.attacker.favoured(id.spell)
        }
    },

    /**
     * A ranged attack with a foe beside the attacker that is standing and not Incapacitated. The judge counts only the
     * foes its side knows of.
     */
    Crowded(Edge.Disadvantage) {
        override fun exact(roll: Roll): Boolean = roll.crowdedAmong(roll.state.standingFoes(roll.attacker.side))

        override fun estimate(roll: Roll): Boolean = roll.crowdedAmong(roll.state.knownFoes(roll.attacker.side, roll.rulebook))
    },

    /** The target stands past the attack's normal range. */
    LongRange(Edge.Disadvantage) {
        override fun exact(roll: Roll): Boolean = roll.action.attack.range.normal?.let { roll.feet > it } ?: false
    },

    /**
     * Underwater, the attack is with a weapon, ranged, or melee by a creature with no Swim Speed with a weapon that does
     * not pierce.
     */
    Underwater(Edge.Disadvantage) {
        override fun exact(roll: Roll): Boolean = roll.state.hamperedUnderwater(roll.attacker, roll.action, roll.rulebook)
    },

    /** The target is Prone further off than 5 feet. The judge takes a melee attack reaching 5 feet to step beside it. */
    ProneAway(Edge.Disadvantage) {
        override fun exact(roll: Roll): Boolean = roll.target.has(Condition.Prone) && !roll.beside

        override fun estimate(roll: Roll): Boolean = roll.target.has(Condition.Prone) && !roll.likelyBeside
    },

    /** The attacker's weapon is Heavy, and its Strength (melee) or Dexterity (ranged) score is under 13. */
    TooHeavy(Edge.Disadvantage) {
        override fun exact(roll: Roll): Boolean {
            val abilities = roll.attacker.build?.abilities ?: return false
            val weapon = when (val id = roll.action.id) {
                is KnownAction.Id.Wielded -> roll.rulebook.weapon(id.weapon)
                is KnownAction.Id.Thrown -> roll.rulebook.weapon(id.weapon)
                is KnownAction.Id.Printed, KnownAction.Id.UnarmedStrike, is KnownAction.Id.Cast -> null
            }
            return weapon?.tooHeavyFor(abilities) == true
        }
    },

    /** The attacker is Grappled, and not by the target. */
    GrappledElsewhere(Edge.Disadvantage) {
        override fun exact(roll: Roll): Boolean = roll.attacker.grappledAwayFrom(roll.target)
    },

    /** A condition on the attacker hampers its attacks. */
    Hampered(Edge.Disadvantage) {
        override fun exact(roll: Roll): Boolean = roll.attacker.isHamperedInAttacks
    },

    /** The attacker is in the light that harms it, as sunlight does a creature with Sunlight Sensitivity. */
    InHarmfulLight(Edge.Disadvantage) {
        override fun exact(roll: Roll): Boolean =
            roll.state.hamperedByLight(roll.attacker, LightSensitivity.Roll.Attacks, roll.rulebook)
    },

    /** The attacker is Frightened of something it can see. */
    Frightened(Edge.Disadvantage) {
        override fun exact(roll: Roll): Boolean = roll.attacker.frightenedInSight(roll.state)
    },

    /** The attacker can't see the target's square for the light on it. The judge leaves light out. */
    TargetInTheDark(Edge.Disadvantage) {
        override fun exact(roll: Roll): Boolean = !roll.state.sees(roll.attacker, roll.state.squareOf(roll.target), roll.rulebook)

        override fun estimate(roll: Roll): Boolean = false
    },

    /** The attacker is Blinded, and its Blindsight, if any, doesn't reach the target. */
    AttackerBlinded(Edge.Disadvantage) {
        override fun exact(roll: Roll): Boolean = roll.state.blindedTo(roll.attacker, roll.target, roll.rulebook)
    },

    /** The target is Invisible to the attacker. */
    TargetInvisible(Edge.Disadvantage) {
        override fun exact(roll: Roll): Boolean = roll.state.unseenInvisible(roll.target, roll.attacker, roll.rulebook)
    },

    /** The target is Dodging. */
    Dodged(Edge.Disadvantage) {
        override fun exact(roll: Roll): Boolean = roll.target.dodging(roll.rulebook)
    },

    /** An effect gives the attacker's next attack Disadvantage, as Sap or a failed save against Vicious Mockery does. */
    Sapped(Edge.Disadvantage) {
        override fun exact(roll: Roll): Boolean = roll.attacker.nextAttackHas(Modifier.DisadvantageOnItsNextAttack)
    },
    ;

    /** Whether the rule holds for the attack roll as it is made. */
    abstract fun exact(roll: Roll): Boolean

    /** Whether the rule likely holds for the attack roll, as a judge of the fight weighs it before anyone moves. */
    open fun estimate(roll: Roll): Boolean = exact(roll)

    /** An attack roll [attacker] makes with its [action] at [target], in [state]. */
    class Roll(
        val state: DndState,
        val attacker: Actor,
        val target: Actor,
        val action: KnownAction,
        val rulebook: Rulebook,
    ) {
        /** The feet between the attacker and the target. */
        val feet: Int = state.feetBetween(attacker, target)

        /** The attacker stands within 5 feet of the target. */
        val beside: Boolean get() = feet <= BESIDE

        /**
         * The attacker stands within 5 feet of the target, or will once it steps beside it for a melee attack reaching 5
         * feet.
         */
        val likelyBeside: Boolean get() = beside || (action.attack.range.isMelee && action.attack.range.feet <= BESIDE)

        /** A ranged attack with one of [foes] beside the attacker that is not Incapacitated. */
        fun crowdedAmong(foes: List<Actor>): Boolean = !action.attack.range.isMelee &&
            foes.any { !it.isIncapacitated && state.feetBetween(it, attacker) <= BESIDE }
    }

    companion object {
        /**
         * The edge the attack roll is made with: Advantage and Disadvantage from every rule that holds, and from [plus]
         * besides, as a Luck Point spent on it gives.
         */
        fun exact(roll: Roll, plus: Edge = Edge.None): Edge = Edge.of(
            advantage = favoured(roll) || plus == Edge.Advantage,
            disadvantage = hampered(roll) || plus == Edge.Disadvantage,
        )

        /** Whether a rule gives the attack roll Advantage, whatever gives it Disadvantage. */
        fun favoured(roll: Roll): Boolean = entries.any { it.gives == Edge.Advantage && it.exact(roll) }

        /** Whether a rule gives the attack roll Disadvantage, whatever gives it Advantage. */
        fun hampered(roll: Roll): Boolean = entries.any { it.gives == Edge.Disadvantage && it.exact(roll) }

        /** The edge the attack roll likely has, as a judge of the fight weighs it before anyone moves. */
        fun estimate(roll: Roll): Edge = edgeWhere { it.estimate(roll) }

        private fun edgeWhere(holds: (EdgeRule) -> Boolean): Edge = Edge.of(
            advantage = entries.any { it.gives == Edge.Advantage && holds(it) },
            disadvantage = entries.any { it.gives == Edge.Disadvantage && holds(it) },
        )
    }
}

private const val BESIDE = 5
