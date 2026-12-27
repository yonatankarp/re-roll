package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// The general reader of an attack: "Melee Attack Roll: +5, reach 5 ft. Hit: 7 (1d8 + 3) Slashing damage. …", with
// the save a hit sets off where it reads one.

private val ABILITY_WORDS = abilityByName.keys.joinToString("|")
private val attackLabel = JsRegex("""^(?:Melee or Ranged|Melee|Ranged)(?: Weapon| Spell)? Attack(?: Roll)?:\s*([+−-]?\s?\d+)""")
private val saveWords = JsRegex("saving throw", "i")

// Older books say "is grappled", which has no duration or end this reader can read reliably.
private val olderCondition = JsRegex(
    """\b(?:is|be) (?:knocked )?(?:blinded|charmed|deafened|frightened|grappled|incapacitated|paralyzed|petrified|poisoned|prone|restrained|stunned|unconscious)\b""",
)
private val criticalHit = JsRegex("""\bCritical Hit:""")
private val hitEnds = JsRegex("""(?=(?:$ABILITY_WORDS) Saving Throw:|(?:Hit or )?Miss:|Critical Hit:)""")
private val reachFeet = JsRegex("""reach (\d+) (?:ft|feet)\b""")
private val rangeFeet = JsRegex("""range (\d+)(?:/(\d+))? (?:ft|feet)\b""")
private val spellAttack = JsRegex("""^[\w ]*? Spell Attack\b""")
private val anySpace = JsRegex("""\s""", "g")

/** The attack [text] holds, each part it leaves out told in [left]; null where it holds none it can read. */
fun parseAttack(text: String, left: MutableList<String>): ParsedAction? {
    val match = attackLabel.find(text) ?: return null
    val hitAt = text.indexOf("Hit:")
    if (hitAt < 0) return null
    val afterHit = text.sliced(hitAt + 4).trimmed()
    val nested = nestedSave(afterHit, left) ?: olderNestedSave(afterHit, left)
    if (saveWords.test(afterHit) && nested == null) left += "a nested save"
    if (olderCondition.test(if (nested != null) afterHit.replaceFirst(nested.intro, "") else afterHit)) left += "a condition in older wording"
    // "Critical Hit: …" happens only on a critical, which a hit's effects cannot tell apart.
    if (criticalHit.test(afterHit)) left += "a Critical Hit rider"
    val split = hitEnds.split(afterHit).firstOrNull().orEmpty()
    val hit = if (nested != null) split.replaceFirst(nested.intro, "") else split
    val sentences = sentencesOf(hit)
    val advantageDice = mutableListOf<String>()
    val damage = damageIn(sentences.firstOrNull().orEmpty(), left, advantageDice)
    noteLaterDamage(sentences, left)
    val onHit = conditionsIn(hit, left) + actionLimitIn(hit) + nextAttackIn(hit) + riderEffects(hit)
    if (damage.isEmpty() && (onHit.isEmpty() || diceDamage.test(hit))) return null
    // "range 30/120 ft." shoots out to 120 feet, with Disadvantage beyond 30. Some printings spell out "feet".
    val reach = reachFeet.find(text)?.groups?.get(1)?.takeIf { it.isNotEmpty() }
    val ranges = rangeFeet.find(text)
    val normal = ranges?.groups?.get(1)
    val long = ranges?.groups?.get(2)?.takeIf { it.isNotEmpty() }
    val range = long ?: normal?.takeIf { it.isNotEmpty() }
    val both = text.startsWith("Melee or Ranged") && reach != null && range != null
    val distances = listOfNotNull(reach, range).map { it.toDouble() }
    val bonus = (match.groups[1] ?: "0").replaceFirst("−", "-").let { anySpace.replace(it, "") }
    return ParsedAction(
        mapping(
            range?.takeIf { both }?.let { "thrownRange" to it.toDouble().number },
            long?.takeIf { both }?.let { "thrownNormalRange" to normal.orEmpty().toDouble().number },
            ("advantageDice" to Value.Sequence(advantageDice.map { it.text })).takeIf { advantageDice.isNotEmpty() },
            "targeting" to mapping(
                "creatures" to 1.number,
                "range" to (if (both) reach.orEmpty().toDouble() else (listOf(5.0) + distances).max()).number,
                "side" to "enemy".text,
            ),
            "resolution" to mapping(
                "kind" to "attack".text,
                "attack" to mapping(
                    // Older books print "Ranged Spell Attack" for a spell's bolt, as the newer print "Attack Roll" for both.
                    "type" to (if (spellAttack.test(text)) "spell" else "weapon").text,
                    "flatBonus" to (bonus.toDoubleOrNull() ?: Double.NaN).number,
                    // The normal range applies to the ranged attack only, which is the thrown copy of a "Melee or Ranged" one.
                    long?.takeIf { !both }?.let { "normalRange" to normal.orEmpty().toDouble().number },
                ),
                // A hit that only grapples deals 0 damage, which raises no damage event: the entry needs some.
                "damage" to Value.Sequence(
                    damage.ifEmpty { listOf(mapping("amount" to mapping("bonus" to mapping("base" to 0.number, "add" to sequence())), "type" to "bludgeoning".text)) },
                ),
                "onHit" to Value.Sequence(onHit),
                "onMiss" to sequence(),
                nested?.let { "onHitSave" to it.save },
            ),
        ),
    )
}

/** A save a hit sets off, [intro] the text that leads into it, which the hit's own reader leaves out. */
private class NestedSave(val intro: String, val save: Value.Mapping)

private val missWord = JsRegex("""\bMiss:""")
private val followingEffect = JsRegex(
    """(?:^|(?<=\.\s)|(?<=, and ))(?:If the target is ([^.,]*), )?(?:it|the target) (?:is (?:also )?subjected to the following effect|must make the following saving throw)[.:]\s*$""",
    "i",
)
private val followingWord = JsRegex("""\bfollowing\b""", "i")
private val curlyApostrophe = JsRegex("’", "g")
private val anyCreature = JsRegex("^a creature$", "i")
private val notUndead = JsRegex("""^a non-Undead creature$|^a creature that isn't an Undead$""", "i")
private val notUndeadOrElf = JsRegex("^a creature that isn't an Undead or elf$", "i")
private val oneType = JsRegex("""^an? ($CREATURE_TYPE_WORDS)$""", "i")
private val missEnds = JsRegex("""(?=(?:Hit or )?Miss:|Critical Hit:)""")

private fun savePart(resolution: Value.Mapping, name: String): Pair<String, Value> = name to (resolution[name] ?: Value.Null)

// "If the target is a creature, it is subjected to the following effect. Constitution Saving Throw: DC 11. Failure: …"
// after a hit, or the save printed straight after the damage. Only a gate every hero meets, or one by creature type or
// species, is read.
private fun nestedSave(afterHit: String, left: MutableList<String>): NestedSave? {
    val at = saveStart.find(afterHit)?.range?.first ?: -1
    val before = afterHit.sliced(0, at)
    // "Hit or Miss: … the following effect" happens on a miss too, which a hit's save cannot hold.
    if (at < 0 || missWord.test(before)) return null
    val intro = followingEffect.find(before)
    if (intro == null && followingWord.test(sentencesOf(before.trimmed()).lastOrNull().orEmpty())) return null
    val gate = curlyApostrophe.replace(intro?.groups?.get(1) ?: "a creature", "'")
    val exempt = when {
        anyCreature.test(gate) -> emptyList()
        notUndead.test(gate) -> listOf("undead")
        notUndeadOrElf.test(gate) -> listOf("undead", "elf")
        else -> null
    }
    // "If the target is a Humanoid, it is subjected to the following effect": only that creature type makes it.
    val only = if (exempt == null) oneType.find(gate)?.groups?.get(1)?.takeIf { it.isNotEmpty() } else null
    if (exempt == null && only == null) return null
    val saveText = missEnds.split(afterHit.sliced(at)).firstOrNull().orEmpty()
    val resolution = parseSaveFrom(saveText, "", left)?.resolution?.takeIf { it.kind == "save" } ?: return null
    return NestedSave(
        intro?.value.orEmpty(),
        Value.Mapping(
            listOf("ability", "dc", "damage", "onSuccessDamage", "onFail", "onSuccess").map { savePart(resolution, it) } +
                listOfNotNull(
                    exempt?.takeIf { it.isNotEmpty() }?.let { "exempt" to Value.Sequence(it.map { type -> type.text }) },
                    only?.let { "only" to sequence(it.lowercase().text) },
                ),
        ),
    )
}

// Older books: "Hit: … damage, and the target must succeed on a DC 13 Constitution saving throw or be poisoned for 1
// minute", or "If the target is a Large or smaller creature, it must succeed on … or be knocked prone".
private val olderHitSave = JsRegex(
    """(?:^|(?<=\.\s)|,? and )(?:if the target is ([^,.]+), )?(?:it|the target) must (?:succeed on|make) a DC \d+ (?:$ABILITY_WORDS) saving throw\b""",
    "i",
)
private val sentenceBreak = JsRegex("""(?<=\.)\s+""")
private val leadGateWords = JsRegex("""^If the target is ([^,.]+),""", "i")
private val conditionalLead = JsRegex("""^(?:If|When|Whenever|While|Unless)\b""", "i")
private val sizeGate = JsRegex("""^(?:a )?\w+ or smaller(?: creature)?$""", "i")
private val notUndeadOlder = JsRegex("""^a creature other than an Undead$|^a non-Undead creature$""", "i")
private val untilGrappleEnds = JsRegex("""\buntil (?:this|the) grapple ends\b""", "i")
private val andLead = JsRegex("""^,? and """, "i")
private val ifTargetLead = JsRegex("""^if the target is [^,.]+, """, "i")

// The older save and what follows it read as the newer shape; its intro is all of it, so the hit's reader leaves it
// out. A size gate becomes the conditions' largest size, and a creature-type gate the save's exemption.
private fun olderNestedSave(afterHit: String, left: MutableList<String>): NestedSave? {
    val split = missEnds.split(afterHit).firstOrNull().orEmpty()
    val found = olderHitSave.find(split) ?: return null
    // "If the target is Large or smaller, it is grappled …, and it must succeed …": the gate leads the sentence.
    val sentenceLead = sentenceBreak.split(split.sliced(0, found.range.first)).lastOrNull().orEmpty()
    val leadGate = leadGateWords.find(sentenceLead)?.groups?.get(1)
    // "If it moved 20 feet straight toward the target, …, and the target must succeed …" holds only then.
    if (conditionalLead.test(sentenceLead) && leadGate == null) return null
    val gate = curlyApostrophe.replace(found.groups[1] ?: leadGate ?: "a creature", "'").trimmed()
    val largest = largestIn(gate)
    val exempt = when {
        anyCreature.test(gate) -> emptyList()
        largest != null && sizeGate.test(gate) -> emptyList()
        notUndeadOlder.test(gate) -> listOf("undead")
        else -> return null
    }
    val intro = split.sliced(found.range.first)
    // A condition held "until this grapple ends" needs the grapple, which the older wording leaves out.
    if (untilGrappleEnds.test(intro)) return null
    val saveText = newerSave(ifTargetLead.replace(andLead.replace(intro, ""), ""))
    val resolution = parseSaveFrom(saveText, "", left)?.resolution?.takeIf { it.kind == "save" } ?: return null
    fun sized(effects: List<Value>): Value = Value.Sequence(
        effects.map { effect ->
            if (largest != null && effect is Value.Mapping && (effect.kind == "applyCondition" || effect.kind == "forcedMove")) {
                effect.with("maxSize" to largest.text)
            } else {
                effect
            }
        },
    )
    return NestedSave(
        intro,
        Value.Mapping(
            listOf("ability", "dc", "damage", "onSuccessDamage").map { savePart(resolution, it) } +
                listOf("onFail" to sized(resolution.itemsAt("onFail")), "onSuccess" to sized(resolution.itemsAt("onSuccess"))) +
                listOfNotNull(exempt.takeIf { it.isNotEmpty() }?.let { "exempt" to Value.Sequence(it.map { type -> type.text }) }),
        ),
    )
}
