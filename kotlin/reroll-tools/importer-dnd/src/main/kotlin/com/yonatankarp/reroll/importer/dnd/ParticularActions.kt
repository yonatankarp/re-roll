package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

/** Actions read from wording too much its own for any general reader, each without its cost, and what is left out. */
internal class ParticularActions(val actions: List<Value.Mapping>, val left: List<String>)

private const val DICE = """\d+ \(\d+d\d+(?: [+−-] \d+)?\)"""

private fun damaged(printed: String, type: String): Value.Mapping = mapping("amount" to amountIn(printed), "type" to type.text)

private fun saveOf(ability: String, dc: String, onFail: List<Value>): Value.Mapping = mapping(
    "kind" to "save".text,
    "ability" to ability.text,
    "dc" to mapping("base" to dc.toDouble().number, "add" to sequence()),
    "damage" to sequence(),
    "onSuccessDamage" to "none".text,
    "onFail" to Value.Sequence(onFail),
    "onSuccess" to sequence(),
)

private fun heldCondition(condition: String, duration: Value, repeatSave: Boolean = false): Value.Mapping = mapping(
    "kind" to "applyCondition".text,
    "condition" to condition.text,
    "duration" to duration,
    "repeatSave" to repeatSave.flag,
    "endsOnDamage" to false.flag,
)

private fun lingering(damage: Value.Mapping, duration: Value): Value.Mapping = mapping(
    "kind" to "modifier".text,
    "modifier" to mapping("kind" to "lingeringDamage".text, "when" to "turnStart".text, "damage" to sequence(damage), "once" to false.flag),
    "duration" to duration,
    "repeatSave" to true.flag,
)

/** Whether a known action's resolution places a mark, which an action aimed at the marked looks for. */
internal fun placesAMark(action: Value): Boolean =
    ((action as? Value.Mapping)?.get("activation") as? Value.Mapping)?.get("resolution")?.let { "\"mark\"" in jsonText(it) } ?: false

private val possesses = JsRegex(
    """\braises a [^.]*?corpse within \d+ feet of itself and possesses it\..*?\bgains (\d+) Temporary Hit Points, and its statistics are the same, except its Speed increases to (\d+) feet\b""",
    "s",
)
private val direWound = JsRegex(
    """^(.*?Hit: [^.]*?damage) and the target receives a [^.]*wound[^.]*\. While the target is wounded, its speed is reduced by (\d+) feet, and it loses (\d+ \((\d+d\d+)\)) Hit Points at the start of each of its turns\. The wound closes after (\d+) minutes?\b""",
    "s",
)
private val bolsters = JsRegex(
    """^[^.]+ chooses up to (\w+) allies within (\d+) feet\. Each target that can hear [^.]+ has [^.]+ choice of \(A\) Advantage on the next attack roll it makes before the end of its next turn or \(B\) Resistance to (.+?) damage until the end of its next turn\.?$""",
)
private val rallies = JsRegex(
    """^[^.]+ chooses up to (\w+) allies within (\d+) feet\. Each target that can hear [^.]+ can take a Reaction to move up to its Speed without provoking Opportunity Attacks\.?$""",
)
private val chosenVulnerability = JsRegex(
    """^[^.]+ chooses a damage type\. (.*?Failure: The target is cursed\.) Until the curse ends, the target has Vulnerability to the chosen damage type\.""",
    "s",
)
private val marks = JsRegex(
    """^[^.]+ magically marks one creature it can see within (\d+) feet\. The mark lasts for (\d+) hours?\b.*?\bhas Advantage on attack rolls against the target\b""",
    "s",
)
private val antimagicWave = JsRegex(
    """\bemits an antimagic wave in a (\d+)-foot Cone\. Until the start of [^.]+ next turn, that area acts as an Antimagic Field spell\b""",
)
private val imprisons = JsRegex(
    """^[^.]+ targets one creature of its size or smaller in its space\. The target must succeed on a DC (\d+) (\w+) saving throw or be imprisoned\b""",
)
private val strandAttack = JsRegex(
    """^(?:Melee|Ranged) Weapon Attack: \+(\d+) to hit, (?:reach|range) (\d+) ft\.[^.]*\. Hit: The target is grappled \(escape DC \d+\)\.""",
)
private val swallowedFromAfar = JsRegex(
    """^(\w+) Saving Throw: DC (\d+), each creature in a (\d+)-foot Cone\. Failure: The target is teleported inside [^.]+ space and swallowed\.""",
)
private val engulfsAsItMoves = JsRegex(
    """^[^.]+ moves up to its Speed and can move through the spaces of [^.]+\. (\w+) Saving Throw: DC (\d+), each creature or object whose space [^.]+\. Failure: The target is engulfed\..*?\btakes ($DICE) (\w+) damage at the start of each of its turns, is suffocating, has the Restrained condition, and repeats the save\b""",
    "s",
)
private val possessesTheBloodied = JsRegex(
    """^(\w+) Saving Throw: DC (\d+), one Bloodied creature within (\d+) feet\. [^.]* automatically succeed on this save\. Failure: The target is possessed by\b""",
)
private val whirlwind = JsRegex(
    """^[^.]+ conjures a whirlwind at a point it can see within (\d+) feet\. The whirlwind fills a (\d+)-foot-radius\b.*?(\w+) Saving Throw: DC (\d+)\b[^.]*\. Failure: While in the whirlwind, the target has the Restrained condition\b""",
    "s",
)
private val pounding = JsRegex("""\bAt the start of each of its turns, the Restrained target takes ($DICE) (\w+) damage\b""")
private val stench = JsRegex(
    """^(\w+ Saving Throw: DC \d+, [^.]+?\.) Failure: The target is coated in [^,]+, exudes a stench for 1d4 hours, and has the Poisoned condition while the stench lasts\.""",
)
private val graft = JsRegex(
    """^(\w+ Saving Throw: DC \d+), one Medium or Small creature ([^.]+?)\. Failure: The target is pulled into [^.]+ and becomes grafted to its body\..*?While grafted, the target has the Restrained condition and Disadvantage on (\w+) saving throws\.""",
    "s",
)
private val drainsTheHeld = JsRegex("""^[^.]+ deals ($DICE) (\w+) damage to one creature it is physically attached to\b""", "i")

/** The actions [text] reads as, each without its cost; null where its wording is none of these. */
internal fun particularAction(name: String, text: String, actions: List<Value>, readers: Readers, speed: Double): ParticularActions? {
    val left = mutableListOf<String>()
    fun done(targeting: Value, resolution: Value.Mapping) =
        ParticularActions(listOf(mapping("activation" to mapping("targeting" to targeting, "resolution" to resolution))), left)

    // A corpse raised and possessed: Temporary Hit Points and a faster Speed while it lasts.
    val possess = possesses.find(text)
    if (possess != null) {
        left += listOf("needing a corpse", "the possession's end")
        return done(
            SELF_TARGET,
            automaticOf(
                listOf(
                    mapping("kind" to "tempHp".text, "amount" to flat(possess.groupValues[1].toDouble())),
                    mapping(
                        "kind" to "modifier".text,
                        "modifier" to mapping("kind" to "bonus".text, "to" to "speed".text, "amount" to flat(maxOf(0.0, possess.groupValues[2].toDouble() - speed))),
                        "duration" to mapping("text" to "while it possesses the corpse".text),
                    ),
                ),
            ),
        )
    }
    // A hit that leaves a wound: a slower Speed and Hit Points lost each turn, for a while.
    val wound = direWound.find(text)
    if (wound != null) {
        val parsed = readers.attack.read("${wound.groupValues[1]}.", left)
        if (parsed != null && parsed.resolution.kind == "attack") {
            left += "closing the wound with a check or healing"
            val lasting = mapping("minutes" to wound.groupValues[5].toDouble().number)
            val resolution = parsed.resolution.with(
                "onHit" to Value.Sequence(
                    parsed.resolution.itemsAt("onHit") + listOf(
                        mapping(
                            "kind" to "modifier".text,
                            "modifier" to mapping("kind" to "bonus".text, "to" to "speed".text, "amount" to flat(wound.groupValues[2].toDouble()), "subtract" to true.flag),
                            "duration" to lasting,
                        ),
                        // Hit Points lost are taken as Necrotic damage, which few creatures resist.
                        mapping(
                            "kind" to "modifier".text,
                            "modifier" to mapping(
                                "kind" to "lingeringDamage".text,
                                "when" to "turnStart".text,
                                "damage" to sequence(mapping("amount" to mapping("dice" to (wound.groups[4] ?: "1d10").text), "type" to "necrotic".text)),
                                "once" to false.flag,
                            ),
                            "duration" to lasting,
                        ),
                    ),
                ),
            )
            val ranged = parsed.fields.numberAt("thrownRange")
            val normalRange = parsed.fields["thrownNormalRange"]
            // The throw has Disadvantage beyond its normal range.
            val thrown = if (normalRange != null) {
                resolution.with("attack" to ((resolution["attack"] as? Value.Mapping) ?: mapping()).with("normalRange" to normalRange))
            } else {
                resolution
            }
            val throwAction = ranged?.takeIf { it != 0.0 && !it.isNaN() }?.let {
                mapping(
                    "name" to "$name (ranged)".text,
                    "activation" to mapping(
                        "targeting" to ((parsed.targeting as? Value.Mapping) ?: mapping()).with("range" to it.number),
                        "resolution" to thrown,
                    ),
                )
            }
            return ParticularActions(
                listOf(mapping("activation" to mapping("targeting" to parsed.targeting, "resolution" to resolution))) + listOfNotNull(throwAction),
                left,
            )
        }
    }
    // A choice for each ally: Advantage on its next attack, or Resistance to some damage, until its next turn ends.
    val bolster = bolsters.find(text)
    if (bolster != null) {
        val targeting = mapping("creatures" to (countOf(bolster.groups[1]) ?: 1.0).number, "range" to bolster.groupValues[2].toDouble().number, "side" to "ally".text)
        val until = mapping("until" to "itsNextTurnEnd".text)
        return ParticularActions(
            listOf(
                mapping(
                    "activation" to mapping(
                        "targeting" to targeting,
                        "resolution" to automaticOf(
                            listOf(
                                mapping(
                                    "kind" to "modifier".text,
                                    "modifier" to mapping("kind" to "advantage".text, "on" to "attacks".text, "once" to true.flag),
                                    "duration" to until,
                                ),
                            ),
                        ),
                    ),
                ),
                mapping(
                    "name" to "$name (Resistance)".text,
                    "activation" to mapping(
                        "targeting" to targeting,
                        "resolution" to automaticOf(
                            damageTypesNamedIn(bolster.groupValues[3]).map { damage ->
                                mapping("kind" to "modifier".text, "modifier" to mapping("kind" to "resistance".text, "damage" to damage.text), "duration" to until)
                            },
                        ),
                    ),
                ),
            ),
            left,
        )
    }
    // Each ally may move as a reaction.
    val rally = rallies.find(text)
    if (rally != null) {
        left += "where they move, as each goes beside its nearest foe"
        return done(
            mapping("creatures" to (countOf(rally.groups[1]) ?: 1.0).number, "range" to rally.groupValues[2].toDouble().number, "side" to "ally".text),
            automaticOf(listOf(mapping("kind" to "reactionMove".text))),
        )
    }
    // A curse leaving Vulnerability to a chosen damage type: its own damage's type is chosen.
    val vulnerable = chosenVulnerability.find(text)
    if (vulnerable != null) {
        val own = actions.flatMap { action ->
            val resolution = ((action as? Value.Mapping)?.get("activation") as? Value.Mapping)?.get("resolution") as? Value.Mapping
            resolution?.takeIf { it["damage"] != null }?.itemsAt("damage").orEmpty()
        }.firstOrNull()?.let { (it as? Value.Mapping)?.get("type") }
        val parsed = readers.save.read(vulnerable.groupValues[1], left)
        if (parsed != null && parsed.resolution.kind == "save" && own != null && own != Value.Null) {
            left += "choosing the type, as its own damage's is chosen"
            return done(
                parsed.targeting,
                parsed.resolution.with(
                    "onFail" to Value.Sequence(
                        parsed.resolution.itemsAt("onFail") + mapping(
                            "kind" to "modifier".text,
                            "modifier" to mapping("kind" to "vulnerability".text, "damage" to own),
                            "duration" to mapping("text" to "until the curse ends".text),
                        ),
                    ),
                ),
            )
        }
    }
    // A mark that gives it Advantage on attacks against the marked, for hours.
    val marked = marks.find(text)
    if (marked != null) {
        left += "seeing it while it's Invisible"
        return done(
            mapping("creatures" to 1.number, "range" to marked.groupValues[1].toDouble().number, "side" to "enemy".text),
            automaticOf(
                listOf(
                    mapping(
                        "kind" to "modifier".text,
                        "modifier" to mapping("kind" to "advantage".text, "on" to "attacksAgainst".text, "casterOnly" to true.flag),
                        "duration" to mapping("minutes" to (marked.groupValues[2].toDouble() * 60).number),
                    ),
                ),
            ),
        )
    }
    // A cone where no spell works until its next turn.
    val antimagic = antimagicWave.find(text)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() }
    if (antimagic != null) {
        left += listOf("magic items and effects in it", "its hold on its own rays")
        return done(
            mapping("area" to mapping("shape" to "cone".text, "radius" to antimagic.toDouble().number), "range" to "self".text, "side" to "enemy".text),
            automaticOf(
                listOf(
                    mapping(
                        "kind" to "modifier".text,
                        "modifier" to mapping("kind" to "actionLimit".text, "spellFailure" to 100.number),
                        "duration" to mapping("until" to "yourNextTurnStart".text),
                    ),
                ),
            ),
        )
    }
    // A creature in its space imprisoned on a failed save.
    val prison = imprisons.find(text)
    val prisonAbility = prison?.groups?.get(2)?.let { abilityByName[it] }
    if (prison != null && prisonAbility != null) {
        left += "its release as a Bonus Action"
        return done(
            mapping("creatures" to 1.number, "range" to 5.number, "side" to "enemy".text),
            saveOf(
                prisonAbility,
                prison.groupValues[1],
                listOf(mapping("kind" to "modifier".text, "modifier" to mapping("kind" to "sealed".text), "duration" to mapping("text" to "until released".text))),
            ),
        )
    }
    // An older attack whose hit only grapples.
    val strand = strandAttack.find(text)
    if (strand != null) {
        left += listOf("its own escape DC", "attacking the strand")
        return done(
            mapping("creatures" to 1.number, "range" to strand.groupValues[2].toDouble().number, "side" to "enemy".text),
            mapping(
                "kind" to "attack".text,
                "attack" to mapping("type" to "weapon".text, "flatBonus" to strand.groupValues[1].toDouble().number),
                "damage" to sequence(mapping("amount" to flat(0.0), "type" to "bludgeoning".text)),
                "onHit" to sequence(heldCondition("grappled", mapping("text" to "until it escapes".text))),
                "onMiss" to sequence(),
            ),
        )
    }
    // Those in a cone who fail are taken inside it, out of any grapple and held as swallowed.
    val invited = swallowedFromAfar.find(text)
    val invitedAbility = invited?.groups?.get(1)?.let { abilityByName[it] }
    if (invited != null && invitedAbility != null) {
        return done(
            mapping("area" to mapping("shape" to "cone".text, "radius" to invited.groupValues[3].toDouble().number), "range" to "self".text, "side" to "enemy".text),
            saveOf(
                invitedAbility,
                invited.groupValues[2],
                listOf(mapping("kind" to "removeCondition".text, "condition" to "grappled".text), markOf("until it gets out")),
            ),
        )
    }
    // Engulfing those it moves through: held, damaged each turn and repeating the save.
    val engulf = engulfsAsItMoves.find(text)
    val engulfAbility = engulf?.groups?.get(1)?.let { abilityByName[it] }
    val engulfType = damageTypeOf(engulf?.groups?.get(4))
    if (engulf != null && engulf.groupValues[3].isNotEmpty() && engulfAbility != null && engulfType != null) {
        left += listOf("its move through creatures, as it engulfs those beside it", "suffocating")
        val lasting = mapping("text" to "while engulfed".text)
        return done(
            mapping("area" to mapping("shape" to "emanation".text, "radius" to 5.number), "range" to "self".text, "side" to "enemy".text),
            saveOf(
                engulfAbility,
                engulf.groupValues[2],
                listOf(
                    mapping("kind" to "removeCondition".text, "condition" to "grappled".text),
                    heldCondition("restrained", lasting, repeatSave = true),
                    lingering(damaged(engulf.groupValues[3], engulfType), lasting),
                ),
            ),
        )
    }
    // A Bloodied creature possessed on a failed save.
    val puppet = possessesTheBloodied.find(text)
    val puppetAbility = puppet?.groups?.get(1)?.let { abilityByName[it] }
    if (puppet != null && puppetAbility != null) {
        left += listOf("the possessor hiding in the body and moving it", "the types that succeed")
        return done(
            mapping("creatures" to 1.number, "range" to puppet.groupValues[3].toDouble().number, "side" to "enemy".text, "bloodied" to true.flag),
            saveOf(puppetAbility, puppet.groupValues[2], listOf(heldCondition("incapacitated", mapping("text" to "until the possession ends".text)))),
        )
    }
    // A whirlwind that restrains those in it, and may pound them each turn.
    val whirl = whirlwind.find(text)
    val whirlAbility = whirl?.groups?.get(3)?.let { abilityByName[it] }
    if (whirl != null && whirlAbility != null) {
        left += listOf("moving the whirlwind and carrying those inside", "catching those who walk in later")
        val pounded = pounding.find(text)
        val poundType = damageTypeOf(pounded?.groups?.get(2))
        val whirled = mapping("concentration" to true.flag, "minutes" to 1.number)
        val pound = if (pounded != null && pounded.groupValues[1].isNotEmpty() && poundType != null) {
            listOf(lingering(damaged(pounded.groupValues[1], poundType), whirled))
        } else {
            emptyList()
        }
        return done(
            mapping("area" to mapping("shape" to "sphere".text, "radius" to whirl.groupValues[2].toDouble().number), "range" to whirl.groupValues[1].toDouble().number, "side" to "enemy".text),
            saveOf(whirlAbility, whirl.groupValues[4], listOf(heldCondition("restrained", whirled, repeatSave = true)) + pound),
        )
    }
    // A stench: the target is Poisoned while it lasts, taken as an hour.
    val stenched = stench.find(text)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() }
    if (stenched != null) {
        val parsed = readers.save.read("$stenched Failure: The target has the Poisoned condition for 1 hour.", left)
        if (parsed != null) {
            left += "the stench round the target"
            return done(parsed.targeting, parsed.resolution)
        }
    }
    // A creature grafted to its body: Restrained, with Disadvantage on saves of one ability.
    val grafted = graft.find(text)
    val graftAbility = grafted?.groups?.get(3)?.let { abilityByName[it] }
    if (grafted != null && graftAbility != null) {
        val parsed = readers.save.read(
            "${grafted.groupValues[1]}, one Medium or smaller creature ${grafted.groupValues[2]}. Failure: The target has the Restrained condition.",
            left,
        )
        if (parsed != null && parsed.resolution.kind == "save") {
            left += listOf("pulling it in and its escape check", "healing when the grafted dies")
            val lasting = mapping("text" to "while grafted".text)
            return done(
                parsed.targeting,
                parsed.resolution.with(
                    "onFail" to sequence(
                        heldCondition("restrained", lasting),
                        mapping(
                            "kind" to "modifier".text,
                            "modifier" to mapping("kind" to "disadvantage".text, "on" to "saves".text, "ability" to graftAbility.text),
                            "duration" to lasting,
                        ),
                    ),
                ),
            )
        }
    }
    // Damage to the one it is attached to, which its marking action holds.
    val drains = drainsTheHeld.find(text)
    val drainType = damageTypeOf(drains?.groups?.get(2))
    val holder = actions.firstOrNull(::placesAMark) as? Value.Mapping
    if (drains != null && drains.groupValues[1].isNotEmpty() && drainType != null && holder != null) {
        left += listOf("its healing", "the types it can't feed on")
        return done(
            mapping("creatures" to 1.number, "range" to 5.number, "side" to "enemy".text, "afflicted" to (holder["name"] ?: Value.Null)),
            automaticOf(emptyList(), listOf(damaged(drains.groupValues[1], drainType))),
        )
    }
    return null
}
