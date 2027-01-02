package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/** What a spell gains for each level of a higher slot, or each time a cantrip grows, as the rules play it. */
internal sealed interface Step {
    /** The content's word for it. */
    val word: String

    /** [dice] more, for every amount of the same die, or for the damage at one place of the list alone, its [part]. */
    class AddDice(val dice: DiceExpression, val part: Int? = null) : Step {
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

/** A [step] and the place [at] which the spell or the feature writes it. */
internal class WrittenStep(val at: String, val step: Step)

// The dice a step adds: to every amount of the die, or to the damage at one place alone (`{ dice, part }`).
private val ADDED_DICE: Reads<Step.AddDice> = { value, at, found ->
    when (value) {
        is Yaml.Mapping -> Keys.map {
            val dice = required("dice", DICE)
            val part = required("part", Values.whole(least = 0))
            if (dice != null && part != null) Step.AddDice(dice, part) else null
        }(value, at, found)
        null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
            DICE(value, at, found)?.let { Step.AddDice(it) }
    }
}

/**
 * A step: dice added, targets added, a flat bonus added alone, or the range doubled. Dice or a bonus added only every so many levels, up
 * to a most, or with anything else, and every other step (a wider area, a slot alone, longer durations), are told.
 */
internal val STEP: Reads<Step> = Keys.map {
    when {
        has("addTargets") -> required("addTargets", Values.whole(least = 0))?.let(Step::AddTargets)
        has("addDice") -> {
            val dice = required("addDice", ADDED_DICE)
            val other = tells { notPlayed("every", "max", "addBonus", "at", "initial", "hitDice") }
            dice?.takeIf { !other }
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

private val WRITTEN_STEP: Reads<WrittenStep> = { value, at, found -> STEP(value, at, found)?.let { WrittenStep(at, it) } }

/** One step, or a list of several taken together. */
internal val STEPS: Reads<List<WrittenStep>> = { value, at, found ->
    when (value) {
        is Yaml.Sequence -> Values.list(WRITTEN_STEP, atLeastOne = true)(value, at, found)
        null, is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
            WRITTEN_STEP(value, at, found)?.let(::listOf)
    }
}

/** A spell's `upcast`: what each level of a higher slot adds, one step or several. */
internal val UPCAST: Reads<List<WrittenStep>> = Keys.map { required("perSlotLevel", STEPS) }

/** A cantrip's growth: what it adds at each tier, one step or several. */
internal val CANTRIP: Reads<List<WrittenStep>> = Keys.map { required("perTier", STEPS) }
