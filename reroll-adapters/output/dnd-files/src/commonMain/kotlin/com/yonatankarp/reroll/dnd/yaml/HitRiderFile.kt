package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

// Once the one using it hits with any attack roll (`afterHit: attack`), before the damage is rolled: for a use of one
// pool and nothing else, at the foe hit within the targeting's range and no larger than its `maxSize` where written,
// dice of damage of one type each, its Speed 10 feet less until the user's next turn starts, or Prone, as a goliath's
// Giant Ancestry. Any other cost, reach, resolution or effect is told.
internal fun Keys.riding(): UsedFeature? {
    required("trigger", ANYTHING)
    val cost = required("cost", Values.list(COST_PART))
    val reach = required("targeting", SIZED_REACH)
    val does = required("resolution", RIDES)
    notPlayed(*KnownKeys.activation.without("trigger"), "unmoved", "label")
    val pool = cost?.singleOrNull()?.pool
    if (cost != null && pool == null) notPlayed("cost")
    val foe = reach?.reach as? Feature.Activation.Reach.Foe
    if (reach != null && (foe == null || foe.seen)) notPlayed("targeting")
    val rider = if (pool != null && foe != null && does != null) Passive.HitRider(pool, does, reach.largest, foe.feet) else null
    return rider?.takeIf { allPlayed }?.let(UsedFeature::Rides)
}

// Whether a trigger is the one using it hitting with any attack roll, and nothing else.
internal fun Yaml?.isAfterAnyHit(): Boolean {
    val trigger = this as? Yaml.Mapping ?: return false
    return trigger.entries.map { it.first } == listOf(AFTER_HIT) && trigger[AFTER_HIT] == Yaml.Text("attack")
}

private const val AFTER_HIT = "afterHit"

// An automatic resolution's damage, each of dice of one type, and its effects, at least one between them; one with
// neither, and any other kind or key, is told.
private val RIDES: Reads<List<Passive.HitRider.Does>> = { value, at, found ->
    val others = (value as? Yaml.Mapping)?.entries?.map { it.first }.orEmpty() - setOf("kind", "damage", "effects")
    Keys.map {
        val automatic = writtenText("kind") == "automatic"
        required("kind", ANYTHING)
        val damage = optional("damage", Values.list(DICE_DAMAGE)).orEmpty()
        val effects = optional("effects", Values.list(RIDER_EFFECT)).orEmpty()
        others.forEach { tellAt(it, it) }
        leaveTheRest()
        val told = !automatic
        if (told) tellAt("kind", writtenText("kind") ?: "kind")
        val does = damage.map { Passive.HitRider.Does.Damage(it.dice, it.type) } + effects
        val idle = automatic && allPlayed && does.isEmpty()
        if (idle) tellWhole("nothing")
        does.takeIf { allPlayed && it.isNotEmpty() }
    }(value, at, found)
}

// One effect: Speed 10 feet less until the user's next turn starts, or Prone at once; any other is told whole.
private val RIDER_EFFECT: Reads<Passive.HitRider.Does> = { value, at, found ->
    when {
        alike(value, SLOWED) -> Passive.HitRider.Does.Slowed
        alike(value, PRONE) -> Passive.HitRider.Does.Prone
        else -> Keys.map {
            leaveTheRest()
            tellWhole(writtenText("kind") ?: "effect")
        }(value, at, found)
    }
}

private fun text(text: String): Yaml = Yaml.Text(text)

private fun yamlOf(vararg entries: Pair<String, Yaml>): Yaml = Yaml.Mapping.of(entries.toList())

private val SLOWED = yamlOf(
    "kind" to text("modifier"),
    "modifier" to yamlOf(
        "kind" to text("bonus"),
        "to" to text("speed"),
        "amount" to yamlOf("bonus" to yamlOf("base" to Yaml.Number(10.0))),
        "subtract" to Yaml.TrueOrFalse(true),
    ),
    "duration" to yamlOf("until" to text("yourNextTurnStart")),
)

private val PRONE = yamlOf("kind" to text("applyCondition"), "condition" to text("prone"), "duration" to text("instantaneous"))

// Whether two values are written alike, a map's keys in any order.
internal fun alike(written: Yaml?, expected: Yaml): Boolean = when (expected) {
    is Yaml.Mapping ->
        written is Yaml.Mapping && written.entries.size == expected.entries.size &&
            expected.entries.all { (key, value) -> alike(written[key], value) }
    is Yaml.Sequence ->
        written is Yaml.Sequence && written.items.size == expected.items.size &&
            written.items.zip(expected.items).all { (one, other) -> alike(one, other) }
    is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> written == expected
}
