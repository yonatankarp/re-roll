package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

private val RECHARGED_ON = mapOf("shortRest" to Rest.Short, "longRest" to Rest.Long)

/**
 * The uses a feature counts, read from its one resource: the pool named by its `id`, the most it holds, and what each
 * rest gives back, one use or all. Uses whose dice are rolled, that start part spent, or that come back otherwise, are
 * left out whole, and each piece told.
 */
internal val USES: Reads<Feature.Uses> = Keys.map {
    val pool = required("id", POOL)
    val most = required("max", FORMULA)
    notPlayed("rolled", "startsWith")
    val recharges = required("recharge", Values.list(RECHARGE))
    val rests = recharges?.map { it.first }
    if (rests != null && rests.distinct().size != rests.size) notPlayed("recharge")
    if (pool != null && most != null && recharges != null && allPlayed) Feature.Uses(pool, most, recharges.toMap()) else null
}

private val RECHARGE: Reads<Pair<Rest, Feature.Uses.Recharge>> = Keys.map {
    val rest = required("on", Values.oneOf(RECHARGED_ON, setOf("turnStart", "dawn", "initiative")))
    val amount = required("amount", RECHARGED)
    notPlayed("rollAtLeast", "upTo", "uses", "heal", "roll", "every", "everyDie")
    if (rest != null && amount != null && allPlayed) rest to amount else null
}

// How many come back: one, or all; any other number, or a number worked out, is told.
private val RECHARGED: Reads<Feature.Uses.Recharge> = { value, at, found ->
    when (value) {
        is Yaml.Number -> Values.whole()(value, at, found)?.let { count ->
            Feature.Uses.Recharge.One.takeIf { count == 1 } ?: null.also { found.notPlayed += NotPlayedYet(at, "amount") }
        }
        is Yaml.Mapping -> Values.checked(FORMULA)(value, at, found)?.let { null.also { found.notPlayed += NotPlayedYet(at, "amount") } }
        null, is Yaml.Sequence, is Yaml.Text, is Yaml.TrueOrFalse, Yaml.Nothing ->
            Values.oneOf(mapOf("all" to Feature.Uses.Recharge.All))(value, at, found)
    }
}
