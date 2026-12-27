package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// How the general readers read the effects a failed save or a hit leaves: conditions, limits on actions, penalties
// and damage that comes back each turn.

internal val repeatsTheSave = JsRegex(
    """\brepeats? the sav(?:e|ing throw)\b(?:,|[^.]*?\b(?:at the end of|whenever it takes damage)\b)|\bat which point it repeats the save\b""",
    "i",
)

private val ABILITY_WORDS = abilityByName.keys.joinToString("|")
private val disadvantagedAbility = JsRegex("""\bhas Disadvantage on ($ABILITY_WORDS)-based D20 Tests\b""")
private val damagePenalty = JsRegex("""\bsubtracts \d+ \((\d+d\d+)\) from its damage rolls\b""")
private val noHealing = JsRegex("""\bcan[’']t regain Hit Points until the start of the [^.]+?[’']s next turn\b""")

/**
 * Disadvantage on an ability's D20 Tests and a penalty to damage rolls, for the fight or until a repeated save ends
 * them, with the limits on actions, the next attack and healing the text also gives. The penalty is taken off weapon
 * damage only.
 */
internal fun modifiersIn(text: String): List<Value> {
    val ability = disadvantagedAbility.find(text)?.groups?.get(1)?.let { abilityByName[it] }
    val penalty = damagePenalty.find(text)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() }
    val repeats = repeatsTheSave.test(text)
    fun leaf(modifier: Value.Mapping) = mapping(
        "kind" to "modifier".text,
        "modifier" to modifier,
        "duration" to mapping("minutes" to 1.number),
        ("repeatSave" to true.flag).takeIf { repeats },
    )
    // "can't regain Hit Points until the start of its owner's next turn".
    val unhealed = if (noHealing.test(text)) {
        listOf(mapping("kind" to "modifier".text, "modifier" to mapping("kind" to "noHealing".text), "duration" to mapping("until" to "yourNextTurnStart".text)))
    } else {
        emptyList()
    }
    val disadvantages = ability?.let { key ->
        listOf("attacks", "saves", "checks").map { on -> leaf(mapping("kind" to "disadvantage".text, "on" to on.text, "ability" to key.text)) }
    }.orEmpty()
    val penalties = listOfNotNull(
        penalty?.let { leaf(mapping("kind" to "damageBonus".text, "amount" to mapping("dice" to it.text), "subtract" to true.flag)) },
    )
    return actionLimitIn(text) + nextAttackIn(text) + unhealed + disadvantages + penalties
}

private val theirTurn = JsRegex("""^(?:its|the target[’']s|their)$""", "i")

// The turn an effect lasts until: the target's own where the text says its, else the monster's.
private fun turnEdge(edge: String, whose: String): String {
    val theirs = theirTurn.test(whose.trimmed())
    val start = edge.lowercase() == "start"
    return when {
        theirs && start -> "itsNextTurnStart"
        theirs -> "itsNextTurnEnd"
        start -> "yourNextTurnStart"
        else -> "yourNextTurnEnd"
    }
}

private val nextAttackDisadvantage = JsRegex(
    """\b(?:has|have) Disadvantage on (?:its|the) next attack roll(?: it makes)? before the (start|end) of ([^.;]*?)\s*next turn\b""",
    "i",
)

/** Disadvantage on the target's next attack roll, once, until the turn the text names. */
internal fun nextAttackIn(text: String): List<Value> {
    val match = nextAttackDisadvantage.find(text) ?: return emptyList()
    if (match.groupValues[1].isEmpty()) return emptyList()
    return listOf(
        mapping(
            "kind" to "modifier".text,
            "modifier" to mapping("kind" to "disadvantage".text, "on" to "attacks".text, "once" to true.flag),
            "duration" to mapping("until" to turnEdge(match.groupValues[1], match.groupValues[2]).text),
        ),
    )
}

private val oneActionOnly = JsRegex("""\bcan take either an action or a Bonus Action on its turns?, not both\b""", "i")
private val noReactions = JsRegex("""\bcan[’']t take Reactions\b""", "i")
private val slowedUntil = JsRegex("""\btarget[’']s Speed is (?:halved|reduced to 0(?: feet)?) until the (?:start|end) of\b""", "i")
private val whatItDoes = JsRegex("""\bto determine what it does\b""", "i")
private val halved = JsRegex("""\bSpeed is halved\b""", "i")
private val stopped = JsRegex("""\bSpeed is reduced to 0\b""", "i")
private val untilTurn = JsRegex("""\buntil the (start|end) of ([^.;]*?)\s*next turn\b""", "i")

/**
 * No reactions, a halved or stopped Speed, and an action or a Bonus Action but not both, until a turn or for a minute
 * of repeated saves; none where a roll for what the target does instead is more than these.
 */
internal fun actionLimitIn(text: String): List<Value> {
    val oneAction = oneActionOnly.test(text)
    val reactionless = noReactions.test(text)
    // "and the target's Speed is reduced to 0 until the end of its next turn" alone is a limit too.
    val slowed = slowedUntil.test(text)
    if ((!oneAction && !reactionless && !slowed) || whatItDoes.test(text)) return emptyList()
    val speed = when {
        halved.test(text) -> "half"
        stopped.test(text) -> "none"
        else -> null
    }
    val until = untilTurn.find(text)
    val edge = until?.groupValues?.get(1).orEmpty()
    return listOf(
        mapping(
            "kind" to "modifier".text,
            "modifier" to mapping(
                "kind" to "actionLimit".text,
                ("oneAction" to true.flag).takeIf { oneAction },
                ("noReactions" to true.flag).takeIf { reactionless },
                speed?.let { "speed" to it.text },
            ),
            "duration" to if (edge.isNotEmpty()) {
                mapping("until" to turnEdge(edge, until?.groupValues?.get(2).orEmpty()).text)
            } else {
                mapping("minutes" to 1.number)
            },
            ("repeatSave" to true.flag).takeIf { repeatsTheSave.test(text) },
        ),
    )
}

private val endsOnDamageWords = JsRegex(
    """\bends? (?:early )?(?:(?:on|for) the target )?(?:if|when) (?:the target|it) takes (?:any )?damage\b|\buntil (?:it|the target) takes (?:any )?damage\b""",
    "i",
)
private val wakesOnDamage = JsRegex("""\bwakes up if it takes (?:any )?damage\b""", "i")
private val holdWords = JsRegex("""\b(?:grappl|swallow|engulf)""", "i")
private val whileHeldWords = JsRegex(
    """\buntil (?:this|the) grapple ends\b|\bwhile (?:grappled|swallowed|engulfed)\b|\b(?:a|the) (?:swallowed|engulfed|grappled) (?:creature|target)\b""",
    "i",
)
private val untilSentenceTurn = JsRegex("""until the (start|end) of ([^.]*?)\s*next turn""", "i")
private val forSomeTime = JsRegex("""\bfor (\d+) (minute|hour)s?\b""", "i")
private val releasing = JsRegex("""\bno longer (?:has the )?(Grappled)\b(?: condition\b)?|\bthe (Grappled) condition ends\b|\bisn[’']t (Grappled)\b""", "g")
private val hasConditions = JsRegex("""\b(?:has|have) the ((?:\w+(?:,? and |, ))*\w+) conditions?\b""", "g")
private val afterCondition = JsRegex(""",|\band\b""")
private val conditionList = JsRegex(""",? and |, """)

/** A sentence's lead that describes the state the failure itself caused: "While swallowed, a creature has …". */
internal val stateLead = JsRegex("""^\s*While (?:swallowed|engulfed|trapped|grafted|Restrained|Poisoned|Frightened)(?: in this way)?,\s*""", "i")

/** A sentence's lead naming the condition another lasts as long as: "While Poisoned, the target has …". */
internal val whileCondition = JsRegex("""^\s*While (Restrained|Poisoned|Frightened)(?: in this way)?,""", "i")

/**
 * The conditions [text] gives the target, each lasting as it says, and the grapple it lets go of; each one it cannot
 * give for a limit on it is told in [left].
 */
internal fun conditionsIn(text: String, left: MutableList<String>): List<Value> {
    val repeatSave = repeatsTheSave.test(text)
    val endsOnDamage = endsOnDamageWords.test(text)
    // "The target wakes up if it takes damage" ends only the Unconscious condition.
    val wakes = wakesOnDamage.test(text)
    // "While Poisoned, the target has the Paralyzed condition" lasts as that Poisoned condition does.
    val applied = mutableMapOf<String, Value.Mapping>()
    // What holds while grappled or swallowed holds only for a target the grapple or swallow could take.
    var heldLargest: String? = null
    return sentencesOf(text).flatMap { sentence ->
        val own = largestIn(sentence)
        if (own != null && holdWords.test(sentence)) heldLargest = own
        val inherited = if (own == null && whileHeldWords.test(sentence)) heldLargest else null
        val whileHeld = whileCondition.find(sentence)?.groups?.get(1)?.takeIf { it.isNotEmpty() }?.lowercase()
        val parent = whileHeld?.let { applied[it] }
        // "until the end of the spy's next turn" counts the spy's turns, and "of its next turn" the target's own.
        val turn = untilSentenceTurn.find(sentence)
        val edge = turn?.groups?.get(1)
        val until = turnEdge(edge.orEmpty(), turn?.groupValues?.get(2).orEmpty())
        // "for 10 minutes" or "for 1 hour"; with no time printed, it lasts the fight.
        val time = forSomeTime.find(sentence)
        val count = time?.groups?.get(1)
        val minutes = if (!count.isNullOrEmpty()) count.toDouble() * (if (time.groupValues[2].lowercase() == "hour") 60 else 1) else 1.0
        val stated = stateLead.replace(sentence, "")
        // Swallowing replaces the grapple, and "no longer has the Grappled condition" lets go of it too.
        val released = releasing.findAll(stated).map { match ->
            mapping("kind" to "removeCondition".text, "condition" to (match.groups[1] ?: match.groups[2] ?: match.groups[3] ?: "").lowercase().text)
        }.toList()
        val held = releasing.replace(stated, "")
        released + hasConditions.findAll(held).toList().flatMap { match ->
            val after = afterCondition.split(held.sliced(match.range.last + 1)).firstOrNull().orEmpty()
            val limit = limitOn(held.sliced(0, match.range.first)) ?: limitOn(after)
            val conditions = conditionList.split(match.groupValues[1]).mapNotNull { conditionOf(it) }
            if (conditions.isEmpty()) return@flatMap emptyList()
            if (limit != null || (whileHeld != null && parent?.kind != "applyCondition")) {
                left += limit ?: "another condition"
                return@flatMap emptyList()
            }
            val largest = largestIn(held.sliced(0, match.range.first) + after) ?: inherited
            conditions.map { condition ->
                val duration = when {
                    parent?.kind == "applyCondition" -> parent["duration"] ?: Value.Null
                    !edge.isNullOrEmpty() -> mapping("until" to until.text)
                    else -> mapping("minutes" to minutes.number)
                }
                val effect = mapping(
                    "kind" to "applyCondition".text,
                    "condition" to condition.text,
                    largest?.let { "maxSize" to it.text },
                    "duration" to duration,
                    "repeatSave" to repeatSave.flag,
                    "endsOnDamage" to (endsOnDamage || (wakes && condition == "unconscious")).flag,
                )
                applied[condition] = effect
                effect
            }
        }
    }
}

private val totalCover = JsRegex("""\bhas (?:Total|Half|Three-Quarters) Cover against [^,]*""", "gi")
private val AMOUNT = """(?:\d+ \(\d+d\d+(?:\s*[+−–-]\s*\d+)?\)|\d+) (?:$DAMAGE_TYPE_WORDS) damage"""
private val damageEachTurn = JsRegex("""^(.*?)\btakes? ($AMOUNT(?: plus $AMOUNT)*) at the (start|end) of each of [^.]*?\bturns\b""", "i")

/**
 * Damage the target takes at the start or end of each of its turns while the effect lasts, ticking on its own turns;
 * where any is read, the ongoing effect [left] told is no longer left out.
 */
internal fun ongoingDamage(text: String, left: MutableList<String>): List<Value> {
    val effects = sentencesOf(text).flatMap { sentence ->
        val stated = stateLead.replace(sentence, "")
        val match = damageEachTurn.find(stated)
        // Cover against attacks from outside is part of being swallowed, not a condition on the damage.
        val lead = totalCover.replace(match?.groups?.get(1).orEmpty(), "")
        val whileHeld = whileCondition.find(sentence)?.groups?.get(1)?.takeIf { it.isNotEmpty() }
        val held = whileHeld == null || JsRegex("""\bhas the (?:\w+ and )?$whileHeld conditions?\b""", "i").test(text)
        if (match == null || limitOn(lead) != null || !held) return@flatMap emptyList()
        val damage = damageIn(match.groupValues[2], mutableListOf())
        if (damage.isEmpty()) {
            emptyList()
        } else {
            listOf(
                mapping(
                    "kind" to "modifier".text,
                    "modifier" to mapping(
                        "kind" to "lingeringDamage".text,
                        "when" to (if (match.groupValues[3].lowercase() == "end") "turnEnd" else "turnStart").text,
                        "damage" to Value.Sequence(damage),
                        "once" to false.flag,
                    ),
                    "duration" to mapping("minutes" to 1.number),
                ),
            )
        }
    }
    // What would have been left out is now in.
    if (effects.isNotEmpty()) left.removeAll { it == "an ongoing effect" }
    return effects
}
