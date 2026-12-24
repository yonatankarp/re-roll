package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

// The passives that change a creature's own saving throws: Advantage with some abilities (Danger Sense), Evasion, and
// an aura that adds a bonus to its side's saves (Aura of Protection).

private const val LEAST_RADIUS = 5

/**
 * Advantage on saves of the `abilities`, never while Incapacitated where `notWhile` says so, as Danger Sense. One
 * against `conditions`, a `from`, a shape change, only while Bloodied, only `while` a condition, or `notWhile` another
 * condition is told, and so is one naming no ability.
 */
internal fun Keys.saveAdvantage(): List<Passive>? {
    val abilities = optional("abilities", Values.list(Values.oneOf(Words.abilities))).orEmpty()
    val unlessIncapacitated = optional("notWhile", Values.oneOf(mapOf("incapacitated" to true), Words.conditions.keys - "incapacitated"))
    notPlayed("conditions", "from", "shapeChange", "bloodied", "while")
    if (abilities.isEmpty()) tellWhole("saveAdvantage")
    return listOf(Passive.SaveAdvantage(abilities.toSet(), unlessIncapacitated == true)).takeIf { allPlayed }
}

/** Evasion against a Dexterity save that halves damage; one against any save, or written to lead, is told. */
internal fun Keys.evasion(): List<Passive>? {
    notPlayedWhenTrue("anySave")
    notPlayed("leading")
    return listOf(Passive.Evasion).takeIf { allPlayed }
}

/**
 * An aura that adds a bonus to the saves of its owner and each ally within its `radius` while the owner is awake (not
 * Incapacitated), `wider` from a level in one class, as Aura of Protection. Any other aura is told whole, as before;
 * a save aura only while some feature's effect or aspect is on its owner, or without one, a zone other than an area,
 * or Dim Light, is told by that key.
 */
internal fun Keys.aura(): List<Passive>? {
    if (!isSaveAura(written("area"))) {
        leaveTheRest()
        return tellWhole("aura")
    }
    required("name", Values.text)
    val feet = required("radius", Values.whole(least = LEAST_RADIUS))
    val wider = optional("wider", WIDER)
    val bonus = required("area", SAVE_AURA_AREA)
    optional("zone", Values.oneOf(mapOf("area" to Unit), setOf("darkness", "fog", "thorns", "light", "dim", "sunlight", "wall", "shade", "image", "haze")))
    notPlayed("while", "whileAspect", "without", "dim")
    return if (feet != null && bonus != null && allPlayed) listOf(Passive.SaveAura(bonus, feet, wider)) else null
}

// An area of an aura's own side, its owner included, only while it is awake, that grants one bonus to saves.
private fun isSaveAura(area: Yaml?): Boolean {
    val written = area as? Yaml.Mapping ?: return false
    val grant = (written["grants"] as? Yaml.Sequence)?.items?.singleOrNull() as? Yaml.Mapping ?: return false
    return written.entries.map { it.first }.toSet() == setOf("side", "self", "awake", "grants") &&
        written["side"] == Yaml.Text("ally") && written["self"] == Yaml.TrueOrFalse(true) &&
        written["awake"] == Yaml.TrueOrFalse(true) && grant["kind"] == Yaml.Text("bonus") && grant["to"] == Yaml.Text("saves")
}

private val SAVE_AURA_AREA: Reads<Formula> = Keys.map {
    required("side", Values.text)
    required("self", Values.trueOrFalse)
    required("awake", Values.trueOrFalse)
    required("grants", Values.list(SAVE_BONUS))?.singleOrNull()
}

private val SAVE_BONUS: Reads<Formula> = Keys.map {
    required("kind", Values.text)
    required("to", Values.text)
    val amount = required("amount", CHECK_AMOUNT)
    notPlayedWhenTrue(*KnownKeys.bonusModifierWhenTrue)
    notPlayed(*KnownKeys.bonusModifier)
    amount
}

private val WIDER: Reads<Passive.SaveAura.Wider> = Keys.map {
    val characterClass = required("class", Values.text)
    val level = required("level", Values.whole(least = 1))
    val feet = required("radius", Values.whole(least = LEAST_RADIUS))
    if (characterClass != null && level != null && feet != null) Passive.SaveAura.Wider(characterClass, level, feet) else null
}
