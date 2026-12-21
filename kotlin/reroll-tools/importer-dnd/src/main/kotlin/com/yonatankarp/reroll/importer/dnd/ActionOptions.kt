package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.value.numberText

/** One option of several an entry lists: its name and its text. */
class EntryOption(val name: String, val text: String)

private val bullet = JsRegex("""\s*•\s*""")
private val namedOption = JsRegex("""^([^.]{1,60})\.\s+(.*)$""", "s")

/** "• Charming. The target … • Frightening. …": each entry folded under its parent, by its name. */
fun optionsOf(list: String): List<EntryOption> = bullet.split(list).mapNotNull { item ->
    namedOption.find(item.orEmpty())?.let { EntryOption(it.groupValues[1], it.groupValues[2].trimmed()) }
}

private val rolledType = JsRegex("""\(roll 1d\d+ to determine damage type: ([^)]+)\)""")
private val typeChoice = JsRegex("""\d+\s*[—–-]\s*(\w+)""", "g")
private val typeRoll = JsRegex("""(\)) damage\s*\(roll [^)]*\)""")
private val numberedOption = JsRegex("""\s(?:\d:|•) ([A-Z][^.:]{1,40})\.\s""")
private val dieRoll = JsRegex("""\broll 1d\d+\b""")
private val withinFeet = JsRegex("""\bwithin (\d+) feet\b""")
private val untargetedSave = JsRegex("""Saving Throw: DC \d+\.\s""")
private val saveHead = JsRegex("""(Saving Throw: DC \d+)\.\s""")
private val bloodiedTwice = JsRegex("""\bWhile Bloodied, [^.]+ manifests two\b""")

/**
 * A roll for one of several effects, "(roll 1d4 to determine damage type: 1—Acid; 2—Fire; …)" in a save or "roll 1d4"
 * before numbered options "1: Insect Hive. …": the entry picks one at random at its target, each option an action of
 * its own taken only so; null with fewer than two options read.
 */
internal fun rolledOptions(
    name: String,
    text: String,
    cost: Value.Sequence,
    limits: List<Pair<String, Value>>,
    readers: Readers,
): OneOff? {
    val typed = rolledType.find(text)
    val notes = mutableListOf<String>()
    val options = mutableListOf<EntryOption>()
    var parentText = text
    if (typed != null && typed.groupValues[1].isNotEmpty()) {
        val types = typeChoice.findAll(typed.groupValues[1]).mapNotNull { m -> m.groups[1].takeIf { damageTypeOf(it) != null } }
        for (type in types) options += EntryOption("$name ($type)", typeRoll.replace(text, "$1 $type damage"))
    } else {
        // "1: Insect Hive. …" as printed in a line, or "• Insect Hive. …" from a list under the entry.
        val parts = numberedOption.split(text).map { it.orEmpty() }
        if (parts.size < 5 || !dieRoll.test(parts[0])) return null
        parentText = parts[0]
        var at = 1
        while (at + 1 < parts.size) {
            options += EntryOption(parts[at], parts[at + 1])
            at += 2
        }
    }
    if (options.size < 2) return null
    // The parent's own target, or else the options' widest range.
    val reach = withinFeet.find(parentText)?.groups?.get(1)?.toDouble() ?: 0.0
    val rolled = mutableListOf<Value.Mapping>()
    for (option in options) {
        val left = mutableListOf<String>()
        // An option with no target of its own takes the parent's.
        val withTarget = if (untargetedSave.test(option.text) && reach != 0.0) {
            saveHead.replace(option.text, "$1, one creature it can see within ${numberText(reach)} feet. ")
        } else {
            option.text
        }
        val parsed = readers.save.read(withTarget, left) ?: readers.attack.read(withTarget, left)
        if (parsed == null) {
            notes += "partial: $name: left out ${option.name}"
            continue
        }
        left.distinct().forEach { notes += "partial: ${option.name}: left out $it" }
        rolled += mapping(
            "name" to option.name.text,
            "rolled" to true.flag,
            "activation" to mapping("cost" to sequence(), "targeting" to parsed.targeting, "resolution" to parsed.resolution),
        )
    }
    if (rolled.size < 2) return null
    val widest = (listOf(reach) + rolled.map { item -> ((item["activation"] as? Value.Mapping)?.get("targeting") as? Value.Mapping)?.numberAt("range") ?: 5.0 }).max()
    if (bloodiedTwice.test(parentText)) notes += "partial: $name: left out a second roll while Bloodied"
    val parent = Value.Mapping(
        listOf("name" to name.text) + limits + listOf(
            "activation" to mapping(
                "cost" to cost,
                "targeting" to mapping("creatures" to 1.number, "range" to widest.number, "side" to "enemy".text),
                "resolution" to automaticOf(
                    listOf(
                        mapping(
                            "kind" to "randomAction".text,
                            "of" to Value.Sequence(rolled.map { it["name"] ?: Value.Null }),
                            "times" to 1.number,
                        ),
                    ),
                ),
            ),
        ),
    )
    return OneOff(listOf(parent) + rolled, emptyList(), notes)
}

private val chosenFailure = JsRegex(
    """^(.*?\bFailure:\s*)(?:The target is subjected to [^.:]+:|(.*?)While [^.]+?, the target suffers one of the following effects \([^)]*\)\.(.*?):)\s*(•.+)$""",
    "s",
)
private val repeatsSave = JsRegex("""\brepeats the save\b""")

/**
 * A save whose failure is one of the monster's choice of effects, listed after it as "Name. effect" entries: each an
 * action of its own with the same save, sharing one recharge or use; null with fewer than two options or none read.
 */
internal fun chosenOptions(
    name: String,
    text: String,
    cost: Value.Sequence,
    limits: List<Pair<String, Value>>,
    readers: Readers,
): OneOff? {
    val split = chosenFailure.find(text) ?: return null
    val save = split.groupValues[1]
    val before = split.groupValues[2]
    val after = split.groupValues[3]
    val options = optionsOf(split.groupValues[4])
    if (options.size < 2) return null
    val notes = mutableListOf<String>()
    val actions = mutableListOf<Value>()
    options.forEachIndexed { index, option ->
        val left = mutableListOf<String>()
        val parsed = readers.save.read("$save$before${option.text}$after", left)
        if (parsed == null) {
            notes += "partial: $name: left out ${option.name}"
            return@forEachIndexed
        }
        left.distinct().forEach { notes += "partial: ${option.name}: left out $it" }
        // An effect that comes with a condition the target repeats saves against ends with it.
        val resolution = if (repeatsSave.test(after) && parsed.resolution.kind == "save") {
            parsed.resolution.with(
                "onFail" to Value.Sequence(
                    parsed.resolution.itemsAt("onFail").map { effect ->
                        if (effect.kind == "modifier" && effect is Value.Mapping) effect.with("repeatSave" to true.flag) else effect
                    },
                ),
            )
        } else {
            parsed.resolution
        }
        // Options share one recharge, which only the first rolls for.
        val shared = if (index == 0) limits else limits.filter { it.first == "perDay" }
        actions += Value.Mapping(
            listOf("name" to "$name (${option.name})".text) + shared +
                listOf("activation" to mapping("cost" to cost, "targeting" to parsed.targeting, "resolution" to resolution)),
        )
    }
    return if (actions.isNotEmpty()) OneOff(actions, emptyList(), notes) else null
}
