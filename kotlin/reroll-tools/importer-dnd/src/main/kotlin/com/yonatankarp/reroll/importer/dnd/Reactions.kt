package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.dnd.yaml.DndWords
import com.yonatankarp.reroll.importer.page.JsMatch
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// A stat block's Reactions entry, "Trigger: … Response: …", read into an activation whose trigger the game answers.
// What it leaves out is said in `left`, and null means it reads none of it.

/**
 * An action as a reader of an entry's text gives it: its [targeting] and [resolution], among the [fields] that also
 * tell a thrown weapon's ranges, which an activation built from it carries along.
 */
class ParsedAction(val fields: Value.Mapping) {
    val targeting: Value = fields["targeting"] ?: Value.Null
    val resolution: Value.Mapping = requireNotNull(fields["resolution"] as? Value.Mapping) { "An action read has a resolution" }
}

/** A reader of an action's text, a save's or an attack's, telling what it leaves out in the list it is handed. */
fun interface ActionReader {
    fun read(text: String, left: MutableList<String>): ParsedAction?
}

/** The general readers of a saving throw's text and of an attack's. */
class Readers(val save: ActionReader, val attack: ActionReader)

/** A reaction read: when it is taken, at whom, what it does, and each part of its text it leaves out. */
class ReadReaction(val trigger: Value.Mapping, val targeting: Value, val resolution: Value.Mapping, val left: List<String>)

private val TYPES = DndWords.damageTypes.joinToString("|")
private val typeWord = JsRegex("""\b($TYPES)\b""", "g")

private fun typesIn(text: String): List<Value> = typeWord.findAll(text.lowercase()).map { it.groupValues[1].text }.toList()

private val diceAmount = JsRegex("""\((\d+d\d+)(?:\s*\+\s*(\d+))?\)""")

private fun bonusOf(base: String): Value.Mapping = mapping("base" to base.toDouble().number, "add" to sequence())

// "11 (2d6 + 4)" or "5 (1d10)" as an amount.
private fun amountOf(text: String): Value.Mapping? {
    val match = diceAmount.find(text) ?: return null
    return mapping("dice" to match.groupValues[1].text, match.groups[2]?.let { "bonus" to bonusOf(it) })
}

private class ReadTrigger(val trigger: Value.Mapping, val left: String? = null)

private val lastFullStop = JsRegex("""\.$""")
private val attackedTrigger = JsRegex("""makes an attack roll against (?:it|him|her|them)$""")
private val selfOrSeenHit = JsRegex("""^(?:The [^.]*?|An attack roll hits (?:the )?[^.]*?) or a creature (?:it|he|she|they) can see within (\d+) feet$""")
private val selfOrAllyHit = JsRegex("""^The [^.]*? or an ally it can see is hit\b[^.]*? attack roll$""")
private val wearerHit = JsRegex("""^An attack roll hits the wearer of [^.]*? while the wearer is within (\d+) feet of [^.]*$""")
private val allyHitOrFailed = JsRegex(
    """^A creature the [^.]*? can see hits an ally within (\d+) feet of the [^.]*? with an attack roll, or an ally within \d+ feet of the [^.]*? fails a saving throw against a spell or other\b[^.]*? effect$""",
)
private val ownSaveFailed = JsRegex("""^The [^.]*? fails a saving throw against a spell or another\b[^.]*? effect\b[^.]*? by a creature$""")
private val ownSaveOrSpellMissed = JsRegex("""^The [^.]*? succeeds on a saving throw against a spell, or [^.]*?\battack roll misses it$""")
private val d20Test = JsRegex("""^The [^.]*? or an ally it can see\b[^.]*? makes a D20 Test$""")
private val nearbyRoll = JsRegex("""^The [^.]*? or another creature within (\d+) feet makes an ability check or a saving throw$""")
private val hitByAttack = JsRegex(
    """^(?:The [^.]*? is hit by an? (melee |ranged )?attack roll|A creature (?:the [^.]*? can see )?hits (?:it|him|her|them|the [^.]*?) with an? (melee |ranged )?attack roll|An attack roll hits the [^.]*?)(.*)$""",
)
private val damageWord = JsRegex("damage", "i")
private val meleeMiss = JsRegex("""^A creature misses the [^.]*? with a melee attack roll(?: using a weapon)?$""")
private val bloodiedDamaged = JsRegex("""^A Bloodied creature the [^.]*? can see within (\d+) feet takes damage$""")
private val damagedNearby = JsRegex(
    """^(?:The [^.]*? takes damage from a creature within (\d+) feet|A creature within (\d+) feet of the [^.]*? deals damage to (?:it|him|her|them))$""",
)
private val meleeDamaged = JsRegex("""^The [^.]*? takes damage from a melee attack$""")
private val typedDamage = JsRegex("""^The [^.]*? (?:takes|is subjected to) ((?:(?:$TYPES),? (?:or )?)+)damage$""", "i")
private val damaged = JsRegex("""^The [^.]*? takes damage$""")
private val enemyEnters = JsRegex("""^An enemy the [^.]*? can see enters a space within (\d+) feet of the [^.]*$""")
private val endsMove = JsRegex("""^Another creature the [^.]*? can see ends its move within (\d+) feet of the [^.]*$""")
private val startsTurn = JsRegex("""^A creature the [^.]*? can see starts its turn within (\d+) feet of the [^.]*? and can see the [^.]*$""")
private val studiesOrConcentrates = JsRegex(
    """^A creature the [^.]*? can see within (\d+) feet of itself takes the Study action or [^.]*?\bto maintain Concentration$""",
)

private fun within(match: JsMatch): Pair<String, Value>? = match.groups[1]?.takeIf { it.isNotEmpty() }?.let { "within" to it.toDouble().number }

private fun rolled(vararg rolls: String, by: String): Value.Mapping =
    mapping("rolls" to Value.Sequence(rolls.map { it.text }), "by" to by.text, "when" to "any".text)

// When the reaction is taken.
private fun triggerOf(text: String): ReadTrigger? {
    val t = lastFullStop.replace(text.trimmed(), "")
    var m: JsMatch?
    if (attackedTrigger.test(t)) return ReadTrigger(mapping("attacked" to true.flag))
    m = selfOrSeenHit.find(t)
    if (m != null) {
        return ReadTrigger(mapping("hitByAttack" to true.flag, "allyHit" to true.flag, "within" to m.groupValues[1].toDouble().number))
    }
    if (selfOrAllyHit.test(t)) return ReadTrigger(mapping("hitByAttack" to true.flag, "allyHit" to true.flag, "within" to 120.number))
    m = wearerHit.find(t)
    if (m != null) return ReadTrigger(mapping("allyHit" to true.flag, "within" to m.groupValues[1].toDouble().number))
    m = allyHitOrFailed.find(t)
    if (m != null) {
        return ReadTrigger(
            mapping("rolled" to rolled("attack", "save", by = "any"), "within" to m.groupValues[1].toDouble().number),
            "telling the rolls it answers apart",
        )
    }
    if (ownSaveFailed.test(t)) return ReadTrigger(mapping("ownSave" to "failed".text))
    if (ownSaveOrSpellMissed.test(t)) {
        return ReadTrigger(mapping("ownSave" to "succeeded".text, "missed" to true.flag, "bySpell" to true.flag))
    }
    if (d20Test.test(t)) return ReadTrigger(mapping("rolled" to rolled("attack", "save", "check", by = "selfOrAlly")))
    m = nearbyRoll.find(t)
    if (m != null) return ReadTrigger(mapping("rolled" to rolled("check", "save", by = "any"), "within" to m.groupValues[1].toDouble().number))
    // "is hit by a melee attack roll while holding a weapon", "hits it with an attack roll", "An attack roll hits the
    // monster", "is hit by a ranged attack roll and takes Bludgeoning, Piercing, or Slashing damage from it".
    m = hitByAttack.find(t)
    if (m != null) {
        val kind = (m.groups[1] ?: m.groups[2] ?: "").trimmed()
        val rest = m.groups[3].orEmpty()
        val typed = if (damageWord.test(rest)) typesIn(rest) else emptyList()
        return ReadTrigger(
            mapping(
                "hitByAttack" to true.flag,
                ("melee" to true.flag).takeIf { kind == "melee" },
                ("ranged" to true.flag).takeIf { kind == "ranged" },
                ("damagedBy" to Value.Sequence(typed)).takeIf { typed.isNotEmpty() },
            ),
        )
    }
    if (meleeMiss.test(t)) return ReadTrigger(mapping("missed" to true.flag, "melee" to true.flag))
    m = bloodiedDamaged.find(t)
    if (m != null) return ReadTrigger(mapping("otherDamaged" to "bloodied".text, "within" to m.groupValues[1].toDouble().number))
    m = damagedNearby.find(t)
    if (m != null) return ReadTrigger(mapping("damaged" to true.flag, "within" to (m.groups[1] ?: m.groupValues[2]).toDouble().number))
    if (meleeDamaged.test(t)) return ReadTrigger(mapping("damaged" to true.flag, "melee" to true.flag))
    m = typedDamage.find(t)
    if (m != null) return ReadTrigger(mapping("damaged" to true.flag, "damagedBy" to Value.Sequence(typesIn(m.groupValues[1]))))
    if (damaged.test(t)) return ReadTrigger(mapping("damaged" to true.flag))
    m = enemyEnters.find(t)
    if (m != null) return ReadTrigger(mapping("entersReach" to true.flag, within(m)))
    m = endsMove.find(t)
    if (m != null) return ReadTrigger(mapping("endsMove" to true.flag, within(m)))
    m = startsTurn.find(t)
    if (m != null) return ReadTrigger(mapping("turnStart" to true.flag, within(m)))
    m = studiesOrConcentrates.find(t)
    if (m != null) return ReadTrigger(mapping("concentrationSave" to true.flag, within(m)))
    return null
}

private val SELF = mapping("self" to true.flag)

private fun automatic(effects: List<Value>): Value.Mapping =
    mapping("kind" to "automatic".text, "damage" to sequence(), "effects" to Value.Sequence(effects))

private fun anEnemy(range: Double): Value.Mapping = mapping("creatures" to 1.number, "range" to range.number, "side" to "enemy".text)

private class Response(val targeting: Value, val resolution: Value.Mapping)

private val saveHead = JsRegex("""\b(?:Strength|Dexterity|Constitution|Intelligence|Wisdom|Charisma) Saving Throw: DC \d+""")
private val anySave = JsRegex("""Saving Throw: DC \d+""")
private val attackMisses = JsRegex("""Failure:\s*The attack(?: roll)? misses(?: the [^,.]+)?(?: instead)?(?:\.|, and)\s*(.*)$""", "s")
private val stuckWeapon = JsRegex("""has the Grappled condition while the weapon\b[^.]*? stuck \(escape DC (\d+)\)""")
private val abilitySave = JsRegex("""(\w+) Saving Throw: DC (\d+)""")
private val sentenceBreak = JsRegex("""(?<=\.)\s+""")
private val clauseBreak = JsRegex(""",? and (?=(?:it|he|she|the|its)\b)""")
private val charmedSwap = JsRegex("""chooses a Small or Medium creature within 5 feet of [^.]*? that has the Charmed condition""")
private val swapsPlaces = JsRegex("""^[^.]*? and that (?:ally|creature) swap places$""")
private val imposesDisadvantage = JsRegex("""^the [^.]*? imposes Disadvantage on the roll$""", "i")
private val advantageUntilNextTurn = JsRegex("""gains Advantage on attack rolls against the target\b[^.]*? next turn$""")
private val halvesDamage = JsRegex(
    """halves the (?:attack's )?damage(?: \(round down\))?(?: (?:it|he|she|they) takes? from (?:that|the) attack| to itself)?(?: \(round down\))?$""",
)
private val otherHalf = JsRegex("""^the podling takes the other half\b[^.]*$""")
private val becomesTarget = JsRegex("""^the (?:ally|creature)\b[^.]*? becomes the target\b[^.]*? instead$""")
private val reducesDamage = JsRegex("""(?:reduces the damage (?:it|he|she) takes from the attack|damage is reduced) by \d+ \(""")
private val addsToAc = JsRegex("""adds (\d+) to (?:its|his|her|their)(?: or the ally's)? AC against (?:that|the) attack, (?:possibly|potentially) causing (?:it|the attack) to miss""")
private val acUntilNextTurn = JsRegex("""gains a \+(\d+) bonus to AC, including against the triggering attack[^.]*?, until the start of [^.]*? next turn$""")
private val teleportsUpTo = JsRegex("""teleports up to (\d+) feet to an unoccupied space (?:it|he|she) can see$""")
private val teleportsWithin = JsRegex("""teleports to an unoccupied space (?:it|he|she) can see within (\d+) feet of (?:itself|himself|herself)$""")
private val movesAndAttacks = JsRegex(
    """moves up to its Speed(?: without provoking Opportunity Attacks)? and (?:can )?makes? (?:a|one) ([A-Z][\w' -]*?) attack(?: (with Advantage))?(?: against the triggering creature)?$""",
)
private val attacksBack = JsRegex(
    """^(?:On a miss, )?the [^.]*? (?:makes|can make) one ([A-Z][\w' -]*?)(?: or [A-Z][\w' -]*?)? attack(?:,)? (?:against|targeting) (?:the triggering creature|the attacker)(?: if within range)?$""",
    "i",
)
private val usesAction = JsRegex("""^The [^.]*? uses ([A-Z][\w' -]*?)(, but [^.]*)?$""")
private val triggererDamaged = JsRegex("""^The triggering creature takes \d+ (\([^)]+\)) (\w+) damage$""", "i")
private val replacesRoll = JsRegex("""\brolls 1d20 and chooses whether to use that roll\b[^.]*? d20 rolled\b""")
private val addsToRoll = JsRegex("""adds (\d+) to the roll$""")
private val absorbs = JsRegex("""gives itself Resistance to that instance of damage\b[^.]*? gains (\d+) Temporary Hit Points$""")

private fun strike(action: String, advantage: Boolean, approach: Boolean): Value.Mapping =
    mapping("kind" to "strike".text, "action" to action.text, "advantage" to advantage.flag, "approach" to approach.flag)

// What the bearer does, read from the response's sentences. Each sentence it can't read goes to `left`.
private fun responseOf(response: String, trigger: Value.Mapping, save: ActionReader, left: MutableList<String>): Response? {
    // A save in the response, as "Response—Constitution Saving Throw: DC 16, each creature … Failure: …".
    val saveAt = saveHead.find(response)?.range?.first ?: -1
    if (saveAt > 0) {
        // "reduces the damage … Dexterity Saving Throw: …": the lead is what matters; what comes after it, as a
        // missile sent back or poison where it lands, is left out.
        val lead = responseOf(response.sliced(0, saveAt), trigger, save, mutableListOf())
        if (lead != null) {
            left += "the save that follows it"
            return lead
        }
    }
    if (anySave.test(response)) return savedResponse(response, save, left)
    val effects = mutableListOf<Value>()
    var targeting: Value = SELF
    val sentences = sentenceBreak.split(response).map { it.orEmpty().trimmed() }.filter { it.isNotEmpty() }
    for (sentence in sentences) {
        for (piece in clauseBreak.split(lastFullStop.replace(sentence, ""))) {
            val clause = piece.orEmpty()
            var m: JsMatch?
            if ("chooses a Small or Medium ally within 5 feet of" in clause || charmedSwap.test(clause) ||
                "swap places, and the ally becomes the target of the attack instead" in clause || swapsPlaces.test(clause)
            ) {
                if (effects.none { it.kind == "redirect" }) {
                    effects += mapping("kind" to "redirect".text, "charmed" to ("Charmed condition" in clause).flag)
                }
                continue
            }
            // A trigger that already gives the roll Disadvantage.
            if (clause.endsWith("imposes Disadvantage on the roll") || imposesDisadvantage.test(clause)) continue
            if (advantageUntilNextTurn.test(clause)) {
                effects += mapping(
                    "kind" to "modifier".text,
                    "modifier" to mapping("kind" to "advantage".text, "on" to "attacks".text),
                    "duration" to mapping("until" to "yourNextTurnEnd".text),
                )
                continue
            }
            if (halvesDamage.test(clause)) {
                effects += mapping("kind" to "reduceDamage".text, "halve" to true.flag)
                continue
            }
            if (otherHalf.test(clause)) {
                left += "the podling taking the other half"
                continue
            }
            // Part of the swap read above.
            if (becomesTarget.test(clause)) continue
            if (reducesDamage.test(clause)) {
                val amount = amountOf(clause) ?: return null
                effects += mapping("kind" to "reduceDamage".text, "halve" to false.flag, "amount" to amount)
                continue
            }
            m = addsToAc.find(clause)
            if (m != null) {
                effects += mapping("kind" to "acAgainstHit".text, "bonus" to m.groupValues[1].toDouble().number)
                continue
            }
            m = acUntilNextTurn.find(clause)
            if (m != null) {
                effects += mapping(
                    "kind" to "modifier".text,
                    "modifier" to mapping("kind" to "bonus".text, "to" to "ac".text, "amount" to mapping("bonus" to bonusOf(m.groupValues[1]))),
                    "duration" to mapping("until" to "yourNextTurnStart".text),
                )
                continue
            }
            m = teleportsUpTo.find(clause) ?: teleportsWithin.find(clause)
            if (m != null) {
                effects += mapping("kind" to "teleport".text, "feet" to m.groupValues[1].toDouble().number, "movement" to 0.number)
                continue
            }
            m = movesAndAttacks.find(clause)
            if (m != null) {
                effects += strike(m.groupValues[1], m.groups[2] != null, approach = true)
                targeting = mapping("creatures" to 1.number, "range" to (trigger["within"] ?: 120.number), "side" to "enemy".text)
                continue
            }
            m = attacksBack.find(clause)
            if (m != null) {
                effects += strike(m.groupValues[1], advantage = false, approach = false)
                targeting = anEnemy(120.0)
                continue
            }
            m = usesAction.find(clause)
            if (m != null) {
                effects += strike(m.groupValues[1], advantage = false, approach = false)
                if (!m.groups[2].isNullOrEmpty()) left += "where it lands"
                targeting = anEnemy(120.0)
                continue
            }
            if (replacesRoll.test(clause)) {
                effects += mapping("kind" to "replaceRoll".text)
                continue
            }
            m = triggererDamaged.find(clause)
            if (m != null) {
                val amount = amountOf(m.groupValues[1])
                val type = typesIn(m.groupValues[2]).firstOrNull()
                if (amount == null || type == null) return null
                return Response(
                    anEnemy(120.0),
                    mapping(
                        "kind" to "automatic".text,
                        "damage" to sequence(mapping("amount" to amount, "type" to type)),
                        "effects" to Value.Sequence(effects),
                    ),
                )
            }
            m = addsToRoll.find(clause)
            if (m != null) {
                effects += mapping("kind" to "rollBonus".text, "amount" to mapping("bonus" to bonusOf(m.groupValues[1])), "either" to false.flag)
                continue
            }
            m = absorbs.find(clause)
            if (m != null) {
                effects += mapping("kind" to "resistTrigger".text)
                effects += mapping("kind" to "tempHp".text, "amount" to mapping("bonus" to bonusOf(m.groupValues[1])))
                continue
            }
            left += "what follows it"
        }
    }
    return if (effects.isNotEmpty()) Response(targeting, automatic(effects)) else null
}

// A response that is a saving throw: one whose failure turns the hit aside, or one the save reader reads.
private fun savedResponse(response: String, save: ActionReader, left: MutableList<String>): Response? {
    // "Failure: The attack roll misses …": the save turns the hit aside.
    val misses = attackMisses.find(response)
    if (misses == null) {
        // A weapon stuck to a shield holds its wielder as a grapple does.
        val stuck = stuckWeapon.find(response)
        val text = if (stuck != null) {
            response.sliced(0, response.indexOf("Failure:")) +
                "Failure: The target has the Grappled condition (escape DC ${stuck.groupValues[1]})."
        } else {
            response
        }
        if (stuck != null) left += "the stuck weapon"
        val parsed = save.read(text, left)
        return if (parsed != null && parsed.resolution.kind == "save") Response(parsed.targeting, ridersOf(response, parsed.resolution, left)) else null
    }
    val head = abilitySave.find(response)
    val ability = abilityByName[head?.groupValues?.get(1).orEmpty()]
    if (ability == null || head == null) return null
    val rest = misses.groupValues[1].trimmed()
    val extra = if (rest.isNotEmpty()) {
        save.read("${response.sliced(0, misses.range.first)}Failure: ${rest.sliced(0, 1).uppercase()}${rest.sliced(1)}", left)
    } else {
        null
    }
    val extraFailure = extra?.resolution?.takeIf { it.kind == "save" }?.itemsAt("onFail").orEmpty()
    return Response(
        anEnemy(120.0),
        mapping(
            "kind" to "save".text,
            "ability" to ability.text,
            "dc" to bonusOf(head.groupValues[2]),
            "damage" to sequence(),
            "onSuccessDamage" to "none".text,
            "onFail" to Value.Sequence(listOf(mapping("kind" to "negateHit".text)) + extraFailure),
            "onSuccess" to sequence(),
        ),
    )
}

private val pushedAway = JsRegex("""pushed up to (\d+) feet straight away from""")
private val pushedIfSmaller = JsRegex("""\bIf the target is (?:a )?(Medium|Large|Huge|Gargantuan) or smaller(?: creature)?, it is pushed\b""", "i")
private val cursed = JsRegex("""\bis cursed\b""")

// What the save reader leaves unsaid: a push, a Frightened that ends with the target's turn, a curse, immunity.
private fun ridersOf(text: String, resolution: Value.Mapping, left: MutableList<String>): Value.Mapping {
    val push = pushedAway.find(text)
    // "If the target is Large or smaller, it is pushed …" moves only a target that size or smaller.
    val pushLargest = pushedIfSmaller.find(text)?.groupValues?.get(1)?.lowercase()
    val onFail = resolution.itemsAt("onFail").map { effect ->
        val condition = effect as? Value.Mapping
        when {
            condition == null -> effect
            condition.kind == "applyCondition" && "condition until the end of its turn" in text &&
                (condition["duration"] as? Value.Mapping)?.get("minutes") != null ->
                condition.with("duration" to mapping("until" to "yourNextTurnStart".text))
            condition.kind == "forcedMove" && pushLargest != null && !condition.isSet("maxSize") ->
                condition.with("maxSize" to pushLargest.text)
            else -> effect
        }
    }.toMutableList()
    if (push != null && onFail.none { it.kind == "forcedMove" }) {
        onFail += mapping(
            "kind" to "forcedMove".text,
            "feet" to push.groupValues[1].toDouble().number,
            "direction" to "away".text,
            pushLargest?.let { "maxSize" to it.text },
        )
    }
    if (cursed.test(text)) left += "the curse"
    if ("Success: The target is immune" in text) left += "immunity after a success"
    return resolution.with("onFail" to Value.Sequence(onFail))
}

private val splitsWhenDamaged = JsRegex(
    """^When an? (?:\w+ )?[^.]*? that has at least (\d+) hit points remaining takes ([^.]*?) damage(?: from any source)?, it splits into two""",
    "i",
)
private val mirroredDamage = JsRegex(
    """^In response to being damaged by a creature\b[^.]*? within (\d+) feet of itself, the [^.]*? forces that creature to make (.*)$""",
    "s",
)
private val mirroredSave = JsRegex(
    """^a DC (\d+) (\w+) saving throw\. On a failed save, the creature takes \d+ (\([^)]+\)) (\w+) damage\. On a successful save, the creature takes half as much damage\.?$""",
    "i",
)
private val teleportsWhenDamaged = JsRegex("""^Immediately after taking damage, the [^.]*? teleports up to (\d+) feet to an unoccupied space it can see\.?$""")

// Older stat blocks: a split, damage sent back and a step away, in prose instead of Trigger and Response.
private fun olderOf(text: String, left: MutableList<String>): ReadReaction? {
    val t = text.trimmed()
    var m = splitsWhenDamaged.find(t)
    if (m != null) {
        left += "the smaller size"
        return ReadReaction(
            mapping("damaged" to true.flag, "damagedBy" to Value.Sequence(typesIn(m.groupValues[2]))),
            SELF,
            automatic(listOf(mapping("kind" to "split".text, "minHp" to m.groupValues[1].toDouble().number, "times" to 1.number))),
            left,
        )
    }
    m = mirroredDamage.find(t)
    if (m != null) {
        val saved = mirroredSave.find(m.groupValues[2])
        val ability = abilityByName[saved?.groupValues?.get(2).orEmpty()]
        val amount = amountOf(saved?.groupValues?.get(3).orEmpty())
        val type = typesIn(saved?.groupValues?.get(4).orEmpty()).firstOrNull()
        if (saved == null || ability == null || amount == null || type == null) return null
        val feet = m.groupValues[1].toDouble()
        return ReadReaction(
            mapping("damaged" to true.flag, "within" to feet.number),
            anEnemy(feet),
            mapping(
                "kind" to "save".text,
                "ability" to ability.text,
                "dc" to bonusOf(saved.groupValues[1]),
                "damage" to sequence(mapping("amount" to amount, "type" to type)),
                "onSuccessDamage" to "half".text,
                "onFail" to sequence(),
                "onSuccess" to sequence(),
            ),
            left,
        )
    }
    m = teleportsWhenDamaged.find(t)
    if (m != null) {
        return ReadReaction(
            mapping("damaged" to true.flag),
            SELF,
            automatic(listOf(mapping("kind" to "teleport".text, "feet" to m.groupValues[1].toDouble().number, "movement" to 0.number))),
            left,
        )
    }
    return null
}

private val curlyApostrophe = JsRegex("’", "g")
private val spaces = JsRegex("""\s+""", "g")
private val triggerAndResponse = JsRegex("""^Trigger:\s*(.*?)\s*Response\s*(?:—|-|–|:)\s*(?:—\s*)?(.*)$""", "s")
private val bloodiedSplit = JsRegex(
    """^While the [^.]*? is (Large or Medium|Large) and has (\d+)\+ Hit Points, it becomes Bloodied or is subjected to ([^.]*?) damage\.?$""",
)
private val ANSWERED_BEFORE_THE_HIT = setOf("reduceDamage", "acAgainstHit", "teleport")

/** The reaction [input] describes, its saving throws read by [save]; null where none of it can be read. */
fun reactionOf(input: String, save: ActionReader): ReadReaction? {
    val left = mutableListOf<String>()
    val text = spaces.replace(curlyApostrophe.replace(input, "'"), " ")
    val parts = triggerAndResponse.find(text.trimmed()) ?: return olderOf(text, left)
    // A split: "While … is Large or Medium and has 10+ Hit Points, it becomes Bloodied or is subjected to Lightning
    // or Slashing damage."
    val split = bloodiedSplit.find(parts.groupValues[1].trimmed())
    if (split != null && "splits into two new" in parts.groupValues[2]) {
        left += "the smaller size"
        return ReadReaction(
            mapping("damaged" to true.flag, "damagedBy" to Value.Sequence(typesIn(split.groupValues[3])), "bloodied" to true.flag),
            SELF,
            automatic(
                listOf(
                    mapping(
                        "kind" to "split".text,
                        "minHp" to split.groupValues[2].toDouble().number,
                        "times" to (if (split.groupValues[1] == "Large") 1 else 2).number,
                    ),
                ),
            ),
            left,
        )
    }
    val read = triggerOf(parts.groupValues[1]) ?: return null
    read.left?.let { left += it }
    // "Response—Wisdom Saving Throw: …" reads as a save; "Response: The goblin …" as sentences.
    val done = responseOf(parts.groupValues[2].trimmed(), read.trigger, save, left) ?: return null
    val resolution = done.resolution
    // A response that only answers after the hit, as a counterattack, is taken once the hit lands.
    val turnsTheHitAside = when (resolution.kind) {
        "automatic" -> resolution.itemsAt("effects").any { it.kind in ANSWERED_BEFORE_THE_HIT }
        else -> resolution.kind == "save" && resolution.itemsAt("onFail").any { it.kind == "negateHit" }
    }
    val after = read.trigger.isSet("hitByAttack") && !read.trigger.isSet("allyHit") && !turnsTheHitAside
    val trigger = when {
        after -> mapping(
            "struck" to true.flag,
            ("melee" to true.flag).takeIf { read.trigger.isSet("melee") },
            ("ranged" to true.flag).takeIf { read.trigger.isSet("ranged") },
            read.trigger["damagedBy"]?.let { "damagedBy" to it },
        )
        // A resistance has to come before the damage lands.
        resolution.kind == "automatic" && resolution.itemsAt("effects").any { it.kind == "resistTrigger" } ->
            read.trigger.with("before" to true.flag)
        else -> read.trigger
    }
    // A save aimed back at the creature that set it off reaches it wherever the trigger allows.
    val targeting = done.targeting
    val aimed = if (targeting is Value.Mapping && targeting["creatures"] != null) {
        val range = targeting.numberAt("range") ?: 5.0
        targeting.with("range" to maxOf(range, trigger.numberAt("within") ?: 120.0).number)
    } else {
        targeting
    }
    return ReadReaction(trigger, aimed, resolution, left)
}
