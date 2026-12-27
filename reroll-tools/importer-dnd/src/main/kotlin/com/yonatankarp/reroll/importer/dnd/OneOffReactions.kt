package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.page.JsRegex

// Reactions no general reader takes: hit points regained when a spell is cast near it, and one that waits for a
// shape-shift nothing a party fields makes.

private val shapeShiftTrigger = JsRegex("""^Trigger: A creature [^.]+ shape-shifts\.""")
private val spellAllergy = JsRegex("""^Trigger: A creature within (\d+) feet of [^.]+ casts a spell\. Response: [^.]+ regains (\d+) Hit Points\b(.*)$""", "s")
private val usesPerDay = JsRegex("""(\d+)/Day\b""")

/** The one-of-a-kind reaction [label] names, read from [text]; null where none of its wording is known. */
fun oneOffReaction(label: String, text: String): OneOff? {
    val name = nameOfLabel(label)
    if (shapeShiftTrigger.test(text)) return OneOff(emptyList(), emptyList(), listOf("no combat use: $label"))
    val allergy = spellAllergy.find(text) ?: return null
    val perDay = usesPerDay.find(label)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() }
    val action = mapping(
        "name" to name.text,
        perDay?.let { "perDay" to it.toDouble().number },
        "activation" to mapping(
            "cost" to sequence("reaction".text, *listOfNotNull(perDay?.let { mapping("resource" to "day:${slugOf(name)}".text) }).toTypedArray()),
            "trigger" to mapping("spellCast" to true.flag),
            "targeting" to mapping("creatures" to 1.number, "range" to allergy.groupValues[1].toDouble().number, "side" to "enemy".text),
            "resolution" to automaticOf(listOf(mapping("kind" to "heal".text, "amount" to flat(allergy.groupValues[2].toDouble())))),
        ),
    )
    val notes = if (allergy.groupValues[3].trimmed().isNotEmpty()) listOf("partial: $name: left out what follows it") else emptyList()
    return OneOff(listOf(action), emptyList(), notes)
}
