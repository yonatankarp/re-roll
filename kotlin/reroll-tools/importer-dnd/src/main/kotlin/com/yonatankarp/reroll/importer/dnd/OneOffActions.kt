package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// Actions and Bonus Actions one creature or a few have, read from their own wording.

// Actions a grid fight never needs: telepathy, reading minds and emotions, objects, travel between planes or through
// trees, heights, lights it lights itself with, and Tool checks.
private val NO_COMBAT_ACTION = JsRegex(
    "^(?:Rapport Spores|Animating Spores|Heart Sight|Destroy Metal|Weird Insight|Chime|Ethereal Stride|Fluid Form|" +
        "Vow of Revenge|Ignited Illumination|Float|Ascend|Swoop|Tree Stride)$",
)
private val COST = mapOf("actions" to "action", "bonus actions" to "bonusAction")

private val carriesWilling = JsRegex("""^[^.]+ enters the space of a willing\b""")
private val rechargeLabel = JsRegex("""\(Recharge (\d)""")
private val perDayLabel = JsRegex("""\((\d+)/Day\b""")
private val moves = JsRegex(
    """^(?:While underwater, )?[^.]+? (?:moves|swims) up to (half )?its (?:\w+ )?Speed(?: straight toward an enemy it can see)?( without provoking Opportunity Attacks)?\.(.*)$""",
)
private val takesDash = JsRegex("""^[^.]+ takes the Dash action\.?$""")
private val takesDashAndDisengage = JsRegex("""^[^.]+ takes the Dash and Disengage actions\.?$""")
private val rampage = JsRegex("""^Immediately after dealing damage to a creature that (?:is|was) already Bloodied, [^.]+? makes one ([^.]+?) attack\.?$""")
private val incites = JsRegex(
    """^[^.]+ targets another creature it can see within (\d+) feet of itself that has the [^.]+\. The target can take a Reaction to make one melee attack\.?$""",
)
private val reels = JsRegex(
    """^[^.]+ pulls (one|each) creature (?:within (\d+) feet of itself )?(?:that is )?(Restrained|Grappled|grappled) by (?:it|its [^.]+?) up to (\d+) feet straight toward (?:it|itself)\.?$""",
)
private val animatesMany = JsRegex(
    """^[^.]+ magically animates (?:up to )?(one or two|\w+) [^.]+? it can see within (\d+) feet of itself\. Each [^.]+ uses the [^.]+ stat block, except\b[^.]*\blacks this action\b""",
)
private val animatesOne = JsRegex("""^[^.]+ magically animates [^.]+ that becomes an? (\w+) in an unoccupied space within (\d+) feet of\b""")
private val deathTouch = JsRegex(
    """^[^.]+ touches one creature within (\d+) feet\. If the creature has (\d+) Hit Points or fewer, it dies\. Otherwise, it takes (\d+ \(\d+d\d+(?: \+ \d+)?\)) (\w+) damage\.?$""",
)
private val darkness = JsRegex(
    """^Magical Darkness fills a (\d+)-foot Emanation originating from [^.]+\. This effect lasts while [^.]+ maintains Concentration on it, up to (\d+) minutes\b""",
)
private val blindsight = JsRegex("""^[^.]+ gains Blindsight to a range of (\d+) feet\..*?\blasts for (\d+) minutes?\b""", "s")
private val intensifies = JsRegex(
    """^Each creature with the (\w+) condition within a (\d+)-foot Emanation originating from [^.]+ takes (\d+ \(\d+d\d+(?: \+ \d+)?\)) (\w+) damage\.?$""",
)
private val strikesTheCursed = JsRegex("""^Each creature cursed by [^.]+? and within (\d+) feet of it takes (\d+ \(\d+d\d+(?: \+ \d+)?\)) (\w+) damage\.?$""")
private val recuperates = JsRegex("""^[^.]+ shape-shifts into [^.]+? and regains (\d+ \(\d+d\d+(?: \+ \d+)?\)) Hit Points\b""")
private val chosenType = JsRegex("""\bdamage of the type chosen for the ([^.]+?) trait\b""")
private val etherealStep = JsRegex("""^[^.]+ teleports from the Material Plane to the Ethereal Plane or vice versa\.?$""")
private val reverts = JsRegex(
    """\bWhen [^.]+ reverts to (?:her|his|its) true form, each creature in a (\d+)-foot Emanation originating from [^.]+ is subjected to the following effect\. (\w+ Saving Throw: DC \d+)(?: \([^)]*\))?\. (Failure: .*)$""",
    "s",
)
private val stepsInOrder = JsRegex("""^(.*?):\s*(•\s*First\b.*)$""", "s")

private fun dashAndDisengage(): Value.Mapping = automaticOf(listOf(mapping("kind" to "dash".text), mapping("kind" to "disengage".text)))

/**
 * The one-of-a-kind action or Bonus Action [label] names in [section], read from [text]: [known] are the stat block's
 * actions already read, [speed] its walking Speed and [block] its whole text, for a choice a trait makes. Null where
 * none of its wording is known.
 */
fun oneOffAction(
    label: String,
    text: String,
    section: String,
    known: List<Value>,
    readers: Readers,
    speed: Double,
    block: String,
): OneOff? {
    val name = nameOfLabel(label)
    // Carrying a willing friend about is no fight's business either.
    if (NO_COMBAT_ACTION.test(name) || carriesWilling.test(text)) return OneOff(emptyList(), emptyList(), listOf("no combat use: $label"))
    val recharge = rechargeLabel.find(label)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() }
    val perDay = perDayLabel.find(label)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() }
    val resource = "${if (perDay != null) "day" else "recharge"}:${slugOf(name)}"
    val cost = Value.Sequence(listOfNotNull(COST[section]?.text, mapping("resource" to resource.text).takeIf { recharge != null || perDay != null }))
    val limits = listOfNotNull(recharge?.let { "recharge" to it.toDouble().number }, perDay?.let { "perDay" to it.toDouble().number })
    val notes = mutableListOf<String>()
    fun one(targeting: Value, resolution: Value, extra: List<Pair<String, Value>> = emptyList()) = OneOff(
        listOf(
            Value.Mapping(
                listOf("name" to name.text) + limits +
                    listOf("activation" to Value.Mapping(listOf("cost" to cost) + extra + listOf("targeting" to targeting, "resolution" to resolution))),
            ),
        ),
        emptyList(),
        notes,
    )
    fun passive(item: Value.Mapping) = OneOff(emptyList(), listOf(item), notes)

    // Moves, "moves up to half its Swim Speed without provoking Opportunity Attacks" and the like, as a Dash.
    val moved = moves.find(text)
    val underwater = text.startsWith("While underwater")
    // As an action it is the Dash and Disengage actions in one.
    if (section == "actions" && moved != null && !moved.groups[2].isNullOrEmpty() && moved.groups[1].isNullOrEmpty() && recharge == null && perDay == null) {
        if (underwater) notes += "partial: $name: left out needing water"
        return one(SELF_TARGET, dashAndDisengage())
    }
    if (section == "bonus actions" && moved != null && recharge == null && perDay == null) {
        if (underwater) notes += "partial: $name: left out needing water"
        if (moved.groupValues[3].trimmed().isNotEmpty()) notes += "partial: $name: left out what follows it"
        return passive(
            mapping(
                "kind" to "bonusTactics".text,
                "tactics" to sequence("dash".text),
                ("half" to true.flag).takeIf { !moved.groups[1].isNullOrEmpty() },
                ("safe" to true.flag).takeIf { !moved.groups[2].isNullOrEmpty() },
            ),
        )
    }
    // "It takes the Dash action." with a label that limits it.
    if (section == "bonus actions" && takesDash.test(text)) {
        notes += "partial: $name: left out what it requires"
        return passive(mapping("kind" to "bonusTactics".text, "tactics" to sequence("dash".text)))
    }
    if (takesDashAndDisengage.test(text)) return one(SELF_TARGET, dashAndDisengage())
    // One attack after it damages a creature already Bloodied.
    val rampaged = rampage.find(text)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() }
    val bite = rampaged?.let { attack -> known.filterIsInstance<Value.Mapping>().firstOrNull { it.textAt("name") == attack } }
    val biteActivation = bite?.get("activation") as? Value.Mapping
    val biteResolution = biteActivation?.get("resolution")
    if (biteActivation != null && biteResolution?.kind == "attack") {
        notes += "partial: $name: left out its move of half its Speed"
        val targeting = ((biteActivation["targeting"] as? Value.Mapping) ?: mapping()).with("bloodied" to true.flag)
        return one(targeting, biteResolution, listOf("afterAction" to true.flag))
    }
    // An ally that may make one melee attack as a reaction.
    incites.find(text)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() }?.let { feet ->
        return one(
            mapping("creatures" to 1.number, "range" to feet.toDouble().number, "side" to "ally".text),
            automaticOf(listOf(mapping("kind" to "reactionAttack".text))),
        )
    }
    val slaying = slayingSave(text)
    if (slaying != null) {
        slaying.left.forEach { notes += "partial: $name: left out $it" }
        return one(slaying.targeting, slaying.resolution)
    }
    // Temporary Hit Points for itself, or for itself or an ally, with what comes with them.
    val boon = boonOf(text)
    if (boon != null) {
        boon.left.forEach { notes += "partial: $name: left out $it" }
        return one(boon.targeting, automaticOf(boon.effects))
    }
    val unseen = invisibleOf(text)
    if (unseen != null) {
        unseen.left.forEach { notes += "partial: $name: left out $it" }
        return one(SELF_TARGET, automaticOf(listOf(unseen.effect)))
    }
    // Pulling one creature or each that its hold keeps toward itself.
    val reel = reels.find(text)
    val reeled = conditionOf(reel?.groups?.get(3))
    if (reel != null && reeled != null) {
        return one(
            mapping(
                "creatures" to (if (reel.groupValues[1] == "one") 1 else 6).number,
                "range" to (reel.groups[2] ?: reel.groupValues[4]).toDouble().number,
                "side" to "enemy".text,
                "targetConditions" to sequence(reeled.text),
            ),
            automaticOf(listOf(mapping("kind" to "forcedMove".text, "feet" to reel.groupValues[4].toDouble().number, "direction" to "toward".text))),
        )
    }
    // Animating some of what is round it, each lacking this action.
    val animates = animatesMany.find(text)
    if (animates != null) {
        notes += "partial: $name: left out its end when the animator dies"
        val count = if (animates.groupValues[1] == "one or two") 2.0 else countOf(animates.groups[1]) ?: 1.0
        return one(
            SELF_TARGET,
            automaticOf(
                listOf(
                    mapping(
                        "kind" to "animate".text,
                        "count" to count.number,
                        "range" to animates.groupValues[2].toDouble().number,
                        "lacks" to sequence(name.text),
                    ),
                ),
            ),
        )
    }
    // Animating one creature of a stat block beside it.
    val animated = animatesOne.find(text)
    if (animated != null && animated.groupValues[1].isNotEmpty()) {
        return one(
            SELF_TARGET,
            automaticOf(
                listOf(
                    mapping(
                        "kind" to "animate".text,
                        "monster" to "monster-manual:monster/${animated.groupValues[1].lowercase()}".text,
                        "count" to 1.number,
                        "range" to animated.groupValues[2].toDouble().number,
                        "lacks" to sequence(),
                    ),
                ),
            ),
        )
    }
    // A touch that kills a creature with few enough Hit Points and otherwise damages it.
    val death = deathTouch.find(text)
    val deathType = damageTypeOf(death?.groups?.get(4))
    if (death != null && death.groupValues[3].isNotEmpty() && deathType != null) {
        return one(
            mapping("creatures" to 1.number, "range" to death.groupValues[1].toDouble().number, "side" to "enemy".text),
            automaticOf(
                listOf(mapping("kind" to "slay".text, "hpAtMost" to death.groupValues[2].toDouble().number)),
                listOf(mapping("amount" to amountIn(death.groupValues[3]), "type" to deathType.text)),
            ),
        )
    }
    // Magical Darkness round itself while it concentrates.
    val dark = darkness.find(text)
    if (dark != null) {
        return one(
            SELF_TARGET,
            automaticOf(
                listOf(
                    mapping(
                        "kind" to "zone".text,
                        "zone" to "darkness".text,
                        "radius" to dark.groupValues[1].toDouble().number,
                        "duration" to mapping("concentration" to true.flag, "minutes" to dark.groupValues[2].toDouble().number),
                        "follows" to true.flag,
                    ),
                ),
            ),
        )
    }
    // Blindsight for a while: seeing what hides.
    val sight = blindsight.find(text)
    if (sight != null) {
        notes += "partial: $name: left out seeing through thin walls and its end when Blinded"
        return one(
            SELF_TARGET,
            automaticOf(
                listOf(
                    mapping(
                        "kind" to "modifier".text,
                        "modifier" to mapping("kind" to "sense".text, "sense" to "blindsight".text, "feet" to sight.groupValues[1].toDouble().number),
                        "duration" to mapping("minutes" to sight.groupValues[2].toDouble().number),
                    ),
                ),
            ),
        )
    }
    // Damage to each creature round it that has a condition.
    val intensify = intensifies.find(text)
    val intensified = conditionOf(intensify?.groups?.get(1))
    val intensifyType = damageTypeOf(intensify?.groups?.get(4))
    if (intensify != null && intensify.groupValues[3].isNotEmpty() && intensified != null && intensifyType != null) {
        return one(
            mapping(
                "area" to mapping("shape" to "emanation".text, "radius" to intensify.groupValues[2].toDouble().number),
                "range" to "self".text,
                "side" to "enemy".text,
                "targetConditions" to sequence(intensified.text),
            ),
            automaticOf(emptyList(), listOf(mapping("amount" to amountIn(intensify.groupValues[3]), "type" to intensifyType.text))),
        )
    }
    // Damage to each creature its curse marked within reach.
    val strike = strikesTheCursed.find(text)
    val strikeType = damageTypeOf(strike?.groups?.get(3))
    val curser = known.firstOrNull(::placesAMark) as? Value.Mapping
    if (strike != null && strike.groupValues[2].isNotEmpty() && strikeType != null && curser != null) {
        return one(
            mapping(
                "area" to mapping("shape" to "emanation".text, "radius" to strike.groupValues[1].toDouble().number),
                "range" to "self".text,
                "side" to "enemy".text,
                "afflicted" to (curser["name"] ?: Value.Null),
            ),
            automaticOf(emptyList(), listOf(mapping("amount" to amountIn(strike.groupValues[2]), "type" to strikeType.text))),
        )
    }
    // A change of shape that heals.
    recuperates.find(text)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() }?.let { healed ->
        notes += "partial: $name: left out the shape it takes"
        return one(SELF_TARGET, automaticOf(listOf(mapping("kind" to "heal".text, "amount" to amountIn(healed)))))
    }
    // "damage of the type chosen for the Draconic Origin trait": the first type that trait offers.
    val chosen = chosenType.find(text)
    val offered = chosen?.let { JsRegex("""${it.groupValues[1]}\. [^\n]*?\(DM[’']s choice\): (\w+)""").find(block)?.groupValues?.get(1)?.takeIf { type -> type.isNotEmpty() } }
    if (chosen != null && offered != null) {
        val left = mutableListOf<String>()
        val parsed = readers.save.read(text.replaceFirst(chosen.value, "$offered damage"), left)
        if (parsed != null) {
            notes += "partial: $name: left out the other types, as $offered is chosen"
            left.distinct().forEach { notes += "partial: $name: left out $it" }
            return one(parsed.targeting, parsed.resolution)
        }
    }
    // A step into the Ethereal Plane and back where it wants: a teleport as far as it walks.
    if (etherealStep.test(text) && speed > 0) {
        notes += "partial: $name: left out its time out of reach on the Ethereal Plane"
        return one(SELF_TARGET, automaticOf(listOf(mapping("kind" to "teleport".text, "feet" to speed.number, "movement" to 0.number))))
    }
    // A form whose end frightens those near: the fear comes when the action is taken.
    val reverted = reverts.find(text)
    if (reverted != null) {
        val left = mutableListOf<String>()
        val parsed = readers.save.read(
            "${reverted.groupValues[2]}, each creature in a ${reverted.groupValues[1]}-foot Emanation originating from it. ${reverted.groupValues[3]}",
            left,
        )
        if (parsed != null) {
            notes += "partial: $name: left out the form and its Charm Person, as the fear of its end comes when it's taken"
            left.distinct().forEach { notes += "partial: $name: left out $it" }
            return one(parsed.targeting, parsed.resolution)
        }
    }
    val more = particularAction(name, text, known, readers, speed)
    if (more != null) {
        more.left.forEach { notes += "partial: $name: left out $it" }
        val actions = more.actions.mapIndexed { index, item ->
            val activation = (item["activation"] as? Value.Mapping) ?: mapping()
            Value.Mapping(
                listOf("name" to (if (index == 0) name else "$name (${index + 1})").text) + limits + item.entries +
                    listOf("activation" to Value.Mapping(listOf("cost" to cost) + activation.entries)),
            )
        }
        return OneOff(actions, emptyList(), notes)
    }
    // First, Second and Third uses: one use each, taken in any order, as their order is not kept.
    val steps = stepsInOrder.find(text)
    if (steps != null && perDay != null) {
        val options = optionsOf(steps.groupValues[2])
        val parsed = options.mapNotNull { step ->
            val left = mutableListOf<String>()
            val item = readers.save.read(step.text, left)
            left.distinct().forEach { notes += "partial: ${step.name}: left out $it" }
            item?.let { step to it }
        }
        if (parsed.size == options.size && parsed.size > 1) {
            return OneOff(
                parsed.map { (step, item) ->
                    mapping(
                        "name" to step.name.text,
                        "perDay" to 1.number,
                        "activation" to mapping(
                            "cost" to sequence((COST[section] ?: "").text, mapping("resource" to "day:${slugOf(step.name)}".text)),
                            "targeting" to item.targeting,
                            "resolution" to item.resolution,
                        ),
                    )
                },
                emptyList(),
                notes,
            )
        }
    }
    // A roll for one of several effects, each its own action picked at random.
    rolledOptions(name, text, cost, limits, readers)?.let { return it }
    // Options of a save's failure, the monster's choice, each an action of its own sharing the recharge.
    return chosenOptions(name, text, cost, limits, readers)
}
