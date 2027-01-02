package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/** What a spell gains for each level of a higher slot, or each time a cantrip grows, as the rules play it. */
internal sealed interface Step {
    /** The content's word for it. */
    val word: String

    /** [dice] more. */
    class AddDice(val dice: DiceExpression) : Step {
        override val word: String get() = "addDice"
    }

    /** [dice] more of the damage dealt at once, and none of what it deals later, as Vitriolic Sphere's. */
    class AddInitialDice(val dice: DiceExpression) : Step {
        override val word: String get() = "addDice"
    }

    /** [count] more targets. */
    class AddTargets(val count: Int) : Step {
        override val word: String get() = "addTargets"
    }

    /** [bonus] more of a flat number, as Aid's Hit Points. */
    class AddBonus(val bonus: Int) : Step {
        override val word: String get() = "addBonus"
    }

    /** Its range doubled, as Spare the Dying's. */
    data object DoubleRange : Step {
        override val word: String get() = "doubleRange"
    }
}

/**
 * A step: dice added (to the first damage alone where it is `initial`), targets added, a flat bonus added alone, or the range doubled. Dice or a bonus added only every so many levels, up
 * to a most, or with anything else, and every other step (a wider area, a slot alone, longer durations), are told.
 */
internal val STEP: Reads<Step> = Keys.map {
    when {
        has("addTargets") -> required("addTargets", Values.whole(least = 0))?.let(Step::AddTargets)
        has("addDice") -> {
            val dice = required("addDice", DICE)
            var initial = false
            val other = tells {
                initial = optional("initial", Values.trueOrFalse.toldIfMisread()) == true
                notPlayed("every", "max", "addBonus", "at", "hitDice")
            }
            dice?.takeIf { !other }?.let { if (initial) Step.AddInitialDice(it) else Step.AddDice(it) }
        }
        has("doubleRange") -> {
            val doubles = required("doubleRange", Values.trueOrFalse)
            val other = tells { notPlayed("every", "max", "at", "initial", "hitDice") }
            when {
                doubles == null || other -> null
                doubles -> Step.DoubleRange
                else -> tellAt("doubleRange", "doubleRange")
            }
        }
        has("addBonus") -> {
            val bonus = required("addBonus", Values.whole(least = 1))
            val other = tells { notPlayed("every", "max", "at", "initial", "hitDice") }
            bonus?.takeIf { !other }?.let(Step::AddBonus)
        }
        else -> {
            notPlayed("every", "max", "at", "initial", "hitDice", "addRadius", "slotOnly", "durations")
            null
        }
    }
}

/** A spell's `upcast`: what each level of a higher slot adds. */
internal val UPCAST: Reads<Step> = Keys.map { required("perSlotLevel", STEP) }

/** A cantrip's growth: what it adds at each tier. */
internal val CANTRIP: Reads<Step> = Keys.map { required("perTier", STEP) }
