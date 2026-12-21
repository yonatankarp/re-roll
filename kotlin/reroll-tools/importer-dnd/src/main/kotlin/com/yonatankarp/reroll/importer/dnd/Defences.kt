package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.dnd.yaml.DndWords
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// A stat block's resistances, immunities and vulnerabilities, and a Parry-shaped reaction that guards against a hit.

private val defenceLine = JsRegex("""^(Damage |Condition )?(Resistances?|Immunities|Vulnerabilities)\s+(.+)$""")
private val letters = JsRegex("[a-z]+", "g")
private val nonmagical = JsRegex("""\bnonmagical\b|\baren[’']t magical\b|\bnot magical\b""", "i")
private val PHYSICAL_DAMAGE = setOf("bludgeoning", "piercing", "slashing")

private fun wordsOf(text: String): List<String> = letters.findAll(text.lowercase()).map { it.value }.distinct().toList()

/**
 * "Resistances Cold, Fire", "Immunities Poison; Poisoned", or an older "Damage Immunities poison" and "Condition
 * Immunities poisoned", as passives; a physical type named after a semicolon that says nonmagical holds only against
 * nonmagical attacks.
 */
internal fun defencesOf(lines: List<String>): List<Value> {
    val passives = mutableListOf<Value>()
    for (line in lines) {
        val match = defenceLine.find(line) ?: continue
        val prefix = match.groups[1]
        val label = match.groupValues[2]
        val list = match.groupValues[3]
        val words = wordsOf(list)
        if (prefix != "Condition ") {
            val kind = when {
                label.startsWith("Resist") -> "resistance"
                label == "Immunities" -> "immunity"
                else -> "vulnerability"
            }
            val nonmagicalWords = list.split(";").filter { kind != "vulnerability" && nonmagical.test(it) }.flatMap(::wordsOf).toSet()
            for (damage in DndWords.damageTypes) {
                if (damage !in words) continue
                val isNonmagical = damage in PHYSICAL_DAMAGE && damage in nonmagicalWords
                passives += mapping(
                    "kind" to "modifier".text,
                    "modifier" to mapping("kind" to kind.text, "damage" to damage.text, ("nonmagical" to true.flag).takeIf { isNonmagical }),
                )
            }
        }
        if (label != "Immunities") continue
        for (word in words) conditionOf(word)?.let { passives += mapping("kind" to "conditionImmunity".text, "condition" to it.text) }
        // Exhaustion is no condition the content lists, so its immunity is a passive of its own.
        if ("exhaustion" in words) passives += mapping("kind" to "noExhaustion".text)
    }
    return passives
}

/** A guard against a hit: whether only a melee hit sets it off, what it does, and what of the text it leaves out. */
internal class Guard(val melee: Boolean, val effect: Value.Mapping, val left: String?)

private val guardTrigger = JsRegex("""^Trigger: [^.:]*? is hit by an? (melee )?attack roll(?: while holding a weapon)?[.:]\s*Response: (.*)$""", "s")
private val addsToAc = JsRegex(
    """^[^.]*? adds (\d+) to (?:its|his|her|their) AC against (?:that attack|melee attack rolls \(including the triggering attack\)[^.]*), (?:possibly|potentially) causing (?:it|the attacks) to miss\.\s*(.*)$""",
    "s",
)
private val halvesDamage = JsRegex("""^[^.]*? halves the damage(?: \(round down\))? (?:it|he|she|they) takes? from that attack\.?$""")
private val olderAddsToAc = JsRegex(
    """^[^.]*? adds (\d+) to (?:its|his|her|their) AC against one (melee )?attack that would hit (?:it|him|her|them)\.(?:\s+To do so, [^.]*? must see the attacker(?: and be wielding a melee weapon)?\.)?$""",
)
private val olderHalves = JsRegex(
    """^[^.]*? halves the damage that (?:it|he|she|they) takes? from (?:an|a) (melee )?attack that hits (?:it|him|her|them)\.(?:\s+[^.]*? must be able to see the attacker\.)?$""",
)

private fun acAgainstHit(bonus: String) = mapping("kind" to "acAgainstHit".text, "bonus" to jsNumber(bonus).number)

private fun halving() = mapping("kind" to "reduceDamage".text, "halve" to true.flag)

/**
 * "Trigger: … is hit by a melee attack roll while holding a weapon. Response: … adds 2 to its AC against that attack",
 * or "… halves the damage it takes from that attack"; a monster is taken to hold its weapons. Null for any other.
 */
internal fun guardOf(text: String): Guard? {
    val trigger = guardTrigger.find(text.trimmed()) ?: return olderGuardOf(text.trimmed())
    val melee = !trigger.groups[1].isNullOrEmpty()
    val response = trigger.groupValues[2]
    val ac = addsToAc.find(response)
    if (ac != null) {
        val left = when {
            "until the start of" in response -> "the bonus lasting until its next turn"
            ac.groupValues[2].isNotEmpty() -> "an attack on a miss"
            else -> null
        }
        return Guard(melee, acAgainstHit(ac.groupValues[1]), left)
    }
    return if (halvesDamage.test(response.trimmed())) Guard(melee, halving(), null) else null
}

// Older books: "adds 3 to its AC against one melee attack that would hit it. To do so, … must see the attacker …",
// or "halves the damage that it takes from an attack that hits it"; the attacker is taken to be seen.
private fun olderGuardOf(text: String): Guard? {
    olderAddsToAc.find(text)?.let { return Guard(!it.groups[2].isNullOrEmpty(), acAgainstHit(it.groupValues[1]), null) }
    return olderHalves.find(text)?.let { Guard(!it.groups[1].isNullOrEmpty(), halving(), null) }
}
