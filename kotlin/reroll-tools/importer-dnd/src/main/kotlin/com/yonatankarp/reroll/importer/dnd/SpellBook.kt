package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.CantripTier
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.value.numberText

/**
 * The spells a monster may cast, each made an action with the monster's own numbers, so play needs nothing a stat
 * block does not have: which spell a name is and what the rules make of it come from [rules].
 */
class SpellBook(private val rules: SpellRules) {
    /** Whether every spell [items] lists is one a fight never needs, so the entry is handled with no actions. */
    fun nothingToCast(items: List<String>): Boolean = items.isNotEmpty() && items.all { item ->
        val parts = partsOf(item)
        castBefore(parts.aside) || rules.spell(parts.name)?.let(::outOfCombat) == true
    }

    /**
     * The spell [item] names, cast with [use] and [caster]'s numbers, as an action; null with a note where it cannot
     * be. A spell the rules hold and left out because they play none of it or it does nothing in a fight is told in
     * [dropped].
     */
    fun spellAction(item: String, use: SpellUse, caster: Caster, notes: MutableList<String>, dropped: MutableList<String>): Value.Mapping? {
        val parts = partsOf(item)
        if (parts.name.isEmpty() || castBefore(parts.aside)) return null
        val spell = rules.spell(parts.name) ?: return null
        val spellName = spell.textAt("name").orEmpty()
        // A spell the rules mark for outside a fight, left out, has no combat use; any other they do not play is not
        // automated.
        val leftOut = "${if (outOfCombat(spell)) "no combat use" else "not automated"}: $spellName"
        val activation = (spell["activation"] as? Value.Mapping)?.let { marked(spell, it) } ?: return null.also { dropped += leftOut }
        // "(snakes only)" narrows a creature-type limit to a kind no type names, so the spell would reach more than the
        // book allows: it is left out.
        val targetsTypes = (activation["targeting"] as? Value.Mapping)?.get("creatureTypes") != null
        if (targetsTypes && kindOnly.test(parts.aside) && !selfOnly.test(parts.aside)) {
            notes += "partial: $spellName: left out, limited to a kind no creature type names"
            return null
        }
        val level = levelVersion.find(parts.aside)?.groups?.get(1)?.let(::jsNumber) ?: spell.numberAt("level") ?: Double.NaN
        val cost = activation.itemsAt("cost").filter { it != SLOT }
        // A reaction spell is kept only from a Reactions entry that casts it.
        val reacts = REACTION in use.cost
        val resolution = activation["resolution"] as? Value.Mapping ?: mapping()
        if ((activation["trigger"] != null || REACTION in cost) != reacts) return null
        if (!rules.doesSomething(resolution)) return null.also { dropped += leftOut }
        // A higher level the spell's data cannot express is cast at its own level.
        val higher = upcast(spell, activation, level)
        if (higher == null) notes += "partial: $spellName: left out its higher level"
        val grown = cantripGrown(spell, higher ?: activation, caster.level)
        val mod = caster.mod ?: 0.0
        val dc = caster.dc ?: (8 + mod)
        val numbered = withNumbers(limitedShape(chosenType(grown, parts.aside), parts.aside), dc, mod) as? Value.Mapping ?: mapping()
        val written = numbered["resolution"] as? Value.Mapping ?: mapping()
        return mapping(
            "name" to (spell["name"] ?: Value.Null),
            use.recharge?.takeIf { it != 0.0 && !it.isNaN() }?.let { "recharge" to it.number },
            use.perDay?.takeIf { it != 0.0 && !it.isNaN() }?.let { "perDay" to it.number },
            "activation" to numbered.with(
                "cost" to Value.Sequence(
                    (if (use.cost.isNotEmpty()) use.cost else cost) + listOfNotNull(use.resource?.takeIf { it.isNotEmpty() }?.let { mapping("resource" to it.text) }),
                ),
                "resolution" to if (written.kind == "attack") {
                    written.with("attack" to mapping("type" to "spell".text, "flatBonus" to (caster.toHit ?: (dc - 8)).number))
                } else {
                    written
                },
            ),
        )
    }

    // A cantrip of a caster whose level the block prints ("a 9th-level spellcaster") grown by its tier at that level, as
    // a character's is; a block that prints none casts it as written.
    private fun cantripGrown(spell: Value.Mapping, activation: Value.Mapping, casterLevel: Double?): Value.Mapping {
        val step = ((spell["cantrip"] as? Value.Mapping)?.get("perTier")) as? Value.Mapping
        val tier = casterLevel?.let { Level.parse(it.toInt()) }?.let(CantripTier::at)
        if (spell.numberAt("level") != 0.0 || step == null || tier == null || tier.upgrades == 0) return activation
        return rules.scaleActivation(activation, step, tier.upgrades.toDouble())
    }

    // "Fireball (level 5 version)": the spell as if cast with a higher slot, where its upcast says how; null where it
    // cannot say.
    private fun upcast(spell: Value.Mapping, activation: Value.Mapping, level: Double): Value.Mapping? {
        val times = level - (spell.numberAt("level") ?: Double.NaN)
        val step = ((spell["upcast"] as? Value.Mapping)?.get("perSlotLevel")) as? Value.Mapping
        if (times <= 0) return activation
        if (step == null) return null
        val targeting = activation["targeting"] as? Value.Mapping ?: mapping()
        if (step["addRadius"] != null) {
            val area = targeting["area"] as? Value.Mapping ?: return null
            val radius = (area.numberAt("radius") ?: Double.NaN) + (step.numberAt("addRadius") ?: Double.NaN) * times
            return activation.with("targeting" to targeting.with("area" to area.with("radius" to radius.number)))
        }
        if (step["addTargets"] != null) {
            if (targeting["creatures"] == null) return null
            val creatures = targeting.numberAt("creatures") ?: Double.NaN
            return activation.with("targeting" to targeting.with("creatures" to (creatures + (step.numberAt("addTargets") ?: Double.NaN) * times).number))
        }
        if (step["slotOnly"] != null || step["durations"] != null) return rules.scaleActivation(activation, step, times)
        // A flat step needs no dice to match.
        val addDice = step.textAt("addDice")
        if (addDice.isNullOrEmpty()) return rules.scaleActivation(activation, step, times)
        val resolution = activation["resolution"] as? Value.Mapping ?: mapping()
        val damage = if (resolution["damage"] != null) resolution.itemsAt("damage") else emptyList()
        val first = damage.firstOrNull() as? Value.Mapping
        val firstAmount = first?.get("amount") as? Value.Mapping
        val firstDice = firstAmount?.textAt("dice")
        if (first != null && firstAmount != null && !firstDice.isNullOrEmpty()) {
            val dice = moreDice(firstDice, addDice, times) ?: return null
            // Damage that lingers grows as a caster's slot grows it, unless only the first damage does.
            val riders = rules.scaleActivation(activation.with("resolution" to resolution.with("damage" to sequence())), step, times)
            val ridden = riders["resolution"] as? Value.Mapping ?: mapping()
            return riders.with(
                "resolution" to ridden.with("damage" to Value.Sequence(listOf(first.with("amount" to firstAmount.with("dice" to dice.text))) + damage.drop(1))),
            )
        }
        if (resolution.kind != "automatic") return null
        val effects = resolution.itemsAt("effects")
        val heal = effects.firstOrNull() as? Value.Mapping
        val healAmount = heal?.get("amount") as? Value.Mapping
        val healDice = healAmount?.textAt("dice")
        val dice = if (heal?.kind == "heal" && !healDice.isNullOrEmpty()) moreDice(healDice, addDice, times) else null
        if (heal == null || healAmount == null || dice == null) return null
        return activation.with("resolution" to resolution.with("effects" to Value.Sequence(listOf(heal.with("amount" to healAmount.with("dice" to dice.text))) + effects.drop(1))))
    }
}

// The rules mark a spell for outside a fight on the spell ("castingTime", "utility") or on its activation ("scene", true).
private fun outOfCombat(spell: Value.Mapping): Boolean =
    spell["outOfCombat"] != null || (spell["activation"] as? Value.Mapping)?.get("outOfCombat") != null

/**
 * A spell's [activation] as a monster's action writes it: marked for outside a fight as the activation marks it, or for a
 * scene ("scene", after its cost) where only the spell is marked, so it is kept for scenes between fights and plays in
 * none. A spell taken on a trigger, which the reader keeps only as a Reaction its trigger answers in a fight, is
 * unmarked.
 */
private fun marked(spell: Value.Mapping, activation: Value.Mapping): Value.Mapping {
    val mark = if (activation["trigger"] != null) null else activation["outOfCombat"] ?: spell["outOfCombat"]?.let { SCENE }
    return Value.Mapping(
        activation.entries.filter { it.first != "outOfCombat" }.flatMap { entry ->
            listOfNotNull(entry, mark?.let { "outOfCombat" to it }.takeIf { entry.first == "cost" })
        },
    )
}

private val SCENE = Value.Text("scene")

private val SLOT = Value.Text("slot")
private val REACTION = Value.Text("reaction")
private val itemParts = JsRegex("""^\s*(.+?)\s*(?:\(([^)]*)\))?[\s*†]*$""")
private val leadingThe = JsRegex("""^the\s+""", "i")
private val trailingSpell = JsRegex("""\s+spell$""", "i")
private val castBeforeWords = JsRegex("included in AC|before combat", "i")
private val kindOnly = JsRegex("""^\s*\w+ only\s*$""", "i")
private val selfOnly = JsRegex("""^\s*self only\s*$""", "i")
private val levelVersion = JsRegex("""\blevel (\d) version\b""", "i")

// A listed spell: its name and what its brackets say, as "Fireball (level 5 version)" gives them.
private class SpellParts(val name: String, val aside: String)

private fun partsOf(item: String): SpellParts {
    val match = itemParts.find(item)
    return SpellParts(trailingSpell.replace(leadingThe.replace(match?.groupValues?.get(1).orEmpty(), ""), ""), match?.groupValues?.get(2).orEmpty())
}

// Mage Armor already counts in the printed AC, and a spell cast before the fight is already running.
private fun castBefore(aside: String): Boolean = castBeforeWords.test(aside)

// The spell's formulas use a caster's spell numbers, and a monster has its printed ones instead.
private fun withNumbers(value: Value, dc: Double, mod: Double): Value = when (value) {
    is Value.Sequence -> Value.Sequence(value.items.map { withNumbers(it, dc, mod) })
    is Value.Mapping -> {
        val add = value["add"] as? Value.Sequence
        if (add != null) {
            val base = add.items.fold(value.numberAt("base") ?: 0.0) { sum, term ->
                sum + when (term.kind) {
                    "spellSaveDc" -> dc
                    "spellMod" -> mod
                    else -> 0.0
                }
            }
            value.with("base" to base.number, "add" to Value.Sequence(add.items.filter { it.kind != "spellSaveDc" && it.kind != "spellMod" }))
        } else {
            Value.Mapping(value.entries.map { (name, item) -> name to withNumbers(item, dc, mod) })
        }
    }
    else -> value
}

// A spell's dice with a step's dice added for each of [times] levels, where both are of one die; null where not.
private fun moreDice(dice: String, step: String, times: Double): String? {
    val parts = dice.split("d")
    val stepParts = step.split("d")
    return if (parts.getOrNull(1) == stepParts.getOrNull(1)) {
        "${scriptText(jsNumber(parts[0]) + jsNumber(stepParts[0]) * times)}d${parts.getOrNull(1).orEmpty()}"
    } else {
        null
    }
}

// A number written as a page's script writes one, a number that is not finite included.
private fun scriptText(number: Double): String = when {
    number.isNaN() -> "NaN"
    number.isInfinite() -> if (number > 0) "Infinity" else "-Infinity"
    else -> numberText(number)
}

private val SHAPE_TYPES = CREATURE_TYPE_WORDS
private val formsOnly = JsRegex("""^\s*((?:$SHAPE_TYPES)(?:,? or (?:$SHAPE_TYPES))*) forms? only\b""", "i")
private val orBreak = JsRegex(""",? or """)
private val noTempHp = JsRegex("""\bno Temporary Hit Points gained\b""", "i")
private val noConcentration = JsRegex("""\bno Concentration\b""", "i")

// "Shapechange (Beast or Humanoid form only, no Temporary Hit Points gained from the spell, and no Concentration …)":
// only those forms, without the forms' Hit Points as Temporary Hit Points, and without Concentration.
private fun limitedShape(activation: Value.Mapping, aside: String): Value.Mapping {
    val only = formsOnly.find(aside)?.groups?.get(1)?.takeIf { it.isNotEmpty() }
    val resolution = activation["resolution"] as? Value.Mapping
    if (only == null || resolution == null || resolution.kind != "automatic") return activation
    val types = Value.Sequence(orBreak.split(only).map { it.orEmpty().lowercase().text })
    val tempHp = noTempHp.test(aside)
    val concentration = noConcentration.test(aside)
    return activation.with(
        "resolution" to resolution.with(
            "effects" to Value.Sequence(
                resolution.itemsAt("effects").map { effect ->
                    if (effect !is Value.Mapping || effect.kind != "polymorph") return@map effect
                    val duration = effect["duration"]
                    val kept = if (concentration && duration is Value.Mapping && duration["concentration"] != null) {
                        Value.Mapping(duration.entries.filter { it.first != "concentration" })
                    } else {
                        duration
                    }
                    effect.with(
                        kept?.let { "duration" to it },
                        "forms" to mapping("types" to types),
                        ("tempHp" to false.flag).takeIf { tempHp },
                    )
                },
            ),
        ),
    )
}

// "Destructive Wave (Necrotic)": the type named of a damage the caster picks a type for.
private fun chosenType(activation: Value.Mapping, aside: String): Value.Mapping {
    val named = aside.trimmed().lowercase()
    val resolution = activation["resolution"] as? Value.Mapping ?: return activation
    if (resolution["damage"] == null) return activation
    fun choices(item: Value) = ((item as? Value.Mapping)?.get("types") as? Value.Sequence)?.items.orEmpty()
    val damage = resolution.itemsAt("damage")
    if (damage.none { item -> choices(item).any { (it as? Value.Text)?.text == named } }) return activation
    return activation.with(
        "resolution" to resolution.with(
            "damage" to Value.Sequence(
                damage.map { item ->
                    val type = choices(item).firstOrNull { (it as? Value.Text)?.text == named }
                    if (type == null || item !is Value.Mapping) item else Value.Mapping(item.with("type" to type).entries.filter { it.first != "types" })
                },
            ),
        ),
    )
}
