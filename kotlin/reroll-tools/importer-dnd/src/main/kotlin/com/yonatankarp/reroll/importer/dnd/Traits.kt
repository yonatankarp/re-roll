package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.dnd.yaml.DndWords
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// The traits the game already knows how to play, read as passives, and what a trait read so still leaves out.

private val NO_COMBAT_TRAIT = JsRegex(
    "^(?:Amphibious|Water Breathing|Hold Breath|Limited Amphibiousness|Unusual Nature|Air Envelope|Mimicry|Siege Monster|" +
        "Forbiddance|Beast of Burden|Increased Carrying Capacity|Inscrutable|Shielded Mind|Telepathic Shroud|Treasure Sense|" +
        "Iron Scent|Lie Detector|Divine Awareness|Detect Life|Ethereal Sight|Sense Magic|Disintegration|Soul Gem|Spirit Jar|" +
        "Wishes|Vampiric Connection|Podling Link|Bound|Semblance of Life|Speak with .+|.*Telepathy|Telepathic Bond|" +
        "Vampire Weakness|Running Water|Stake to the Heart|Astral Implosion)$",
)
private val comebackName = JsRegex("(?:Restoration|Immortality|Rejuvenation)$")
private val comesBack = JsRegex("""\b(?:revives?|re-?forms|gains a new body|regains all its Hit Points in \d|returns to life in \d)""")

/**
 * Traits a grid fight never needs: breathing, telepathy and talk, senses for things the fight does not have,
 * carrying, objects and homes, and coming back to life days later somewhere else.
 */
internal fun noCombatTrait(label: String, text: String): Boolean {
    val name = nameOfLabel(label)
    return NO_COMBAT_TRAIT.test(name) || (comebackName.test(name) && comesBack.test(text))
}

private val TRAIT_LEFT_OUT = mapOf(
    "Sun Sickness" to "its death after an hour in sunlight",
    "Greater Magic Resistance" to "succeeding on every save against spells",
    "Superior Magic Resistance" to "Disadvantage on spell attacks against it",
    "Displacement" to "its end while Incapacitated",
    "Tunneler" to "the tunnel it leaves",
    "Corrosive Form" to "what it does to weapons and ammunition",
    "Greater Lightning Absorption" to "its Speed increase",
)

/** What a trait read as a passive still leaves out; null where it leaves out nothing. */
internal fun traitLeftOut(label: String): String? = TRAIT_LEFT_OUT[label]

private val throughObjects = JsRegex("""\bmove through other creatures and objects as if they were Difficult Terrain\b""", "i")
private val sharesSpace = JsRegex("""\boccupy another creature[’']s space and vice versa\b""")
private val stopsInSpace = JsRegex("""\benter (?:a|an enemy[’']s|a creature[’']s) space and stop there\b""")
private val throughEarth = JsRegex("""\bburrow through nonmagical, unworked earth and stone\b""")
private val throughRock = JsRegex("""\bburrow through solid rock at half its Burrow Speed\b""")
private val narrowGap = JsRegex("""\bmove through a space as narrow as 1 inch\b""")
private val tinyOpening = JsRegex("""\bmove through any opening large enough for a Tiny\b""")
private val easyTerrain = JsRegex("""\bdoesn[’']t need to expend extra movement to move through Difficult Terrain\b""")
private val viceVersa = JsRegex("""\bvice versa\b""")

/** Moving through creatures, walls or narrow gaps, as a swarm, a ghost or an ooze does; null for none of these. */
private fun moveThroughOf(text: String): Value.Mapping? {
    val objects = throughObjects.test(text)
    val creatures = objects || sharesSpace.test(text) || stopsInSpace.test(text)
    val earth = throughEarth.test(text)
    val rock = throughRock.test(text)
    val squeeze = narrowGap.test(text) || tinyOpening.test(text)
    val terrain = easyTerrain.test(text)
    if (!creatures && !earth && !rock && !squeeze && !terrain) return null
    return mapping(
        "kind" to "moveThrough".text,
        ("creatures" to "any".text).takeIf { creatures },
        "walls" to (objects || earth || rock).flag,
        "costly" to (objects || rock).flag,
        "squeeze" to squeeze.flag,
        "open" to viceVersa.test(text).flag,
        "terrain" to terrain.flag,
    )
}

private val spaceSharer = JsRegex("^(?:Swarm|Air Form|Water Form|Two-Dimensionality)$")
private val burnsOnEntering = JsRegex("""\benters a creature[’']s space on a turn, that creature takes \d+ \((\d+d\d+)\) Fire damage\b""")
private val noOpportunity = JsRegex("""\bmovement doesn[’']t provoke Opportunity Attacks\b""")

/** What a trait that moves through creatures adds: stopping in their space, burning those it enters, no Opportunity Attacks. */
internal fun movingExtras(label: String, text: String): List<Value> {
    if (spaceSharer.test(label)) return listOf(mapping("kind" to "shareSpace".text, "who" to "self".text, "cover" to false.flag))
    val burn = if (label == "Fire Form") burnsOnEntering.find(text)?.groups?.get(1)?.takeIf { it.isNotEmpty() } else null
    if (burn != null) {
        return listOf(
            mapping(
                "kind" to "shareSpace".text,
                "who" to "self".text,
                "cover" to false.flag,
                "burn" to sequence(mapping("amount" to mapping("dice" to burn.text), "type" to "fire".text)),
            ),
        )
    }
    return if (label == "Ephemeral Movement" && noOpportunity.test(text)) listOf(mapping("kind" to "noOpportunityAttacks".text)) else emptyList()
}

/** Traits whose whole effect on the grid is a Speed the stat block already gives. */
internal val BY_SPEEDS = JsRegex("^Spider Climb$")

private val hampered = JsRegex(
    """\bWhile in (sunlight|Bright Light), [^.]+? has Disadvantage on (D20 Tests|ability checks and attack rolls|attack rolls and ability checks|attack rolls)\.""",
)
private val attackOrD20 = JsRegex("attack|D20")
private val checkOrD20 = JsRegex("check|D20")
private val sunBurn = JsRegex("""\btakes (\d+) Radiant damage if it starts its turn in sunlight\b""")

// In sunlight, or in Bright Light: Disadvantage on its rolls, and damage as its turn starts there.
private fun lightTrait(text: String): Value.Mapping? {
    val found = hampered.find(text) ?: return null
    val rolls = found.groupValues[2]
    val disadvantage = listOfNotNull(
        "attacks".takeIf { attackOrD20.test(rolls) },
        "saves".takeIf { "D20" in rolls },
        "checks".takeIf { checkOrD20.test(rolls) },
    )
    val burn = sunBurn.find(text)?.groups?.get(1)?.takeIf { it.isNotEmpty() }
    return mapping(
        "kind" to "lightSensitive".text,
        "light" to (if (found.groupValues[1] == "sunlight") "sunlight" else "bright").text,
        "disadvantage" to Value.Sequence(disadvantage.map { it.text }),
        "damage" to Value.Sequence(listOfNotNull(burn?.let { mapping("amount" to flat(jsNumber(it)), "type" to "radiant".text) })),
    )
}

private val livingShadow = JsRegex("""^While in Dim Light or Darkness, [^.]+? has Resistance to damage that isn[’']t ([^.]+)\.$""")
private val magicResistance = JsRegex("^(?:Greater |Superior )?Magic Resistance$")
private val noOpportunityOut = JsRegex("""doesn[’']t provoke (?:an )?Opportunity Attacks? when it (?:flies|moves) out of an enemy[’']s reach""", "i")
private val evasion = JsRegex("""subjected to an effect that allows \w+ to make an? (Dexterity )?saving throw to take only half damage""", "i")
private val hurtTargets = JsRegex("""Advantage on (?:melee )?attack rolls against any creature that doesn[’']t have all its Hit Points""", "i")
private val bloodiedAdvantage = JsRegex("""^While Bloodied, [^.,]+ has Advantage on attack rolls(?: and saving throws)?\.?$""", "i")
private val advantageWhileBloodied = JsRegex("""has Advantage on (?:melee )?attack rolls while (?:it|he|she|they) (?:is|are) Bloodied\.?$""")
private val frightenedTargets = JsRegex("""Advantage on attack rolls against (?:targets|creatures) that have the Frightened condition""", "i")
private val absorbs = JsRegex("""\bregains a number of Hit Points equal to the (\w+) damage dealt\b""")
private val wardUntilAttacking = JsRegex("""^Attack rolls against [^.]+ have Disadvantage\. If [^.]+ makes an attack roll, [^.]*?\bsuppressed\b""")
private val wardUntilIncapacitated = JsRegex("""^Attack rolls against [^.]+ have Disadvantage\. This trait is suppressed while [^.]+ has the Incapacitated condition""")
private val reactive = JsRegex("""\bcan take one Reaction on every turn of combat\b""")
private val alwaysInvisible = JsRegex("""^The [^.]+ has the Invisible condition\.?$""")
private val flinches = JsRegex("""^If the [^.]+ takes (\w+) damage, it has Disadvantage on attack rolls and ability checks until the end of its next turn\.?$""")
private val corrosive = JsRegex("""^A creature that hits [^.]+ with a melee attack roll takes \d+ \((\d+d\d+)\) (\w+) damage\.""")
private val adheres = JsRegex("""^The [^.]+ adheres to anything that touches it\.""")
private val turnsToStone = JsRegex("""drops to 0 Hit Points while it doesn[’']t have the Petrified condition, [^.]*?\bturns to stone\b[^.]*?\bregains (\d+) Hit Points""")
private val charmSaves = JsRegex("""Advantage on saving throws (?:it makes )?to avoid\b[^.]*?\bthe Charmed condition""", "i")
private val rollsAOne = JsRegex("""\brolls a 1 on the d20\b""")
private val disadvantageAgainst = JsRegex("^Attack rolls against [^.]+ have Disadvantage")
private val webWalker = JsRegex("""\bignores movement restrictions caused by webs\b""")
private val dexterityJump = JsRegex("""\bjump distance is determined using its Dexterity rather than its Strength\b""")
private val standingLeap = JsRegex("""\bLong Jump is up to (\d+) feet\b[^.]*\bwith or without a running start\b""")
private val runningLeap = JsRegex("""\bWith a (\d+)-foot running start, [^.]+? can Long Jump up to (\d+) feet\b""")
private val regains = JsRegex("""\b(?:re)?gains (\d+) Hit Points\b""", "i")
private val regenerationName = JsRegex("""^Regeneration\b""")
private val lowerWords = JsRegex("[a-z]+", "g")
private val typeWords = DndWords.damageTypes.associateWith { JsRegex("""\b$it\b""", "i") }

private fun kind(name: String) = mapping("kind" to name.text)

/** The trait [label] names, read from [text], as a passive the game plays; null for one it does not. */
internal fun traitPassive(label: String, text: String): Value.Mapping? {
    lightTrait(text)?.let { return it }
    // Resistance in Dim Light or Darkness.
    livingShadow.find(text)?.groups?.get(1)?.takeIf { it.isNotEmpty() }?.let { shadow ->
        return mapping(
            "kind" to "resistAll".text,
            "while" to "shadows".text,
            "except" to Value.Sequence(DndWords.damageTypes.filter { typeWords.getValue(it).test(shadow) }.map { it.text }),
        )
    }
    if (magicResistance.test(label)) return kind("magicResistance")
    if (noOpportunityOut.test(text)) return kind("noOpportunityAttacks")
    evasion.find(text)?.let { return mapping("kind" to "evasion".text, "anySave" to it.groups[1].isNullOrEmpty().flag) }
    if (hurtTargets.test(text)) return mapping("kind" to "attackAdvantage".text, "when" to "targetHurt".text)
    if (bloodiedAdvantage.test(text) || advantageWhileBloodied.test(text)) return mapping("kind" to "attackAdvantage".text, "when" to "bloodied".text)
    if (frightenedTargets.test(text)) return mapping("kind" to "attackAdvantage".text, "when" to "targetFrightened".text)
    if (label == "Immutable Form") return kind("immutableForm")
    val absorbedType = damageTypeOf(absorbs.find(text)?.groups?.get(1))
    if (label.endsWith("Absorption") && absorbedType != null) return mapping("kind" to "absorb".text, "damage" to sequence(absorbedType.text))
    if (wardUntilAttacking.test(text)) return mapping("kind" to "ward".text, "suppressed" to "attacking".text)
    if (wardUntilIncapacitated.test(text)) return mapping("kind" to "ward".text, "suppressed" to "incapacitated".text)
    if (reactive.test(text)) return kind("reactive")
    if (alwaysInvisible.test(text)) return mapping("kind" to "innateCondition".text, "condition" to "invisible".text)
    val flinchType = damageTypeOf(flinches.find(text)?.groups?.get(1))
    if (flinchType != null) {
        return mapping(
            "kind" to "onDamage".text,
            "damage" to sequence(flinchType.text),
            "modifiers" to sequence(
                mapping("kind" to "disadvantage".text, "on" to "attacks".text),
                mapping("kind" to "disadvantage".text, "on" to "checks".text),
            ),
        )
    }
    val corroded = corrosive.find(text)
    val corrosiveType = damageTypeOf(corroded?.groups?.get(2))
    if (corroded != null && corroded.groupValues[1].isNotEmpty() && corrosiveType != null) {
        return mapping(
            "kind" to "modifier".text,
            "modifier" to mapping(
                "kind" to "retaliate".text,
                "damage" to sequence(mapping("amount" to mapping("dice" to corroded.groupValues[1].text), "type" to corrosiveType.text)),
            ),
        )
    }
    if (adheres.test(text)) {
        return mapping("kind" to "modifier".text, "modifier" to mapping("kind" to "retaliate".text, "damage" to sequence(), "grapple" to true.flag))
    }
    turnsToStone.find(text)?.groups?.get(1)?.takeIf { it.isNotEmpty() }?.let { return mapping("kind" to "stoneRestoration".text, "hp" to jsNumber(it).number) }
    if (label == "Fey Ancestry" && charmSaves.test(text)) {
        return mapping("kind" to "saveAdvantage".text, "abilities" to sequence(), "conditions" to sequence("charmed".text))
    }
    if (label == "Lucky" && rollsAOne.test(text)) return kind("rerollOnes")
    if (label == "Displacement" && disadvantageAgainst.test(text)) {
        return mapping("kind" to "modifier".text, "modifier" to mapping("kind" to "disadvantage".text, "on" to "attacksAgainst".text))
    }
    if (label == "Pack Tactics") return kind("packTactics")
    if (label == "Web Walker" && webWalker.test(text)) return kind("webWalker")
    moveThroughOf(text)?.let { return it }
    if (label == "Jumper" && dexterityJump.test(text)) return mapping("kind" to "jump".text, "runUp" to 10.number, "ability" to "dex".text)
    val leap = standingLeap.find(text) ?: runningLeap.find(text)
    if (leap != null) {
        val running = leap.groups.getOrNull(2)
        return if (!running.isNullOrEmpty()) {
            mapping("kind" to "jump".text, "feet" to jsNumber(running).number, "runUp" to jsNumber(leap.groupValues[1]).number)
        } else {
            mapping("kind" to "jump".text, "feet" to jsNumber(leap.groupValues[1]).number, "runUp" to 0.number)
        }
    }
    if (label == "Undead Fortitude") return kind("undeadFortitude")
    // Older books print "hit points" in lower case.
    val regained = regains.find(text)?.groups?.get(1)?.takeIf { it.isNotEmpty() }
    if (!regenerationName.test(label) || regained == null) return null
    val words = lowerWords.findAll(text.lowercase()).map { it.value }.toSet()
    return mapping(
        "kind" to "regeneration".text,
        "hp" to jsNumber(regained).number,
        "stoppedBy" to Value.Sequence(DndWords.damageTypes.filter { it in words }.map { it.text }),
    )
}
