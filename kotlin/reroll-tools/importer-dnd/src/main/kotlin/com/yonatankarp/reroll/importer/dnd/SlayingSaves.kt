package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

/** A save read in full: at whom, its resolution, and each part of its text left out. */
internal class ReadSave(val targeting: Value, val resolution: Value.Mapping, val left: List<String>)

private val stealsBody = JsRegex(
    """^(\w+) Saving Throw: DC (\d+), one (\w+) or (\w+) creature within (\d+) feet that has the (\w+) condition, is an? (\w+) or (\w+), and has (\d+) Hit Points or fewer\. Failure: [^.]+ possesses the target\b""",
)
private val consumesLife = JsRegex(
    """^(\w+) Saving Throw: DC (\d+), one living creature [^.]*?within (\d+) feet that has 0 Hit Points\. Failure: The target dies, and [^.]+ regains\b""",
)

private fun killingSave(ability: String, dc: String, hpAtMost: Double): Value.Mapping = mapping(
    "kind" to "save".text,
    "ability" to ability.text,
    "dc" to mapping("base" to dc.toDouble().number, "add" to sequence()),
    "damage" to sequence(),
    "onSuccessDamage" to "none".text,
    "onFail" to sequence(mapping("kind" to "slay".text, "hpAtMost" to hpAtMost.number)),
    "onSuccess" to sequence(),
)

/** A save whose failure kills, taking over the body or feeding on a life; null where the text is none. */
internal fun slayingSave(text: String): ReadSave? {
    val steal = stealsBody.find(text)
    val stealAbility = steal?.groups?.get(1)?.let { abilityByName[it] }
    val stealCondition = conditionOf(steal?.groups?.get(6))
    if (steal != null && stealAbility != null && stealCondition != null) {
        return ReadSave(
            mapping(
                "creatures" to 1.number,
                "range" to steal.groupValues[5].toDouble().number,
                "side" to "enemy".text,
                "maxSize" to steal.groupValues[4].lowercase().text,
                "targetConditions" to sequence(stealCondition.text),
                "creatureTypes" to sequence(steal.groupValues[7].lowercase().text, steal.groupValues[8].lowercase().text),
            ),
            killingSave(stealAbility, steal.groupValues[2], steal.groupValues[9].toDouble()),
            listOf("taking over the body it kills"),
        )
    }
    val consume = consumesLife.find(text)
    val consumeAbility = consume?.groups?.get(1)?.let { abilityByName[it] }
    if (consume != null && consumeAbility != null) {
        return ReadSave(
            mapping("creatures" to 1.number, "range" to consume.groupValues[3].toDouble().number, "side" to "enemy".text, "downed" to true.flag),
            killingSave(consumeAbility, consume.groupValues[2], 1.0),
            listOf("its healing"),
        )
    }
    return null
}
