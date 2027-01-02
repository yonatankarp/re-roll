package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/** A step a feature takes at some of its bearer's levels, where it is [written], and the [growth] it gives dice. */
internal class LevelStep(val written: WrittenStep, at: List<Level>, characterClass: ContentId?) {
    /** Null for a step that adds no dice, or that names the one damage it adds them to: it is told, as no srd52 feature writes one. */
    val growth: Amount.Growth? =
        (written.step as? Step.AddDice)?.takeIf { it.part == null }?.let { Amount.Growth(it.dice, at, characterClass) }
}

/** The character levels a feature's `perTier` is taken at, as a cantrip grows: 5, 11 and 17. */
private val TIERS = listOf(5, 11, 17).map(Level::of)

/** A feature's `perTier`: a step, or several, taken at each of the character's tiers. */
internal val PER_TIER: Reads<List<LevelStep>> = { value, at, found ->
    STEPS(value, at, found)?.map { LevelStep(it, TIERS, characterClass = null) }
}

/** A feature's `classTiers`: a step, or several, taken `at` each of some levels of a `class`, as Land's Aid at 10 and 14. */
internal val CLASS_TIERS: Reads<List<LevelStep>> = Keys.map {
    val characterClass = required("class", Values.contentId)
    val at = required("at", Values.list(CLASS_LEVEL, atLeastOne = true))
    val steps = required("step", STEPS)
    when {
        characterClass == null || at == null -> null
        at.distinct().size < at.size -> refuse("at", Problem.InvalidInput)
        else -> steps?.map { LevelStep(it, at, characterClass) }
    }
}

private val CLASS_LEVEL: Reads<Level> = { value, at, found -> Values.whole(least = 1, most = 20)(value, at, found)?.let(Level::of) }

/**
 * The feature's [activations] with their dice grown by its `perTier` and `classTiers`: each step adds its dice to every
 * amount of the same die, the healing and the damage alike. A step no dice take is told at its place. Where none of
 * them heals or deals damage, as when the rules play none of the feature's activations, the two are told whole.
 * shortcut: the damage of one of its [strikesBack] stays as written, so dice it would take are told too, whatever else
 * takes them (weaker); upgrade when what strikes back deals an amount, worked out from its bearer.
 * shortcut: the dice of its other passives, as a sneak attack's, stay as written and nothing tells it (weaker); upgrade
 * when a feature writes such dice beside a step.
 */
internal fun Keys.grownWithLevels(activations: List<Feature.Activation>, strikesBack: List<Passive.StrikeBack>): List<Feature.Activation> {
    if (activations.none { used -> used.effect.changed { it } != null }) return activations.also { notPlayed("perTier", "classTiers") }
    val steps = optional("perTier", PER_TIER).orEmpty() + optional("classTiers", CLASS_TIERS).orEmpty()
    return steps.fold(activations) { before, step ->
        val grown = before.map { used -> step.growth?.let(used::grownBy) }
        val left = step.growth?.let { growth -> strikesBack.any { (it.does as? Passive.StrikeBack.Does.Damage)?.dice?.die == growth.dice.die } } == true
        if (left || grown.all { it == null }) tellAt(step.written.at, step.written.step.word)
        before.zip(grown) { used, more -> more ?: used }
    }
}

// The activation with the amount it heals or deals grown, or null where it has none of the growth's die.
private fun Feature.Activation.grownBy(growth: Amount.Growth): Feature.Activation? =
    effect.changed { it.growing(growth) }?.let { Feature.Activation(cost, spends, it, label, reaches, magic, insteadOf) }

// The effect with its amount as [change] makes it, or null where it gives no amount or [change] makes none of it.
private fun Feature.Activation.Effect.changed(change: (Amount) -> Amount?): Feature.Activation.Effect? = when (this) {
    is Feature.Activation.Effect.Heal -> change(amount)?.let(Feature.Activation.Effect::Heal)
    is Feature.Activation.Effect.SharedHeal -> change(amount)?.let(Feature.Activation.Effect::SharedHeal)
    is Feature.Activation.Effect.SaveDamage -> change(damage.amount)?.let {
        Feature.Activation.Effect.SaveDamage(ability, damage.dealing(it))
    }
    Feature.Activation.Effect.UnarmedStrike, is Feature.Activation.Effect.PoolHeal, is Feature.Activation.Effect.EndConditions,
    is Feature.Activation.Effect.Tactics, is Feature.Activation.Effect.Regain, Feature.Activation.Effect.ExtraAction,
    Feature.Activation.Effect.SteadyAim, is Feature.Activation.Effect.Lasting,
    -> null
}
