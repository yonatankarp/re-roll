package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// A stat block's own shapes, read from its plain-text lines: the Shape-Shift entry names them, "(Wolf or Hybrid Form
// Only)" labels gate actions and traits, and the Speed line and the entry give each shape's Speed.

private val SIZES = listOf("tiny", "small", "medium", "large", "huge", "gargantuan")
private val sizeWord = JsRegex("""\b(Tiny|Small|Medium|Large|Huge|Gargantuan)\b""", "gi")
private val MODES = listOf("fly", "swim", "climb", "burrow")
private val outerSpaces = JsRegex("""^\s+|\s+$""", "g")

private fun nameOf(text: String): String = outerSpaces.replace(text, "").lowercase()

private val formsLabel = JsRegex("""\(([^();]+?) Forms? Only\b""", "i")
private val formSeparator = JsRegex(""",\s*(?:or\s+)?|\s+or\s+""")

/** The shapes a label is printed for, as "Bite (Wolf or Hybrid Form Only)" gives them; null where it names none. */
fun formsOnly(label: String): List<String>? =
    formsLabel.find(label)?.groupValues?.get(1)?.let { forms -> formSeparator.split(forms).map { nameOf(it.orEmpty()) } }

private val aside = JsRegex("""\(.*$""")
private val formWords = JsRegex("""\b(?:form|it represents|of (?:its|his|her) size)\b""", "gi")
private val itemWordBreak = JsRegex("""[\s\-–]+""")

// "a Large wolf-humanoid hybrid" is the hybrid, "a Medium cloud of mist" the mist, "a humanoid form" the humanoid.
private fun itemName(item: String): String {
    val words = itemWordBreak.split(outerSpaces.replace(formWords.replace(aside.replace(item, ""), ""), ""))
    return nameOf(words.lastOrNull().orEmpty())
}

private fun largest(text: String): String? {
    val index = sizeWord.findAll(text).map { SIZES.indexOf(nameOf(it.groupValues[1])) }.maxOrNull() ?: -1
    return SIZES.getOrNull(maxOf(-1, index))
}

private val insideAside = JsRegex("""\(([^)]*\d+ ft\.[^)]*)\)""")
private val inlineWalk = JsRegex("""^(?:Speed )?(\d+) ft\.""")
private fun modeFeet(mode: String) = JsRegex("""\b$mode(?: Speed)? (\d+) ft""", "i")

// "(Speed 5 ft., Fly Speed 30 ft.)", "(20 ft., Fly 60 ft.)" or "(Speed 20 ft.)".
private fun inlineSpeeds(item: String): LinkedHashMap<String, Double>? {
    val inside = insideAside.find(item)?.groupValues?.get(1) ?: return null
    val walk = inlineWalk.find(outerSpaces.replace(inside, ""))?.groupValues?.get(1) ?: return null
    val speeds = linkedMapOf("walk" to walk.toDouble())
    for (mode in MODES) modeFeet(mode).find(inside)?.groupValues?.get(1)?.let { speeds[mode] = it.toDouble() }
    return speeds
}

private class SpeedPart(val mode: String, val feet: Double, val forms: List<String>?)

private val speedLead = JsRegex("""^Speed\s+""")
private val speedPart = JsRegex("""(?:(Fly|Swim|Climb|Burrow)\s+)?(\d+) ft\.(?: \(([^)]*)\))?""", "gi")

// The Speed line's parts: "40 ft. (wolf form only)" or "Climb 30 ft. (spider or hybrid form only)".
private fun speedParts(line: String): List<SpeedPart> = speedPart.findAll(speedLead.replace(line, "")).map { match ->
    val forms = match.groups[3]?.let { formsOnly("($it)") }
    SpeedPart(match.groups[1]?.lowercase() ?: "walk", match.groupValues[2].toDouble(), forms)
}.toList()

/** The shapes a stat block names, true one first, each as its entry holds it, and the [cost] of shifting. */
class Shapes(val shapes: List<Value.Mapping>, val cost: String)

private val sectionLine = JsRegex("^(?:Traits|Actions|Bonus Actions?|Reactions|Legendary Actions)$")
private val entryLabel = JsRegex("""^([^.]+?)\.\s""")
private val shapeShift = JsRegex("^Shape-Shift$")
private val multiattackLabel = JsRegex("""^Multiattack\b""")
private val speedLine = JsRegex("""^Speed\s""")
private val shapeList = JsRegex("""shape-shifts (?:in)?to(?: resemble)? (.*?),? (?:or (?:it |he |she )?)?(?:returns|back into)\b""", "i")
private val itemSeparator = JsRegex(""",\s*(?:or\s+)?(?=(?:into )?an?\b)|\s+or\s+(?=(?:into )?an?\b)""", "i")
private val intoLead = JsRegex("""^into\s+""", "i")
private val article = JsRegex("""^an?\b""", "i")
private val trueFormOf = JsRegex("""true form \(that of an? (\w+) ([\w-]+)\)""", "i")
private val returnsTo = JsRegex("""\b(?:returns|back) (?:in)?to (?:its|his|her) (?:true )?([\w-]+(?: [\w-]+)?) form\b""", "i")
private val justTrue = JsRegex("^true$", "i")
private fun onlyInTrueForm(mode: String) = JsRegex("its $mode Speed is available only in its true form", "i")

/**
 * The shapes a stat block's Shape-Shift entry names, the true one first, each with its size, Speed and Speeds and
 * whether its Multiattack is there; null with no such entry or one that cannot be read.
 */
fun shapesIn(lines: List<String>, size: String?): Shapes? {
    var section = ""
    var entry: String? = null
    var cost = "action"
    val vocabulary = mutableListOf<String>()
    var multiattack: List<String>? = null
    for (line in lines) {
        if (sectionLine.test(line)) {
            section = line
            continue
        }
        val label = entryLabel.find(line)?.groupValues?.get(1).orEmpty()
        if (shapeShift.test(label)) {
            entry = outerSpaces.replace(line.substring(label.length + 1), "")
            cost = if (section.startsWith("Bonus")) "bonusAction" else "action"
        }
        val forms = formsOnly(label)
        if (forms != null) vocabulary += forms
        if (forms != null && multiattackLabel.test(label)) multiattack = forms
        if (speedLine.test(line)) speedParts(line).forEach { vocabulary += it.forms.orEmpty() }
    }
    val text = entry ?: return null
    val list = shapeList.find(text)?.groupValues?.get(1) ?: return null
    val items = itemSeparator.split(list).map { intoLead.replace(it.orEmpty(), "") }.filter { article.test(it) }
    if (items.isEmpty()) return null
    val others = items.map { item ->
        val last = itemName(item)
        val name = if (last in vocabulary) {
            last
        } else {
            vocabulary.firstOrNull { word -> JsRegex("""\b$word\b""", "i").test(aside.replace(item, "")) } ?: last
        }
        name to item
    }
    // "returns to its true humanoid form", "to its vampire form", "(that of a Small jackal)", or the one shape the
    // "Form Only" labels name that the entry does not.
    val that = trueFormOf.find(text)
    val named = returnsTo.find(text)?.groupValues?.get(1)
    val trueName = that?.groupValues?.get(2)?.let(::nameOf)
        ?: named?.takeUnless { justTrue.test(it) }?.let(::nameOf)
        ?: vocabulary.firstOrNull { word -> others.none { it.first == word } }
        ?: "true"
    val parts = speedParts(lines.firstOrNull { speedLine.test(it) }.orEmpty())
    fun speedsFor(name: String): LinkedHashMap<String, Double> {
        val speeds = linkedMapOf("walk" to 0.0)
        for (part in parts) {
            if (part.forms != null && name !in part.forms) continue
            // A form's own walking Speed, as "40 ft. (wolf form only)", replaces the plain one.
            if (part.mode == "walk" && speeds.getValue("walk") > 0 && part.forms == null) continue
            speeds[part.mode] = part.feet
        }
        return speeds
    }
    // "its Fly Speed is available only in its true form"
    val trueOnly = MODES.filter { onlyInTrueForm(it).test(text) }
    fun shape(name: String, item: String?): Value.Mapping {
        val speeds = item?.let(::inlineSpeeds) ?: speedsFor(name)
        val kept = speeds.filter { (mode, _) -> item == null || mode !in trueOnly }
        val shapeSize = if (item != null) largest(aside.replace(item, "")) else largest(that?.groupValues?.get(1) ?: size.orEmpty())
        return Value.Mapping(
            listOf("name" to Value.Text(name)) +
                listOfNotNull(shapeSize?.let { "size" to Value.Text(it) }) +
                listOf(
                    "speed" to Value.Number(kept.getValue("walk")),
                    "speeds" to Value.Mapping(kept.map { (mode, feet) -> mode to Value.Number(feet) }),
                    "passives" to Value.Sequence(emptyList()),
                    "multiattack" to Value.Flag(multiattack?.contains(name) ?: true),
                ),
        )
    }
    return Shapes(listOf(shape(trueName, null)) + others.map { (name, item) -> shape(name, item) }, cost)
}

/** One Shape-Shift action for each shape, so the monster's choice of shape is its choice of action. */
fun shapeShiftActions(names: List<String>, cost: String): List<Value.Mapping> = names.map { name ->
    Value.Mapping(
        listOf(
            "name" to Value.Text("Shape-Shift ($name)"),
            "activation" to Value.Mapping(
                listOf(
                    "cost" to Value.Sequence(listOf(Value.Text(cost))),
                    "targeting" to Value.Mapping(listOf("self" to Value.Flag(true))),
                    "resolution" to Value.Mapping(
                        listOf(
                            "kind" to Value.Text("automatic"),
                            "damage" to Value.Sequence(emptyList()),
                            "effects" to Value.Sequence(
                                listOf(Value.Mapping(listOf("kind" to Value.Text("shapeShift"), "shape" to Value.Text(name)))),
                            ),
                        ),
                    ),
                ),
            ),
        ),
    )
}
