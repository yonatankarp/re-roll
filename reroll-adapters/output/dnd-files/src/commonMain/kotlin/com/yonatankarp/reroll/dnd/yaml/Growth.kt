package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Yaml
import kotlin.math.floor
import kotlin.math.min

/** A step's dice, flat bonus and Hit Point Dice added [steps] times to all an activation does. */
internal class Growth(private val step: Yaml.Mapping, private val steps: Double) {
    private val addDice = step["addDice"].takeIf { it.isSet }.text
    private val addBonus = step["addBonus"].takeIf { it.isSet }.number
    private val hitDice = step["hitDice"].takeIf { it.isSet }.number

    /** The [activation] with its resolution, what its areas do later, and what strikes in a hit's place grown. */
    fun of(activation: Yaml.Mapping): Yaml.Mapping {
        var grown = activation
        if (activation["areas"].isSet) grown = grown.eachChanged("areas", ::later)
        val trigger = activation["trigger"]
        if (trigger["replacesHit"].isSet) grown = grown.with("trigger", trigger.map.changed("replacesHit", ::damage))
        grown = grown.with("resolution", resolution(activation["resolution"].map))
        val area = activation["area"]
        if (area["resolution"].isSet || area["holding"].isSet) grown = grown.with("area", later(area.map))
        return grown
    }

    // What an area does later, on a turn or to who holds it.
    private fun later(area: Yaml.Mapping): Yaml.Mapping {
        var grown = area
        if (area["resolution"].isSet) grown = grown.with("resolution", resolution(area["resolution"].map))
        if (area["holding"].isSet) grown = grown.with("holding", resolution(area["holding"].map))
        return grown
    }

    private fun resolution(resolution: Yaml.Mapping): Yaml.Mapping = when (resolution["kind"].text) {
        "automatic" -> burst(resolution.changed("damage", ::damage).changed("effects", ::effects))
        "attack" -> burst(resolution.changed("damage", ::damage).changed("onHit", ::effects).changed("onMiss", ::effects))
        "save" -> {
            val grown = resolution.changed("damage", ::damage).changed("onFail", ::effects).changed("onSuccess", ::effects)
            if (resolution["chosen"].isSet) grown.changed("chosen", ::effects) else grown
        }
        else -> resolution
    }

    private fun burst(resolution: Yaml.Mapping): Yaml.Mapping =
        if (resolution["burst"].isSet) resolution.with("burst", resolution["burst"].map.changed("damage", ::damage)) else resolution

    // Each damage's dice grown.
    private fun damage(list: Yaml): Yaml = Yaml.Sequence.of(list.items.map(::damageItem))

    private fun damageItem(item: Yaml): Yaml.Mapping = item.map.with("amount", dice(item["amount"].map))

    // Damage with its dice and its flat bonus grown.
    private fun moreDamage(list: Yaml): Yaml =
        Yaml.Sequence.of(list.items.map { item -> item.map.with("amount", more(item["amount"].map)) })

    private fun dice(amount: Yaml.Mapping): Yaml.Mapping = addDice?.let { amount.withDice(it, steps) } ?: amount

    // An amount with its dice grown, and its flat bonus raised by the step's.
    private fun more(amount: Yaml.Mapping): Yaml.Mapping {
        val grown = dice(amount)
        val add = addBonus ?: return grown
        val bonus = grown["bonus"].map
        return grown.with(
            "bonus",
            bonus.with("base", Yaml.Number((bonus["base"].number ?: 0.0) + add * steps))
                .with("add", bonus["add"] ?: Yaml.Sequence.of(emptyList())),
        )
    }

    private fun effects(list: Yaml): Yaml = Yaml.Sequence.of(list.items.map { effect(it.map) })

    private fun effect(effect: Yaml.Mapping): Yaml.Mapping = when (effect["kind"].text) {
        "heal", "tempHp", "transference" -> effect.with("amount", more(effect["amount"].map))
        "reduceDamage" -> if (effect["amount"].isSet) effect.with("amount", more(effect["amount"].map)) else effect
        "hitDieHeal" -> hitDice?.let { effect.with("dice", Yaml.Number((effect["dice"].number ?: 1.0) + it * steps)) } ?: effect
        "dispel" -> addBonus?.let { effect.with("maxLevel", Yaml.Number(min(9.0, (effect["maxLevel"].number ?: Double.NaN) + it * steps))) }
            ?: effect
        "modifier" -> modifier(effect["modifier"].map)?.let { effect.with("modifier", it) } ?: effect
        else -> effect
    }

    // A modifier grown, or null where it does not grow.
    private fun modifier(modifier: Yaml.Mapping): Yaml.Mapping? = when (modifier["kind"].text) {
        "hitDamage" -> {
            val hit = modifier.with("damage", damageItem(modifier["damage"].map))
            val add = addBonus
            if (add != null && modifier.has("uses")) hit.with("uses", Yaml.Number((modifier["uses"].number ?: Double.NaN) + add * steps)) else hit
        }
        "moveDamage" -> modifier.changed("damage", ::damage)
        "bonus" -> addBonus?.takeIf { !modifier["amount"].map.has("dice") }?.let { add ->
            val amount = modifier["amount"].map
            val bonus = amount["bonus"]
            val raised = Yaml.Mapping.of(
                listOf(
                    "base" to Yaml.Number((bonus["base"].number ?: 0.0) + add * steps),
                    "add" to (bonus["add"] ?: Yaml.Sequence.of(emptyList())),
                ),
            )
            modifier.with("amount", amount.with("bonus", raised))
        }
        "damageBonus" -> addBonus?.let { modifier.with("amount", more(modifier["amount"].map)) }
        "retaliate" -> modifier.changed("damage", ::moreDamage)
        "lingeringDamage" -> if (step["initial"].isSet) null else modifier.changed("damage", ::damage)
        else -> null
    }
}

/**
 * This amount with [add]'s dice count added [times] times where its dice are of the same die, which covers both
 * damage types of one die and leaves another die's damage alone.
 */
private fun Yaml.Mapping.withDice(add: String, times: Double): Yaml.Mapping {
    val adding = add.split("d")
    val written = this["dice"].text.orEmpty().split("d")
    val sides = written.getOrNull(1)
    if (sides != adding.getOrNull(1)) return this
    val count = countOf(written[0]) + countOf(adding[0]) * times
    return with("dice", Yaml.Text("${countText(count)}d${sides.orEmpty()}"))
}

// A dice count as written, none read as 0.
// shortcut: Kotlin's number parsing takes a few forms a count is never written in ("1f", no hex), fine for dice text.
private fun countOf(text: String): Double = text.trim().let { if (it.isEmpty()) 0.0 else it.toDoubleOrNull() ?: Double.NaN }

// A count as dice text writes it: a whole number with no decimals.
private fun countText(count: Double): String =
    if (count.isFinite() && count == floor(count)) count.toLong().toString() else count.toString()
