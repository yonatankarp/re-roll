package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.draft.ParsedEntry
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.value.numberText

// A book's stat blocks read into monster entries: the block, its numbers, traits, actions, bonus actions, reactions,
// legendary and lair actions, and notes on what is not played. Stat blocks are regular enough for code alone, so no
// model is needed and nothing is invented.

/**
 * The monster entries [html]'s stat blocks read as, each id under [pluginId]; a monster's Spellcasting is played only
 * where [spells] gives the run's spells.
 */
fun parseMonstersFromHtml(html: String, pluginId: String, spells: SpellBook?): List<ParsedEntry> = statBlocksIn(html).mapNotNull { block ->
    // A second pass, for a block the first found no action in, is apart so that blocks which already read do not change.
    parseBlock(block, pluginId, false, spells) ?: parseBlock(block, pluginId, true, spells)
}

private val blockTitle = JsRegex("""<(?:h[1-6]|p class="[^"]*Stat-Block-Title[^"]*")[^>]*>([\s\S]*?)</(?:h[1-6]|p)>""")
private val paragraphTag = JsRegex("""<p\b([^>]*)>([\s\S]*?)</p>""", "g")

// Lines a page prints after a paragraph's closing tag, outside any paragraph, as a spell list's "2/Day Each: …" can be.
private val looseLines = JsRegex("""</p>(\s*)(<strong>[\s\S]*?)(?=\s*<(?:p|div|/div|h[1-6]|table|ul|ol|figure)\b)""", "g")

// Loose lines read as a paragraph of their own, as the page shows them.
private fun looseLinesWrapped(block: String): String = looseLines.replace(block) { "</p>${it.groupValues[1]}<p>${it.groupValues[2]}</p>" }
private val acLine = JsRegex("""^(?:AC|Armor Class)\s+(\d+)""")
private val hpLine = JsRegex("""^(?:HP|Hit Points)\s+(\d+)""")
private val savesLine = JsRegex("""^Saving Throws\s+(.*)""")
private val creatureKind = JsRegex("""^(Tiny|Small|Medium|Large|Huge|Gargantuan)\b.*?\b($CREATURE_TYPE_WORDS)s?\b""", "i")
private val proficiencyLine = JsRegex("""\b(?:PB|Proficiency Bonus) \+(\d+)""")
private val challengeLine = JsRegex("""^(?:Challenge|CR)\s+(\d+(?:/\d+)?)""")
private val spellcastingAbility = JsRegex("spellcasting ability", "i")
private val spellcastingLabel = JsRegex("""^Spellcasting\b""")
private val bonusActionHeading = JsRegex("^bonus action$")
private val optionBreak = " • "
private val optionName = JsRegex("""^([^.]{1,60})\.""")
private val legendaryResistanceLabel = JsRegex("""^Legendary Resistance\b""", "i")
private val castingLabel = JsRegex("""^(?:Innate )?Spellcasting\b""")
private val multiattackLabel = JsRegex("^multiattack", "i")
private val headsWord = JsRegex("""\b($NUMBER) heads\b""", "i")
private val perDayLabel = JsRegex("""\((\d+)/Day\b""")
private val tacticsTaken = JsRegex("""^[^.]*?\btakes the ((?:Dash|Disengage|Hide)(?:,? (?:or )?(?:Dash|Disengage|Hide))*) action\.?$""")
private val tacticWord = JsRegex("Dash|Disengage|Hide", "g")
private val gatedLead = JsRegex("""^(?:While|If|When)\b""", "i")
private val charges = JsRegex(
    """^[^.]*?\bmoves up to (half )?its Speed(?: or (?:its )?\w+ Speed)? straight toward an enemy it can (?:see|sense)( without provoking Opportunity Attacks)?\.?$""",
)
private val speedLine = JsRegex("""^Speed\s+(\d+)""")
private val otherSpeeds = JsRegex("""\b(Fly|Swim|Climb|Burrow)\s+(\d+)""", "gi")
private val initiativeLine = JsRegex("""Initiative\s+([+−–-]?\d+)""")
private val initiativeMinus = JsRegex("[−–]")
private val advantageAndSaves = JsRegex("""\bAdvantage on attack rolls and saving throws\b""")
private val SPELLCASTING_SECTIONS = listOf("", "traits", "actions", "bonus actions")

/** An action's place among a block's actions, with the shapes its entry's label limits it to. */
private class Mark(val at: Int, val forms: List<String>?)

/** A passive a trait gives only in some of a shapechanger's shapes. */
private class ShapePassive(val forms: List<String>, val passive: Value.Mapping)

private fun parseBlock(block: String, pluginId: String, secondPass: Boolean, spells: SpellBook?): ParsedEntry? {
    val name = plainText(blockTitle.find(block)?.groups?.get(1).orEmpty())
    val found = paragraphTag.findAll(listsFolded(looseLinesWrapped(block))).map { Paragraph(it.groupValues[1], it.groupValues[2]) }.toList()
    val paragraphs = foldedOptions(found)
    val lines = paragraphs.map { plainText(it.inner) }
    // The stat block as printed, for its text and for what reads it as printed: shapes and legendary actions.
    val printed = found.map { plainText(it.inner) }
    fun field(pattern: JsRegex): String? = lines.asSequence().mapNotNull { line -> pattern.find(line)?.groups?.get(1)?.takeIf { it.isNotEmpty() } }.firstOrNull()

    val ac = field(acLine)
    val hp = field(hpLine)
    val rows = abilityRows(block)
    val scores = abilityByName.values.associateWith { rows[it]?.firstOrNull() }
    // A block whose ability scores are not all numbers is no monster: it is left out, and the page's others kept.
    if (name.isEmpty() || ac == null || hp == null || scores.values.any { it == null || it.isNaN() }) return null
    val abilities = scores.mapValues { (_, score) -> score ?: Double.NaN }
    val savesPrinted = field(savesLine).orEmpty()
    val saves = abilityByName.values.filter { key ->
        val row = rows[key].orEmpty()
        val save = row.getOrNull(2)
        val modifier = row.getOrNull(1)
        (save != null && (modifier == null || save.isNaN() || save != modifier)) || JsRegex("""\b$key\b""", "i").test(savesPrinted)
    }
    val slug = slugOf(name)
    val kind = lines.firstNotNullOfOrNull { creatureKind.find(it) }
    val size = kind?.groups?.get(1)?.lowercase()
    val actions = mutableListOf<Value.Mapping>()
    val notes = mutableListOf<String>()
    val passives = defencesOf(lines).toMutableList()
    val advantageDice = linkedSetOf<String>()
    var multiattack = 1.0
    var section = ""
    // Older stat blocks print no Proficiency Bonus, so it comes from the challenge rating.
    val proficiency = field(proficiencyLine)?.let(::jsNumber) ?: proficiencyFor(field(challengeLine))
    // An entry printed before Spellcasting names none; one named Spellcasting wins over another printed first.
    val casterLines = lines.filter { spellcastingAbility.test(it) && casterIn(it, abilities, proficiency).dc != null }
    val blockCaster = casterIn(casterLines.firstOrNull { spellcastingLabel.test(it) } ?: casterLines.firstOrNull().orEmpty(), abilities, proficiency)
    fun casterFor(text: String): Caster {
        val own = casterIn(text, abilities, proficiency)
        return if (own.mod == null) Caster(own.dc ?: blockCaster.dc, own.toHit ?: blockCaster.toHit, blockCaster.mod, own.level ?: blockCaster.level) else own
    }
    val walking = field(speedLine)?.let(::jsNumber) ?: 0.0
    // Where each entry's actions start, with the shapes its label limits them to.
    val marks = mutableListOf<Mark>()
    val shapePassives = mutableListOf<ShapePassive>()
    for ((index, paragraph) in paragraphs.withIndex()) {
        marks += Mark(actions.size, formsOnly(entryOf(paragraph.inner)?.label.orEmpty()))
        if (sectionHeading.test(paragraph.attributes)) {
            section = bonusActionHeading.replace(plainText(paragraph.inner).lowercase(), "bonus actions")
            continue
        }
        val entry = entryOf(paragraph.inner) ?: continue
        val label = entry.label
        val folded = playedVariant(label, entry.text, notes)
        // The general readers take the entry without the options folded under it, which are told as their own
        // entries were unless a one-off reader takes them.
        val parts = folded.split(optionBreak)
        val text = parts.first()
        val optionTexts = parts.drop(1)
        fun leftOptions() = optionTexts.forEach { option -> optionName.find(option)?.groups?.get(1)?.let { notes += "not automated: $it" } }
        // Paragraphs of its own text printed after it, which only the one-off readers take.
        val next = paragraphs.drop(index + 1).indexOfFirst { entryOf(it.inner) != null || sectionHeading.test(it.attributes) }
        val whole = (listOf(folded) + lines.subList(index + 1, if (next < 0) lines.size else index + 1 + next)).joinToString(" ")
        // The legendary actions' reader reads these, and tells what it cannot play.
        if (section == "legendary actions" || section == "lair actions" || legendaryResistanceLabel.test(label)) continue
        // Its spell lists follow it in paragraphs of their own, until the next entry.
        if (spells != null && castingLabel.test(label) && section in SPELLCASTING_SECTIONS) {
            val following = paragraphs.drop(index + 1)
            val end = following.indexOfFirst { entryOf(it.inner) != null || sectionHeading.test(it.attributes) }
            val entryText = (listOf(text) + lines.subList(index + 1, index + 1 + if (end < 0) following.size else end)).joinToString("\n")
            val listed = spellcastingActions(
                entryText,
                if (section == "traits" || section == "") emptyList() else listOf(costOf(section)),
                casterFor(text),
                spells,
                notes,
            )
            if (listed.isEmpty()) notes += "${if (spells.nothingToCast(spellcastingItems(entryText))) "no combat use" else "not automated"}: $label"
            actions += listed
            continue
        }
        // Older books print traits before any heading.
        if (section == "traits" || section == "") {
            val special = oneOffTrait(label, whole)
            if (special != null) {
                passives += special.passives
                notes += special.notes
                continue
            }
            leftOptions()
            val leftOut = mutableListOf<String>()
            val placed = areaTrait(label, text, leftOut)
            val passive = if (placed != null) null else traitPassive(label, text)
            val left = if (passive != null) traitLeftOut(label) else leftOut.distinct().takeIf { it.isNotEmpty() }?.joinToString(", ")
            val forms = formsOnly(label)
            if (passive != null && forms != null) {
                shapePassives += ShapePassive(forms, passive)
            } else if (passive != null) {
                passives += passive
                passives += movingExtras(label, text)
            }
            if (placed != null) passives += placed
            // "While Bloodied, … has Advantage on attack rolls and saving throws."
            if (passive?.kind == "attackAdvantage" && passive.textAt("when") == "bloodied" && advantageAndSaves.test(text)) {
                passives += mapping(
                    "kind" to "saveAdvantage".text,
                    "abilities" to Value.Sequence(listOf("str", "dex", "con", "int", "wis", "cha").map { it.text }),
                    "conditions" to sequence(),
                    "bloodied" to true.flag,
                )
            }
            if (left != null) notes += "partial: $label: left out $left"
            if (passive == null && placed == null && !BY_SPEEDS.test(label)) {
                notes += "${if (noCombatTrait(label, text)) "no combat use" else "not automated"}: $label"
            }
            continue
        }
        if (multiattackLabel.test(label)) {
            // "as many Bite attacks as it has heads" takes the heads a trait names.
            val heads = headsWord.find(lines.joinToString(" "))?.groups?.get(1)?.takeIf { it.isNotEmpty() }
            val count = multiattackCount(text) ?: heads?.let(::countIn)
            if (count == null) notes += "not automated: $label count"
            multiattack = count ?: 1.0
            continue
        }
        // "casts Counterspell or Shield in response to the spell's trigger": the spells' own triggers say when.
        val reactionDays = perDayLabel.find(label)?.groups?.get(1)?.takeIf { it.isNotEmpty() }
        val reactions = if (section == "reactions" && spells != null) {
            castActions(
                text,
                SpellUse(listOf("reaction".text), reactionDays?.let(::jsNumber), reactionDays?.let { "day:${slugOf(nameOfLabel(label))}" }),
                casterFor(text),
                spells,
                notes,
            )
        } else {
            emptyList()
        }
        if (reactions.isNotEmpty()) {
            actions += reactions
            continue
        }
        // "Trigger: … Response: …", which the game answers, or else a Parry-shaped guard.
        val reaction = if (section == "reactions") reactionOf(text, ::parseSave) else null
        val guard = if (section == "reactions" && reaction == null) guardOf(text) else null
        val recharge = rechargeOf(label)
        if (reaction != null) {
            val actionName = nameOfLabel(label)
            reaction.left.distinct().forEach { notes += "partial: $actionName: left out $it" }
            actions += mapping(
                "name" to actionName.text,
                reactionDays?.let { "perDay" to jsNumber(it).number },
                recharge?.takeIf { it != 0.0 }?.let { "recharge" to it.number },
                "activation" to mapping(
                    "cost" to Value.Sequence(
                        listOfNotNull(
                            "reaction".text,
                            mapping("resource" to "${if (reactionDays != null) "day" else "recharge"}:${slugOf(actionName)}".text)
                                .takeIf { reactionDays != null || (recharge != null && recharge != 0.0) },
                        ),
                    ),
                    "trigger" to reaction.trigger,
                    "targeting" to reaction.targeting,
                    "resolution" to reaction.resolution,
                ),
            )
            continue
        }
        if (guard != null) {
            val actionName = nameOfLabel(label)
            guard.left?.let { notes += "partial: $actionName: left out $it" }
            actions += mapping(
                "name" to actionName.text,
                reactionDays?.let { "perDay" to jsNumber(it).number },
                "activation" to mapping(
                    "cost" to Value.Sequence(listOfNotNull("reaction".text, reactionDays?.let { mapping("resource" to "day:${slugOf(actionName)}".text) })),
                    "trigger" to mapping("hitByAttack" to true.flag, ("melee" to true.flag).takeIf { guard.melee }),
                    "targeting" to mapping("self" to true.flag),
                    "resolution" to mapping("kind" to "automatic".text, "damage" to sequence(), "effects" to sequence(guard.effect)),
                ),
            )
            continue
        }
        val reacts = if (section == "reactions") oneOffReaction(label, whole) else null
        if (reacts != null) {
            actions += reacts.actions.filterIsInstance<Value.Mapping>()
            notes += reacts.notes
            continue
        }
        if (section != "actions" && section != "bonus actions") {
            notes += "not automated: $label"
            continue
        }
        // "It takes the Disengage or Hide action." "While in Dim Light or Darkness, it takes the Hide action" holds only
        // there, which a passive cannot tell.
        val tactics = tacticsTaken.find(text.trimmed())?.groups?.get(1)?.takeIf { it.isNotEmpty() }
        val gated = gatedLead.test(text.trimmed())
        if (section == "bonus actions" && tactics != null && !gated && "(" !in label) {
            passives += mapping("kind" to "bonusTactics".text, "tactics" to Value.Sequence(tacticWord.findAll(tactics).map { it.value.lowercase().text }.toList()))
            continue
        }
        // A move straight toward an enemy is a Dash toward the foes, which is where a monster's moves go.
        val charge = charges.find(text.trimmed())
        if (section == "bonus actions" && charge != null && "(" !in label) {
            passives += mapping(
                "kind" to "bonusTactics".text,
                "tactics" to sequence("dash".text),
                ("half" to true.flag).takeIf { !charge.groups[1].isNullOrEmpty() },
                ("safe" to true.flag).takeIf { !charge.groups[2].isNullOrEmpty() },
            )
            continue
        }
        val special = oneOffAction(label, whole, section, actions, generalReaders, walking, lines.joinToString("\n"))
        if (special != null) {
            actions += special.actions.filterIsInstance<Value.Mapping>()
            passives += special.passives
            notes += special.notes
            continue
        }
        leftOptions()
        actions += readActions(label, text, section, size, secondPass, spells, ::casterFor, advantageDice, notes)
    }
    // Each action an entry's label limits to some shapes is played only in them.
    marks.forEachIndexed { index, mark ->
        val forms = mark.forms ?: return@forEachIndexed
        val shapes = Value.Sequence(forms.map { it.text })
        val until = marks.getOrNull(index + 1)?.at ?: actions.size
        for (at in mark.at until minOf(until, actions.size)) actions[at] = actions[at].with("shapes" to shapes)
    }
    val shaped = shapesIn(printed, size)
    val shapes = shaped?.shapes?.map { shape ->
        val name = shape.textAt("name")
        shape.with("passives" to Value.Sequence(shapePassives.filter { name in it.forms }.map { it.passive }))
    }
    if (shaped != null && shapes != null) {
        actions += shapeShiftActions(shapes.map { it.textAt("name").orEmpty() }, shaped.cost)
        val left = notes.indexOfFirst { it.endsWith(": Shape-Shift") }
        if (left >= 0) notes.removeAt(left)
    } else {
        passives += shapePassives.map { it.passive }
    }
    // The block can still be read, and the creature fights like any other: it just never has an option but to pass.
    if (actions.isEmpty() && (!secondPass || dependsOnCaster(lines))) return null
    if (actions.isEmpty()) notes += "no action could be automated"
    val legendary = legendaryOf(
        printed,
        actions.map { it.textAt("name").orEmpty() },
        spells?.let { book -> { text: String -> castActions(text, SpellUse(emptyList()), casterFor(text), book, notes) } },
    )
    notes += legendary.notes
    // An Advantage rider printed on one attack is added to all of the monster's attacks.
    for (dice in advantageDice) {
        passives += mapping("kind" to "extraDamage".text, "dice" to dice.text, "when" to "advantage".text, "oncePerTurn" to false.flag)
    }
    val speeds = otherSpeeds.findAll(lines.firstOrNull { it.startsWith("Speed") }.orEmpty()).map { it.groupValues[1].lowercase() to jsNumber(it.groupValues[2]).number }.toList()
    val initiative = field(initiativeLine) ?: numberText(kotlin.math.floor(((abilities.getValue("dex")) - 10) / 2))
    return ParsedEntry(
        slug,
        Value.Mapping(
            listOfNotNull(
                "id" to "$pluginId:monster/$slug".text,
                "name" to name.text,
                kind?.let { "size" to size.orEmpty().text },
                kind?.let { "creatureType" to it.groupValues[2].lowercase().text },
                "ac" to jsNumber(ac).number,
                "hp" to jsNumber(hp).number,
                "speed" to walking.number,
                ("speeds" to Value.Mapping(listOf("walk" to walking.number) + speeds)).takeIf { speeds.isNotEmpty() },
                "abilities" to Value.Mapping(abilities.map { (key, score) -> key to score.number }),
                "proficiency" to proficiency.number,
                "saves" to Value.Sequence(saves.map { it.text }),
                ("passives" to Value.Sequence(passives)).takeIf { passives.isNotEmpty() },
                // Older books print no initiative, which is the Dexterity modifier there.
                "initiative" to jsNumber(initiativeMinus.replace(initiative, "-")).number,
                "multiattack" to multiattack.number,
                "actions" to Value.Sequence(actions),
                shapes?.let { "shapes" to Value.Sequence(it) },
            ) + legendary.fields + listOf("text" to printed.joinToString("\n").text),
        ),
        notes,
    )
}

private val rechargeLabel = JsRegex("""\(Recharge (\d)""")

// An entry's actions read by the general readers, each of its options an action of its own sharing one recharge,
// which only the first holding it rolls for; a teleport or a spell where none reads it.
private fun readActions(
    label: String,
    text: String,
    section: String,
    size: String?,
    secondPass: Boolean,
    spells: SpellBook?,
    casterFor: (String) -> Caster,
    advantageDice: MutableSet<String>,
    notes: MutableList<String>,
): List<Value.Mapping> {
    val actions = mutableListOf<Value.Mapping>()
    val rechargeOn = rechargeLabel.find(label)?.groups?.get(1)?.takeIf { it.isNotEmpty() }
    val perDay = perDayLabel.find(label)?.groups?.get(1)?.takeIf { it.isNotEmpty() }
    val resource = "${if (perDay != null) "day" else "recharge"}:${slugOf(nameOfLabel(label))}"
    val limited = rechargeOn != null || perDay != null
    var recharge = rechargeOn
    for (option in optionsIn(label, withOwnSize(text, size))) {
        var left = mutableListOf<String>()
        var optionText = if (secondPass) withFirstChosenType(option.text, left) else option.text
        var parsed = parseAttack(optionText, left) ?: parseSave(optionText, left) ?: parseSwallow(optionText, left)
        // "Acid or Necrotic damage (its choice)" is read as the first type when nothing else could be.
        if (parsed == null && !secondPass) {
            val retry = mutableListOf<String>()
            val chosen = withFirstChosenType(option.text, retry)
            val again = if (chosen == option.text) null else parseAttack(chosen, retry) ?: parseSave(chosen, retry)
            if (again != null) {
                parsed = again
                left = retry
                optionText = chosen
            }
        }
        val actionName = nameOfLabel(option.name)
        val limits = listOfNotNull(recharge?.let { "recharge" to jsNumber(it).number }, perDay?.let { "perDay" to jsNumber(it).number })
        if (parsed == null) {
            val cast = if (spells != null) {
                castActions(
                    optionText,
                    SpellUse(listOf(costOf(section)), perDay?.let(::jsNumber), resource.takeIf { limited }, recharge?.let(::jsNumber)),
                    casterFor(optionText),
                    spells,
                    notes,
                )
            } else {
                emptyList()
            }
            val move = if (cast.isEmpty()) teleportOf(optionText) else null
            if (move != null) {
                if (move.rest.isNotEmpty()) notes += "partial: $actionName: left out what follows it"
                if (move.others) notes += "partial: $actionName: left out teleporting a willing creature"
                actions += Value.Mapping(
                    listOf("name" to actionName.text) + limits + listOf(
                        "activation" to mapping(
                            "cost" to Value.Sequence(listOfNotNull(costOf(section), mapping("resource" to resource.text).takeIf { limited })),
                            "targeting" to mapping("self" to true.flag),
                            "resolution" to mapping(
                                "kind" to "automatic".text,
                                "damage" to sequence(),
                                "effects" to sequence(mapping("kind" to "teleport".text, "feet" to move.feet.number, "movement" to move.movement.number)),
                            ),
                        ),
                    ),
                )
                recharge = null
                continue
            }
            if (cast.isEmpty()) {
                notes += "${if (spells != null && spells.nothingToCast(castItems(optionText))) "no combat use" else "not automated"}: ${option.name}"
            } else {
                recharge = null
            }
            actions += cast
            continue
        }
        left.distinct().forEach { notes += "partial: $actionName: left out $it" }
        parsed.fields.itemsAt("advantageDice").forEach { dice -> (dice as? Value.Text)?.let { advantageDice += it.text } }
        val cost = Value.Sequence(listOfNotNull(costOf(section), mapping("resource" to resource.text).takeIf { limited }))
        actions += Value.Mapping(
            listOf("name" to actionName.text) + limits +
                listOf("activation" to mapping("cost" to cost, "targeting" to parsed.targeting, "resolution" to parsed.resolution)),
        )
        // A "Melee or Ranged" attack is two actions, a melee attack up close and a ranged one further off.
        val thrownRange = parsed.fields["thrownRange"]
        if (thrownRange != null) {
            actions += mapping(
                "name" to "$actionName (ranged)".text,
                perDay?.let { "perDay" to jsNumber(it).number },
                "activation" to mapping(
                    "cost" to cost,
                    "targeting" to ((parsed.targeting as? Value.Mapping) ?: mapping()).with("range" to thrownRange),
                    "resolution" to thrown(parsed.resolution, parsed.fields["thrownNormalRange"]),
                ),
            )
        }
        recharge = null
    }
    return actions
}

// A thrown attack's copy with the Disadvantage of its long range.
private fun thrown(resolution: Value.Mapping, normalRange: Value?): Value.Mapping =
    if (normalRange != null && resolution.kind == "attack") {
        resolution.with("attack" to ((resolution["attack"] as? Value.Mapping) ?: mapping()).with("normalRange" to normalRange))
    } else {
        resolution
    }

private val swallows = JsRegex(
    """^The [^.]*? swallows (?:a|one) (?:(?:$HERO_SIZES|(?:Small|Tiny) or smaller) )?(?:target|creature) (?:it is grappling|Grappled by [^.]*)\.$""",
    "i",
)
private val smallOrTiny = JsRegex("""\b(Tiny|Small) or smaller\b""", "i")

// "The toad swallows a Medium or smaller target it is grappling. While swallowed, …": no roll, and only a creature
// the monster is grappling can be chosen.
private fun parseSwallow(text: String, left: MutableList<String>): ParsedAction? {
    val sentences = sentencesOf(text)
    val first = sentences.firstOrNull().orEmpty()
    if (!swallows.test(first)) return null
    // "a Small or smaller target" leaves out a Medium hero, and "a Large or smaller" one a Huge beast shape.
    val largest = smallOrTiny.find(first)?.groups?.get(1)?.lowercase() ?: largestIn(first)
    val after = sentences.drop(1).joinToString(" ")
    val effects = conditionsIn(after, left) + ongoingDamage(after, left)
    if (effects.none { it.kind == "removeCondition" }) return null
    return ParsedAction(
        mapping(
            "targeting" to mapping(
                "creatures" to 1.number,
                "range" to 5.number,
                "side" to "enemy".text,
                "targetConditions" to sequence("grappled".text),
                largest?.let { "maxSize" to it.text },
            ),
            "resolution" to mapping("kind" to "automatic".text, "damage" to sequence(), "effects" to Value.Sequence(effects)),
        ),
    )
}
