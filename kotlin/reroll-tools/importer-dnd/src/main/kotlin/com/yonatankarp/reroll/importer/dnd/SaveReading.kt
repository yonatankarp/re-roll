package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.dnd.yaml.DndWords
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// The general reader of a saving throw: "Dexterity Saving Throw: DC 15, each creature in a 30-foot Cone. Failure: …
// Success: …", or an older book's sentence put in that shape first.

private val ABILITY_WORDS = abilityByName.keys.joinToString("|")

/** Where a save's label starts. */
internal val saveStart = JsRegex("""\b(?=(?:$ABILITY_WORDS) Saving Throw:)""")

internal val CREATURE_TYPE_WORDS = DndWords.creatureTypes.joinToString("|") { it.replaceFirstChar(Char::uppercaseChar) }
private val TYPE_WORD = "(?:$CREATURE_TYPE_WORDS)s?"
private val typeWords = JsRegex("""\b($CREATURE_TYPE_WORDS)s?\b""", "gi")

private fun singularTypes(text: String): List<Value> = typeWords.findAll(text).map { it.groupValues[1].lowercase().text }.toList()

private val curlyQuotes = JsRegex("[’‘]", "g")
private val exemptTypes = JsRegex(
    """\b(?:(?:that|who|and) (?:isn't|aren't|is not|are not)|if the target isn't) (?:an? )?($TYPE_WORD(?:,? (?:or|nor) (?:an? )?$TYPE_WORD)*)\b""",
    "i",
)
private val onlyTypes = JsRegex("""\b(?:one|each|every|any|up to (?:two|three|four|five|six)) ($TYPE_WORD(?:,? (?:and|or) $TYPE_WORD)*)\b""", "i")

// A save's creature-type limit: the types it alone can target, or the types it leaves out, lowercase and singular.
private class TypeGate(val only: List<Value>? = null, val exempt: List<Value>? = null)

private fun typeGateOf(who: String, lead: String): TypeGate {
    exemptTypes.find(curlyQuotes.replace("$who $lead", "'"))?.groups?.get(1)?.takeIf { it.isNotEmpty() }?.let { return TypeGate(exempt = singularTypes(it)) }
    return onlyTypes.find(curlyQuotes.replace(who, "'"))?.groups?.get(1)?.takeIf { it.isNotEmpty() }?.let { TypeGate(only = singularTypes(it)) } ?: TypeGate()
}

private val NUMBER_WORDS = listOf("one", "two", "three", "four", "five", "six")
// The words between the size and the shape, where any are taken, are at least one character: "a 15-foot cone of fire
// or a line" reads as the line.
private val areaShape = JsRegex("""(\d+)-foot(?:-radius)?(?:,[^.]*?|[^.]+?)?[- ](Cone|Cube|Line|Sphere|Emanation|Cylinder)""", "i")
private val withinFeet = JsRegex("""within (\d+) feet""")
private val everyoneWithin = JsRegex("""\b(?:each|every|any|all)\b[^.]*?\bwithin \d+ feet""", "i")
private val targetCount = JsRegex("""\b(one|two|three|four|five|six) (?:creature|target)""", "i")

// Whom a save's clause aims at: an area, everyone round the monster, or a count of creatures within reach.
private fun targetingFor(rule: String): Value.Mapping {
    val area = areaShape.find(rule)
    val within = withinFeet.find(rule)?.groups?.get(1)?.takeIf { it.isNotEmpty() }
    val range: Value = within?.toDouble()?.number ?: "self".text
    if (area != null) {
        val shape = area.groupValues[2].lowercase()
        // A cylinder is read as a sphere of its radius, since the grid has no height.
        return mapping(
            "area" to mapping("shape" to (if (shape == "cylinder") "sphere" else shape).text, "radius" to area.groupValues[1].toDouble().number),
            "range" to range,
            "side" to "enemy".text,
        )
    }
    // "each creature within 30 feet" is everyone round the monster, not one creature.
    if (within != null && everyoneWithin.test(rule)) {
        return mapping("area" to mapping("shape" to "emanation".text, "radius" to within.toDouble().number), "range" to "self".text, "side" to "enemy".text)
    }
    val count = targetCount.find(rule)?.groups?.get(1)?.lowercase() ?: "one"
    return mapping(
        "creatures" to (NUMBER_WORDS.indexOf(count) + 1).toDouble().takeIf { it > 0 }.let { (it ?: 1.0).number },
        "range" to (within?.toDouble() ?: 5.0).number,
        "side" to "enemy".text,
    )
}

private const val GATED = "(?:Charmed|Frightened|Grappled|Incapacitated|Prone|Restrained|Stunned)"
private val GATES = listOf(
    JsRegex(""",?\s*(?:or )?(?:that is willing or )?(?:that|who) (?:has|have) the ((?:\w+(?:,? or |, ))*\w+) conditions?\b""", "i"),
    JsRegex("""\s(?:that is )?($GATED(?: or $GATED)*) by (?:the |its )?[\w’' -]+?(?=[,.(]| or | within|$)"""),
    JsRegex(""",?\s*(?:that )?the [\w’' -]+? (?:has ($GATED)|is (grappling))\b"""),
    JsRegex("""(?<=\bone )($GATED) (?=creature)"""),
)
private val gateWordBreak = JsRegex(""",? or |, """)

private class TargetGate(val who: String, val conditions: List<String>)

// The conditions only a target with which can be chosen: "one creature within 5 feet that has the Prone condition",
// "one creature Grappled by it". The phrase is taken out, so the rest of the clause is read as usual.
private fun targetGate(printed: String): TargetGate {
    var who = printed
    val conditions = mutableListOf<String>()
    for (pattern in GATES) {
        val gate = pattern.find(who) ?: continue
        for (word in gateWordBreak.split(gate.groups[1] ?: gate.groups[2] ?: "")) {
            conditionOf(word.orEmpty().trimmed().lowercase().replaceFirst("grappling", "grappled"))?.let { conditions += it }
        }
        who = who.substring(0, gate.range.first) + who.substring(gate.range.last + 1)
    }
    return TargetGate(who, conditions)
}

private val olderSave = JsRegex(
    """^(.*?)\b((?:[Ee]ach|[Tt]he|[Aa]ny)\b[^.]*?|\bit) must (?:make|succeed on) a DC (\d+) ($ABILITY_WORDS) saving throw,?\s*(.*)$""",
    "s",
)
private val olderConditions = JsRegex(""",?\s*(?:and )?(?:be|is|become) (?:knocked )?(${DndWords.conditions.joinToString("|")})\b""", "gi")
private val takingOnAFailure = JsRegex("""^taking (.*?) on a failed save(?:,? or (half as much damage|[^.]*?) on a successful one)?\.?(?:\s+(.*))?$""", "s")
private val orTake = JsRegex("""^or (?:take )?(.*)$""", "s")
private val aDigit = JsRegex("""\d""")
private val halfWord = JsRegex("^half", "i")

private fun capitalised(word: String): String = word.sliced(0, 1).uppercase() + word.sliced(1).lowercase()

/**
 * An older book's save, "The target must make a DC 13 Dexterity saving throw, taking 9 (2d8) fire damage on a failed
 * save, or half as much damage on a successful one" or "… must succeed on … or take … and be stunned", put in the
 * newer shape the rest of the reader reads; the text as it is where it is no such save.
 */
internal fun newerSave(text: String): String {
    val match = olderSave.find(text) ?: return text
    val lead = match.groupValues[1]
    val who = match.groupValues[2]
    val dc = match.groupValues[3]
    val ability = match.groupValues[4]
    val rest = match.groupValues[5]
    val taking = takingOnAFailure.find(rest)
    val failure = if (taking != null) {
        "${taking.groupValues[1]}.${taking.groups[3]?.takeIf { it.isNotEmpty() }?.let { " $it" }.orEmpty()}"
    } else {
        orTake.find(rest)?.groupValues?.get(1).orEmpty()
    }
    if (failure.isEmpty()) return text
    // "The target" or "Any creature in that area" points back at the lead-in, which says where.
    val rule = if (aDigit.test(who)) who else ""
    val success = if (halfWord.test(taking?.groupValues?.get(2).orEmpty())) " Success: Half damage." else ""
    val failed = olderConditions.replace(failure) { condition -> ", and the target has the ${capitalised(condition.groupValues[1])} condition" }
    return "$lead$ability Saving Throw: DC $dc, $rule. Failure: $failed$success"
}

private val rolledLead = JsRegex("Attack Roll|Hit:|Saving Throw")
private val movesFirst = JsRegex("""\b(?:teleports?|moves?|jumps?|leaps?|flies|charges?)\b""", "i")

/** The saving throw [input] holds, each part it leaves out told in [left]; null where it holds none it can read. */
fun parseSave(input: String, left: MutableList<String>): ParsedAction? {
    val text = if (saveStart.test(input)) input else newerSave(input)
    // "It hurls a boulder at a point within 90 feet. Dexterity Saving Throw: …": the lead-in says where.
    val at = saveStart.find(text)?.range?.first ?: return null
    val lead = text.sliced(0, at)
    if (rolledLead.test(lead)) return null
    if (movesFirst.test(lead)) left += "its movement"
    return parseSaveFrom(text.sliced(at), lead, left)
}

private val immuneAfter = JsRegex(
    """\b(?:is|becomes) immune to ([^.]*?) for (?:the next )?(24 hours|\d+ hours?|1 hour|an hour|\d+ minutes?|1 minute)\b""",
    "i",
)
private val succeeds = JsRegex("""\bSuccess:|\bsucce(?:ed|eds|ss|ssful|ssfully)\b|\bsaves? against\b|\bmakes? a successful\b""", "i")
private val effectEnds = JsRegex("""\bor (?:when )?the effect ends\b|\bthe effect ends (?:for|on) (?:it|them|a target)\b|\bWhen the possession ends\b""", "i")
private val oneOrAn = JsRegex("^(?:an|1) ")
private val leadingDigits = JsRegex("""^\s*([+-]?\d+)""")
private val allOrAny = JsRegex("""\b(?:all|any)\b""", "i")

// The immunity a success leaves against the same action, for a while, of this creature or of all its kin; where the
// effect ending gives it too, a failure leaves it as well. Each placed is its own value, so a draft does not write the
// failure's as a reference to the success's.
private class ImmunityAfterSave(val sentence: String, val onFail: Boolean, val effect: () -> Value.Mapping)

private fun immunityAfterSave(text: String, successOnly: Boolean): ImmunityAfterSave? {
    val sentence = sentencesOf(text).firstOrNull { immuneAfter.test(it) && (successOnly || succeeds.test(it) || effectEnds.test(it)) } ?: return null
    val found = immuneAfter.find(sentence) ?: return null
    val what = found.groupValues[1]
    val span = found.groupValues[2]
    val count = if (oneOrAn.test(span)) 1.0 else leadingDigits.find(span)?.groupValues?.get(1)?.toDouble() ?: Double.NaN
    val minutes = if ("minute" in span) count else count * 60
    return ImmunityAfterSave(sentence, effectEnds.test(sentence)) {
        mapping(
            "kind" to "modifier".text,
            "modifier" to mapping("kind" to "areaImmunity".text, ("kin" to true.flag).takeIf { allOrAny.test(what) }),
            "duration" to mapping("minutes" to minutes.number),
        )
    }
}

private val printedSuccess = JsRegex("""\sSuccess:\s*(.*)$""", "s")
private val secondFailure = JsRegex("""\s*Second Failure:\s*(.*?)(?=\s*Success:|$)""", "s")
private val laterStages = JsRegex("""\s*(?:Second Failure|Failure by \d+ or More):.*?(?=\s*Success:|$)""", "s")
private val eitherResult = JsRegex("""\s*Failure or Success:.*$""", "s")
private val eitherResultText = JsRegex("""\s*Failure or Success:\s*(.*)$""", "s")
private val saveShape = JsRegex(
    """^(Strength|Dexterity|Constitution|Intelligence|Wisdom|Charisma) Saving Throw:\s*DC (\d+),?\s*(.*?)\s*(?:First )?Failure:\s*(.*?)(?:\s*Success:\s*(.*))?$""",
    "s",
)
private val originWhen = JsRegex("""(\boriginating from [^.,]*?) when [^.,]*""", "i")
private val conditionedTarget = JsRegex("""\b(?:Grappled|Restrained|Prone|Incapacitated|Charmed|Stunned|Paralyzed|Unconscious)\b""")
private val hitPointThreshold = JsRegex("""^If the (?:target|creature) has \d+ Hit Points or fewer\b[^.]*\.\s*(?:It otherwise|Otherwise,)""", "i")
private val withinFeetText = JsRegex("""within \d+ feet""")
private val dotsAndSpaces = JsRegex("""[.\s]""", "g")
private val halfDamage = JsRegex("half damage", "i")

/** A save read from its label on, [lead] the text before it; null where it cannot be read or does nothing. */
internal fun parseSaveFrom(input: String, lead: String, left: MutableList<String>): ParsedAction? {
    // The immunity a success leaves is read from the success, or from an older book's sentence that names it, and
    // taken out so the failure's reader does not see it.
    val success = printedSuccess.find(input)?.groups?.get(1)
    val immunity = immunityAfterSave(success ?: input, success != null)
    val text = if (immunity != null) input.replaceFirst(immunity.sentence, "").trimmed() else input
    // A worse condition on a failed repeat save goes on the first one; any other later stage cannot be tracked.
    val second = secondFailure.find(text)?.groups?.get(1)
    val firstStage = laterStages.replace(text, "")
    val eitherText = eitherResultText.find(firstStage)?.groups?.get(1).orEmpty()
    // A curse or a mark on either result goes on both.
    val both = eitherEffects(eitherText)
    val drainsEither = drain.test(eitherText)
    if (eitherResult.test(firstStage) && both.isEmpty() && !drainsEither) left += "an effect on either result"
    val match = saveShape.find(eitherResult.replace(firstStage, "")) ?: return null
    val ability = abilityByName[match.groupValues[1]] ?: return null
    val dc = match.groupValues[2]
    val rule = match.groupValues[3]
    val failure = match.groupValues[4]
    val succeeded = match.groupValues[5]
    // Who can be targeted at all decides the whole action, so it cannot be left out as a rider; "originating from it
    // when it appears" says where the area is, not when the action works.
    val printed = sentencesOf(originWhen.replace(rule, "$1")).firstOrNull().orEmpty()
    val gate = targetGate(printed)
    val who = gate.who
    if (limitOn(who) != null || conditionedTarget.test(who)) return null
    // "If the target has 25 Hit Points or fewer, it drops to 0 Hit Points. Otherwise, the target takes …": the
    // damage stands.
    if (hitPointThreshold.test(failure)) left += "a Hit Point threshold"
    val sentences = sentencesOf(hitPointThreshold.replace(failure, ""))
    val damage = damageIn(sentences.firstOrNull().orEmpty(), left)
    noteLaterDamage(sentences, left)
    val drained = drainOf(if (drainsEither) eitherText else failure, damage, left)
    // The drain follows a failed save only, so a success's half damage leaves the maximum whole.
    if (drainsEither && drained.isNotEmpty()) left += "the Hit Point maximum drain on a success"
    val onFail = withSecondFailure(
        conditionsIn(failure, left) + ongoingDamage(failure, left) + modifiersIn(failure) + riderEffects(failure) + both + drained +
            listOfNotNull(immunity?.takeIf { it.onFail }?.effect?.invoke()),
        second,
    )
    if (firstStage != text && onFail.none { (it as? Value.Mapping)?.get("secondFailure") != null }) left += "a later failure stage"
    if (damage.isEmpty() && onFail.size == (if (immunity?.onFail == true) 1 else 0)) return null
    // The lead-in gives the area or range when the save's own clause does not.
    val within = withinFeetText.find(lead)?.value
    val scope = when {
        dotsAndSpaces.replace(rule, "").isEmpty() -> lead
        within != null && !withinFeetText.test(rule) -> "$rule $within"
        else -> rule
    }
    val targeting = targetingFor(if (who == printed) scope else scope.replaceFirst(printed, who))
    // "one Large or smaller creature" cannot pick a larger one, nor can a lead-in that only reaches such creatures.
    val aimed = targeting["creatures"] != null
    val largest = if (aimed) largestIn(who) ?: largestIn(lead) else null
    val types = typeGateOf(who, lead)
    return ParsedAction(
        mapping(
            "targeting" to targeting.with(
                ("targetConditions" to Value.Sequence(gate.conditions.map { it.text })).takeIf { gate.conditions.isNotEmpty() && aimed },
                largest?.let { "maxSize" to it.text },
                types.only?.let { "creatureTypes" to Value.Sequence(it) },
            ),
            "resolution" to mapping(
                "kind" to "save".text,
                "ability" to ability.text,
                "dc" to mapping("base" to dc.toDouble().number, "add" to sequence()),
                types.exempt?.let { "edges" to sequence(mapping("creatureTypes" to Value.Sequence(it), "roll" to "immune".text)) },
                "damage" to Value.Sequence(damage),
                "onSuccessDamage" to (if (halfDamage.test(succeeded)) "half" else "none").text,
                "onFail" to Value.Sequence(onFail),
                "onSuccess" to Value.Sequence(both + listOfNotNull(immunity?.effect?.invoke())),
            ),
        ),
    )
}

// "the target's Hit Point maximum decreases by an amount equal to the damage taken" after a failed save.
private val drain = JsRegex("""\bHit Point maximum decreases by an amount equal to the (?:(\w+) )?damage taken\b""", "i")
private val regainsByDrain = JsRegex("""\bregains? Hit Points equal to that amount\b""", "i")

private fun drainOf(text: String, damage: List<Value>, left: MutableList<String>): List<Value> {
    val drained = drain.find(text) ?: return emptyList()
    if (regainsByDrain.test(text)) left += "regaining Hit Points by the drain"
    // The drain takes all the save's damage, so the drain by one type of an attack that deals two cannot be told.
    val type = drained.groups[1]?.lowercase()
    if (type != null && damage.any { (it as? Value.Mapping)?.textAt("type") != type }) {
        left += "a Hit Point maximum drain by one damage type"
        return emptyList()
    }
    return listOf(mapping("kind" to "drainMaxHp".text))
}

// "First Failure: Restrained, and it repeats the save … Second Failure: Petrified instead": the one condition saved
// against again becomes the second one on a failure.
private fun withSecondFailure(onFail: List<Value>, second: String?): List<Value> {
    val worse = second?.let { text -> conditionsIn(text, mutableListOf()).filter { it.kind == "applyCondition" } }.orEmpty()
    val first = onFail.filter { it.kind == "applyCondition" }
    val repeated = (first.firstOrNull() as? Value.Mapping)?.isSet("repeatSave") == true
    val condition = worse.firstOrNull() as? Value.Mapping
    if (condition == null || worse.size > 1 || first.size != 1 || !repeated) return onFail
    return onFail.map { item ->
        if (item.kind == "applyCondition" && item is Value.Mapping) {
            item.with(
                "secondFailure" to mapping(
                    "condition" to (condition["condition"] ?: Value.Null),
                    "duration" to (condition["duration"] ?: Value.Null),
                    "endsOnDamage" to (condition["endsOnDamage"] ?: Value.Null),
                ),
            )
        } else {
            item
        }
    }
}
