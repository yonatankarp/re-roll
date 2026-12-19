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

    /** [count] more targets. */
    class AddTargets(val count: Int) : Step {
        override val word: String get() = "addTargets"
    }
}

/**
 * A step: dice added, or targets added. Dice added only every so many levels, up to a most, or with anything else, and
 * every other step (a bonus, a wider area, a slot alone, longer durations), are told.
 */
internal val STEP: Reads<Step> = Keys.map {
    when {
        has("addTargets") -> required("addTargets", Values.whole(least = 0))?.let(Step::AddTargets)
        has("addDice") -> {
            val dice = required("addDice", DICE)
            val other = tells { notPlayed("every", "max", "addBonus", "at", "initial", "hitDice") }
            dice?.takeIf { !other }?.let(Step::AddDice)
        }
        else -> {
            notPlayed("addBonus", "every", "max", "at", "initial", "hitDice", "addRadius", "slotOnly", "durations")
            null
        }
    }
}

/** A spell's `upcast`: what each level of a higher slot adds. */
internal val UPCAST: Reads<Step> = Keys.map { required("perSlotLevel", STEP) }

/** A cantrip's growth: what it adds at each tier. */
internal val CANTRIP: Reads<Step> = Keys.map { required("perTier", STEP) }
