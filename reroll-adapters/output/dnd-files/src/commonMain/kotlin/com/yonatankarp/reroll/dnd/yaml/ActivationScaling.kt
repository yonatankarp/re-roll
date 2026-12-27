package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Yaml
import kotlin.math.floor
import kotlin.math.min

/**
 * An [activation], as a file writes it, grown by a [step] (a spell's `upcast.perSlotLevel`, a cantrip's or a feature's
 * `perTier`) taken [times] times: a higher slot's levels above the spell's, or a cantrip's tiers. What it does not
 * change is kept as written, in its place.
 *
 * - None, or `slotOnly`: unchanged, as only what reads the slot's level grows.
 * - `durations`: every timed effect (a modifier or a condition) lasts the longest duration reached, as Bestow Curse's.
 * - `addRadius`: the area's radius grows by it each time; with no area, a reaction's reach and its range do.
 * - `addTargets`: one more dart or ray each time where it has them, else one more creature targeted.
 * - Otherwise the step grows once each time, once for each `at` reached, or once every `every` times up to `max`:
 *   `addDice` adds its dice to every amount of the same die (damage, healing, warding, what strikes back, an extra
 *   hit's or a move's damage, damage that lingers unless `initial`), `addBonus` raises a flat number (healing,
 *   Temporary Hit Points, a bonus a modifier gives, a quiver's pieces, Dispel Magic's level, at most 9), and `hitDice`
 *   rolls more Hit Point Dice. What an area does later, and what strikes in a hit's place, grow too.
 */
fun scaleActivation(activation: Yaml.Mapping, step: Yaml.Mapping, times: Double): Yaml.Mapping = when {
    times <= 0 || step.has("slotOnly") -> activation
    step.has("durations") -> lasting(activation, step, times)
    step.has("addRadius") -> widened(activation, (step["addRadius"].number ?: Double.NaN) * times)
    step.has("addTargets") -> more(activation, (step["addTargets"].number ?: Double.NaN) * times)
    else -> grown(activation, step, times)
}

// Every timed effect lasting the longest duration the slot reaches.
private fun lasting(activation: Yaml.Mapping, step: Yaml.Mapping, times: Double): Yaml.Mapping {
    val duration = step["durations"].items.lastOrNull { times >= (it["at"].number ?: Double.NaN) }?.get("duration")
    if (!duration.isSet || duration == null) return activation
    val timed = { effect: Yaml.Mapping ->
        if (effect["kind"].text in TIMED) effect.with("duration", duration) else effect
    }
    val resolution = activation["resolution"].map
    val lasting = when (resolution["kind"].text) {
        "save" -> resolution.eachChanged("onFail", timed).eachChanged("onSuccess", timed)
        "automatic" -> resolution.eachChanged("effects", timed)
        "attack" -> resolution.eachChanged("onHit", timed)
        else -> return activation
    }
    return activation.with("resolution", lasting)
}

// The effects that last for a time.
private val TIMED = setOf("modifier", "applyCondition")

// An area's radius grown by [more], or with no area, a reaction's reach and its range.
private fun widened(activation: Yaml.Mapping, more: Double): Yaml.Mapping {
    val targeting = activation["targeting"].map
    if (targeting.has("area")) {
        val area = targeting["area"].map
        val radius = Yaml.Number((area["radius"].number ?: Double.NaN) + more)
        return activation.with("targeting", targeting.with("area", area.with("radius", radius)))
    }
    val trigger = activation["trigger"]
    if (trigger !is Yaml.Mapping || !trigger.has("within") || !targeting.has("range")) return activation
    val within = Yaml.Number((trigger["within"].number ?: Double.NaN) + more)
    return activation
        .with("trigger", trigger.with("within", within))
        .with("targeting", targeting.changed("range") { range -> range.number?.let { Yaml.Number(it + more) } ?: range })
}

// [more] darts or rays where the activation has them, else [more] creatures targeted.
private fun more(activation: Yaml.Mapping, more: Double): Yaml.Mapping {
    if (activation.has("projectiles")) {
        return activation.with("projectiles", Yaml.Number((activation["projectiles"].number ?: Double.NaN) + more))
    }
    val targeting = activation["targeting"].map
    if (!targeting.has("creatures")) return activation
    return activation.with("targeting", targeting.with("creatures", Yaml.Number((targeting["creatures"].number ?: Double.NaN) + more)))
}

// The step's growth taken as many times as [times] reaches: once for each `at` reached, once every `every` up to
// `max`, else once each time.
private fun grown(activation: Yaml.Mapping, step: Yaml.Mapping, times: Double): Yaml.Mapping {
    val steps = when {
        step["at"].isSet -> step["at"].items.count { times >= (it.number ?: Double.NaN) }.toDouble()
        step["every"].isSet -> min(step["max"].number ?: times, floor(times / (step["every"].number ?: Double.NaN)))
        else -> times
    }
    if (steps <= 0) return activation
    return Growth(step, steps).of(activation)
}
