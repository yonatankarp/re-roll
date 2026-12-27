package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.environment.Environment
import com.yonatankarp.reroll.dnd.environment.Exposure
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * An environmental effect read from its file: the saves its exposure asks. Its name, source, page, rules text and how
 * much of it the rules play are checked and not kept. The check made against it, its weather, its passives and the
 * creature types they spare, what it does in a fight and to a rest, its tables, and the ice that breaks under the
 * party are told: the rules do not play them yet.
 */
internal fun readEnvironmentalEffect(item: Yaml): Decoded<EnvironmentalEffectEntry> = Keys.entry(item) {
    val (id, replaces, library) = base()
    val name = required("name", Values.words)
    val source = required("source", Values.words)
    optional("page", Values.whole(least = 1))
    val text = required("text", Values.text)
    optional("automation", Values.oneOf(GLOSSARY_AUTOMATION))
    val exposure = optional("exposure", EXPOSURE)
    val wellWritten = exposure != null || !has("exposure")
    notPlayed("check", "weather", "passives", "except", "fight", "rest", "breaks", "tables")
    if (id != null && name != null && source != null && text != null && wellWritten) {
        EnvironmentalEffectEntry(id, replaces, library, Environment(exposure))
    } else {
        null
    }
}

private val EVERY = mapOf("hour" to Exposure.Every.Hour, "minute" to Exposure.Every.Minute)

/**
 * The saves time spent exposed asks: each hour unless it says each minute, of its ability against its DC, rising by
 * its step, for as many periods as the Constitution score passes first where it says so, skipped by Resistance or
 * Immunity to the damage it names, and up to its most Exhaustion. What a Swim Speed, armour and drinkable water do to
 * it are told.
 */
private val EXPOSURE: Reads<Exposure> = Keys.map {
    val every = optional("every", Values.oneOf(EVERY)) ?: Exposure.Every.Hour.takeUnless { has("every") }
    val ability = required("ability", Values.oneOf(Words.abilities))
    val dc = required("dc", difficulty)
    val step = optional("dcStep", Values.whole(least = 1)) ?: 0.takeUnless { has("dcStep") }
    val grace = when (optional("graceCon", Values.trueOrFalse)) {
        true -> true
        false -> refuse("graceCon", Problem.InvalidInput)
        null -> false.takeUnless { has("graceCon") }
    }
    val resisted = optional("resist", Values.oneOf(Words.damageTypes))
    val most = optional("maxExhaustion", Values.whole(least = 1, most = Exposure.MOST_EXHAUSTION))
        ?: Exposure.MOST_EXHAUSTION.takeUnless { has("maxExhaustion") }
    notPlayed("swimSpeed", "armor", "water")
    if (every != null && ability != null && dc != null && step != null && grace != null && most != null &&
        (resisted != null || !has("resist"))
    ) {
        Exposure(every, ability, dc, step, grace, resisted, most)
    } else {
        null
    }
}
