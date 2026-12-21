package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// Traits that are areas: an aura acting on whoever starts or ends a turn in it or on everyone in it as the monster's
// turn ends, one that gives those in it Advantage or stops their healing, the light it sheds, a burst where it dies.

private val awakeWords = JsRegex(
    """\b(?:while|unless|provided) (?:it|he|she|they|the [^.,]+?) (?:doesn[’']t have|has) the Incapacitated condition\b|\bcan[’']t use this trait if (?:it|he|she|they) (?:has|have) the Incapacitated condition\b|\bdoesn[’']t function if [^.]+? has the Incapacitated condition\b""",
    "i",
)
private val sheds = JsRegex("""\bsheds Bright Light in a (\d+)-foot radius and Dim Light for an additional (\d+) feet\b""")
private val noHealingNear = JsRegex("""^Creatures within (\d+) feet of [^.]+? can[’']t regain Hit Points\.?$""")
private val presence = JsRegex(
    """^(?:(Undead) creatures|Creatures|Allies) of [^.]*?choice(?: \(excluding (?:itself|himself|herself)\))? in a (\d+)-foot Emanation originating from [^.]+? have Advantage on (attack rolls and saving throws|attack rolls|saving throws)(?: unless [^.]+? has the Incapacitated condition)?\.""",
)
private val ownPresence = JsRegex(
    """^While in a (\d+)-foot Emanation originating from (?:the )?[^.,]+?, (?:the )?[^.,]+? and (?:its|his|her) allies have Advantage on (attack rolls and saving throws)\b""",
)
private val burning = JsRegex(
    """^At the end of each of [^.]+? turns, each creature( of [^.]+? choice)? in an? (\d+)-foot Emanation originating from [^.]+? takes \d+ \((\d+d\d+)\) (\w+) damage(?: unless [^.]+? has the Incapacitated condition)?\.(.*)$""",
    "s",
)
private val slowing = JsRegex(
    """^(?:Creatures in a (\d+)-foot Emanation originating from [^.]+? have their Speeds halved while in the Emanation\.(?: The [^.]+? can designate creatures to be unaffected by the aura\.)?|Ground, air, and water in a (\d+)-foot Emanation originating from [^.]+? is Difficult Terrain\.(?: A creature that starts its turn in the Emanation takes \d+ \((\d+d\d+)\) (\w+) damage\.)?)$""",
)
private val bolsters = JsRegex(
    """^At the end of each of [^.]+? turns, each of (?:its|his|her) (\w+) allies in a (\d+)-foot Emanation originating from [^.]+? gains (\d+) Temporary Hit Points\.""",
)
private val deathBurst = JsRegex("""^The [^.]+? (?:explodes|bursts) when it dies\.\s*(.*)$""", "s")
private val bloodiedEach = JsRegex("""\beach Bloodied creature\b""")
private val turnInAura = JsRegex("""\b(any|each) (creature|enemy)\b[^.]*?\b(starts|ends) its turn in (?:an? (\d+)-foot Emanation|the (?:aura|area))""", "i")
private val endOfItsTurn = JsRegex("""\beach (creature)\b() in an? (\d+)-foot Emanation originating from [^.]+? at the end of [^.]+? turn\b""", "i")
private val leadTurn = JsRegex("""\b(a) (creature)\b that (starts|ends) its turn in (?:this|the) (?:aura|area)\b""", "i")
private val digitsOnly = JsRegex("""^\d+$""")
private val emanation = JsRegex("""\bin a (\d+)-foot Emanation\b""")
private val startsTurn = JsRegex("""\bstarts its turn\b""", "i")
private val endsTurn = JsRegex("""\bends its turn\b""", "i")
private val enemyWord = JsRegex("enemy", "i")

private fun auraOf(name: String, zone: String, radius: Double, area: Value.Mapping) =
    mapping("kind" to "aura".text, "name" to name.text, "zone" to zone.text, "radius" to radius.number, "area" to area)

private fun dealing(dice: String, type: String) =
    mapping("kind" to "automatic".text, "damage" to sequence(mapping("amount" to mapping("dice" to dice.text), "type" to type.lowercase().text)), "effects" to sequence())

/** The passives a trait that is an area reads as, each part of it left out told in [left]; null for any other trait. */
internal fun areaTrait(label: String, text: String, left: MutableList<String>): List<Value>? {
    val name = nameOfLabel(label)
    val awake = ("awake" to true.flag).takeIf { awakeWords.test(text) }
    val light = sheds.find(text)
    if (light != null) {
        val bright = jsNumber(light.groupValues[1])
        return listOf(auraOf(name, "light", bright, mapping()), auraOf(name, "dim", bright + jsNumber(light.groupValues[2]), mapping()))
    }
    noHealingNear.find(text)?.let { return listOf(auraOf(name, "area", jsNumber(it.groupValues[1]), mapping("noHealing" to true.flag))) }
    // An aura of Advantage for its allies, or for itself and its allies.
    val granted = presence.find(text) ?: ownPresence.find(text)
    if (granted != null) {
        val self = granted.value.startsWith("While")
        val type = if (self) null else granted.groups[1]
        val radius = if (self) granted.groups[1] else granted.groups[2]
        val rolls = (if (self) granted.groups[2] else granted.groups[3]).orEmpty()
        val grants = listOfNotNull(
            mapping("kind" to "advantage".text, "on" to "attacks".text).takeIf { "attack rolls" in rolls },
            mapping("kind" to "advantage".text, "on" to "saves".text).takeIf { "saving throws" in rolls },
        )
        return listOf(
            auraOf(
                name,
                "area",
                jsNumber(radius.orEmpty()),
                mapping(
                    "side" to "ally".text,
                    "grants" to Value.Sequence(grants),
                    type?.takeIf { it.isNotEmpty() }?.let { "creatureTypes" to sequence(it.lowercase().text) },
                    ("self" to true.flag).takeIf { self },
                    awake,
                ),
            ),
        )
    }
    // Damage to everyone close by as its turn ends.
    val burn = burning.find(text)
    if (burn != null) {
        if (burn.groupValues[5].trimmed().isNotEmpty()) left += "what else it does"
        return listOf(
            auraOf(
                name,
                "area",
                jsNumber(burn.groupValues[2]),
                mapping(
                    ("side" to "enemy".text).takeIf { !burn.groups[1].isNullOrEmpty() },
                    "when" to "ownerTurnEnd".text,
                    "resolution" to dealing(burn.groupValues[3], burn.groupValues[4]),
                    awake,
                ),
            ),
        )
    }
    // Ground that slows, maybe with damage for whoever starts its turn there.
    val slowed = slowing.find(text)
    if (slowed != null) {
        val halved = slowed.groups[1]
        val dice = slowed.groups[3]
        return listOf(
            auraOf(
                name,
                "area",
                jsNumber(halved ?: slowed.groups[2] ?: ""),
                Value.Mapping(
                    listOfNotNull(("side" to "enemy".text).takeIf { !halved.isNullOrEmpty() }, "difficult" to true.flag) +
                        if (!dice.isNullOrEmpty()) listOf("when" to "turnStart".text, "resolution" to dealing(dice, slowed.groupValues[4])) else emptyList(),
                ),
            ),
        )
    }
    // Temporary Hit Points for its allies of a kind as its turn ends.
    val bolster = bolsters.find(text)
    if (bolster != null) {
        return listOf(
            auraOf(
                name,
                "area",
                jsNumber(bolster.groupValues[2]),
                mapping(
                    "side" to "ally".text,
                    "creatureTypes" to sequence(bolster.groupValues[1].lowercase().text),
                    "when" to "ownerTurnEnd".text,
                    "resolution" to automaticOf(listOf(mapping("kind" to "tempHp".text, "amount" to flat(jsNumber(bolster.groupValues[3]))))),
                    awake,
                ),
            ),
        )
    }
    // A save where it falls.
    val burst = deathBurst.find(text)
    if (burst != null) {
        val parsed = parseSaveFrom(burst.groupValues[1], "", left) ?: return null
        val radius = ((parsed.targeting as? Value.Mapping)?.get("area") as? Value.Mapping)?.get("radius") ?: return null
        return listOf(mapping("kind" to "deathBurst".text, "name" to name.text, "radius" to radius, "resolution" to parsed.resolution))
    }
    guardingTrait(name, text, awake)?.let { return it }
    // A save for whoever starts or ends its turn in it, or for everyone in it as the monster's turn ends; one on the
    // Bloodied acts only on them.
    val bloodied = bloodiedEach.test(text)
    val at = saveStart.find(text)?.range?.first ?: -1
    val saving = bloodiedEach.replace(if (at >= 0) text.sliced(at) else "", "each creature")
    // A lead that names the turn before its save.
    val lead = if (at >= 0) text.sliced(0, at) else ""
    val turn = turnInAura.find(saving) ?: endOfItsTurn.find(saving) ?: leadTurn.find(lead) ?: return null
    val radius = jsNumber(
        turn.groups.getOrNull(4) ?: turn.groups[3]?.takeIf { digitsOnly.test(it) } ?: emanation.find(text)?.groups?.get(1) ?: "NaN",
    )
    if (radius == 0.0 || radius.isNaN()) return null
    val parsed = parseSaveFrom(saving, "", left)?.takeIf { it.resolution.kind == "save" } ?: return null
    val whenTaken = when {
        startsTurn.test(turn.value) -> "turnStart"
        endsTurn.test(turn.value) -> "turnEnd"
        else -> "ownerTurnEnd"
    }
    val resolution = parsed.resolution.with(
        "onFail" to Value.Sequence(speedless(theirTurns(parsed.resolution.itemsAt("onFail")), saving)),
        "onSuccess" to (parsed.resolution["onSuccess"] ?: Value.Null),
    )
    return listOf(
        auraOf(
            name,
            "area",
            radius,
            mapping(
                ("side" to "enemy".text).takeIf { enemyWord.test(turn.groups[2].orEmpty()) },
                ("bloodied" to true.flag).takeIf { bloodied },
                "when" to whenTaken.text,
                "resolution" to resolution,
                awake,
            ),
        ),
    )
}

private val speedStopped = JsRegex("""\bWhile [^.]+? in this way, its Speed is reduced to 0\b""")

// "While the creature is Charmed in this way, its Speed is reduced to 0": no walking while the condition lasts.
private fun speedless(effects: List<Value>, text: String): List<Value> {
    if (!speedStopped.test(text)) return effects
    val held = effects.firstOrNull { it.kind == "applyCondition" } as? Value.Mapping ?: return effects
    val duration = held["duration"]
    return effects + mapping(
        "kind" to "modifier".text,
        "modifier" to mapping("kind" to "actionLimit".text, "speed" to "none".text),
        "duration" to (if (duration is Value.Mapping) Value.Mapping(duration.entries) else duration ?: Value.Null),
        ("repeatSave" to true.flag).takeIf { held.isSet("repeatSave") },
    )
}

// "until the start of its next turn" in an aura's save is the target's turn, which the aura catches it on.
private fun theirTurns(effects: List<Value>): List<Value> = effects.map { effect ->
    val mapped = effect as? Value.Mapping
    val modifier = mapped?.get("modifier") as? Value.Mapping
    val turnsOn = mapped != null && (mapped.kind == "applyCondition" || (mapped.kind == "modifier" && modifier?.kind != "noHealing"))
    val until = (mapped?.get("duration") as? Value.Mapping)?.textAt("until")
    if (mapped != null && turnsOn && until == "yourNextTurnStart") mapped.with("duration" to mapping("until" to "itsNextTurnStart".text)) else effect
}

private val conditionBreak = JsRegex(""",\s*|\s+(?:and|or)\s+""")
private val bravery = JsRegex("""^Creatures of [^.]*?choice in a (\d+)-foot Emanation originating from [^.]+? have Immunity to the ([\w ,]+?) conditions? while there\.$""")
private val reasoned = JsRegex("""^Allies in a (\d+)-foot Emanation originating from [^.]+? have Advantage on saving throws to avoid or end the ([\w ,]+?) conditions?\.""")
private val hauntedZone = JsRegex(
    """^(${abilityByName.keys.joinToString("|")}) Saving Throw: DC (\d+), any creature that casts a spell while inside [^.]+? space\. Failure: The spell fails and is wasted\.$""",
)
private val explosiveCore = JsRegex(
    """^When [^.]+? is subjected to (\w+) damage, each creature in an? (\d+)-foot Emanation originating from [^.]+? takes \d+ \((\d+d\d+)\) (\w+) damage\.$""",
)
private val violence = JsRegex(
    """^At the end of each of [^.]+? turns, each creature( of [^.]+? choice)? in an? (\d+)-foot Emanation originating from [^.]+? suffers the following effect\.\s*(.*)$""",
    "s",
)
private val forcedAttack = JsRegex(
    """\s*Failure: The target takes a Reaction to make a melee attack roll against a creature within reach\. If no creature is within reach, the target takes \d+ \((\d+d\d+)\) (\w+) damage\.$""",
)
private val violenceSave = JsRegex("""^(\w+) Saving Throw: DC (\d+)\.""")
private val misty = JsRegex(
    """^While [^.]+? is in fog or mist, it has the (\w+) condition\. [^.]+? has the (\w+) condition while it is outside an area of fog or mist\.$""",
)

private fun conditionsOf(list: String): List<Value> =
    conditionBreak.split(list).map { it.orEmpty().trimmed().lowercase() }.filter { conditionOf(it) == it }.map { it.text }

// The one-off auras: immunity or Advantage for allies in it, a save that foils spells cast inside the creature's
// space, a burst when it takes damage of a type, a forced Reaction attack as its turn ends, and conditions in and out
// of fog. Null for any other trait.
private fun guardingTrait(name: String, text: String, awake: Pair<String, Value>?): List<Value>? {
    fun aura(radius: String, area: Value.Mapping): List<Value> = listOf(auraOf(name, "area", jsNumber(radius), area))
    bravery.find(text)?.let { brave ->
        return aura(
            brave.groupValues[1],
            mapping(
                "side" to "ally".text,
                "self" to true.flag,
                "grants" to Value.Sequence(conditionsOf(brave.groupValues[2]).map { mapping("kind" to "conditionImmunity".text, "condition" to it) }),
                awake,
            ),
        )
    }
    reasoned.find(text)?.let { reason ->
        return aura(
            reason.groupValues[1],
            mapping(
                "side" to "ally".text,
                "grants" to sequence(mapping("kind" to "advantage".text, "on" to "saves".text, "conditions" to Value.Sequence(conditionsOf(reason.groupValues[2])))),
                awake,
            ),
        )
    }
    // A creature takes one square, so "inside its space" is within 10 feet of it, as a Gargantuan creature's space.
    hauntedZone.find(text)?.let { haunted ->
        val ability = abilityByName[haunted.groupValues[1]] ?: return null
        return aura("10", mapping("foilsSpells" to mapping("ability" to ability.text, "dc" to jsNumber(haunted.groupValues[2]).number)))
    }
    explosiveCore.find(text)?.let { core ->
        return listOf(
            mapping(
                "kind" to "damageBurst".text,
                "name" to name.text,
                "damage" to sequence(core.groupValues[1].lowercase().text),
                "radius" to jsNumber(core.groupValues[2]).number,
                "resolution" to dealing(core.groupValues[3], core.groupValues[4]),
            ),
        )
    }
    val violent = violence.find(text)
    val effect = violent?.groupValues?.get(3).orEmpty()
    val save = violenceSave.find(effect)
    val saveAbility = save?.groups?.get(1)?.let { abilityByName[it] }
    if (violent != null && save != null && saveAbility != null && forcedAttack.test(effect)) {
        val forced = forcedAttack.find(effect)
        return aura(
            violent.groupValues[2],
            mapping(
                ("side" to "enemy".text).takeIf { !violent.groups[1].isNullOrEmpty() },
                "when" to "ownerTurnEnd".text,
                "resolution" to mapping(
                    "kind" to "save".text,
                    "ability" to saveAbility.text,
                    "dc" to mapping("base" to jsNumber(save.groupValues[2]).number, "add" to sequence()),
                    "damage" to sequence(),
                    "onSuccessDamage" to "none".text,
                    "onFail" to sequence(
                        mapping(
                            "kind" to "forcedAttack".text,
                            "otherwise" to sequence(
                                mapping(
                                    "amount" to mapping("dice" to forced?.groupValues?.get(1).orEmpty().text),
                                    "type" to forced?.groupValues?.get(2).orEmpty().lowercase().text,
                                ),
                            ),
                        ),
                    ),
                    "onSuccess" to sequence(),
                ),
                awake,
            ),
        )
    }
    misty.find(text)?.let {
        return listOf(
            mapping(
                "kind" to "fogBound".text,
                "inside" to Value.Sequence(conditionsOf(it.groupValues[1])),
                "outside" to Value.Sequence(conditionsOf(it.groupValues[2])),
            ),
        )
    }
    return null
}
