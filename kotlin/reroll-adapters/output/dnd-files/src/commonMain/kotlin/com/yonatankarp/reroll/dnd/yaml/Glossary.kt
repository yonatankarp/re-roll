package com.yonatankarp.reroll.dnd.yaml

/**
 * A rules term the game's words can explain from a book's rules glossary: its [id], the [entity] that explains it, by
 * its id without the book (`condition/prone`), the [words] the game's own text uses for it, and the [books] to look in
 * for that entity, or none to look in [GLOSSARY_BOOKS].
 */
data class GlossaryTerm(
    val id: String,
    val entity: String,
    val words: List<String>,
    val books: List<String>? = null,
)

/** The books whose glossary entities may explain a term, best first: not the 2014 books, whose rules differ. */
val GLOSSARY_BOOKS: List<String> = listOf("phb", "dmg", "basic-rules", "srd52")

/** The content folders of a rules glossary, each with the kind its entries' ids carry. */
val GLOSSARY_KINDS: Map<String, String> = mapOf(
    "rule-terms" to "rule-term", "conditions" to "condition", "actions" to "action", "senses" to "sense",
    "skills" to "skill", "creature-types" to "creature-type", "areas-of-effect" to "area-of-effect",
    "weapon-properties" to "weapon-property", "weapon-masteries" to "weapon-mastery", "attitudes" to "attitude",
)

// The creature types are explained by the Monster Manual's section on them: their own entities list monsters instead.
private val MONSTER_MANUAL = listOf("monster-manual")

private fun term(id: String, entity: String, vararg words: String, books: List<String>? = null) =
    GlossaryTerm(id, entity, words.toList(), books)

/**
 * The rules terms the game can explain: the conditions, the damage types (lower case only, as in "7 fire damage"), the
 * actions anyone can take and the weapons' masteries and properties (each with the word a creature taking it reads
 * as), the rules' other terms, the creature types (capitalized, one or many) and the skills (capitalized only).
 * Common words such as "help" match capitalized only, so a sentence's own word is not taken for a term.
 */
val GLOSSARY_TERMS: List<GlossaryTerm> = listOf(
    term("condition:blinded", "condition/blinded", "blinded", "Blinded"),
    term("condition:charmed", "condition/charmed", "charmed", "Charmed"),
    term("condition:deafened", "condition/deafened", "deafened", "Deafened"),
    term("condition:frightened", "condition/frightened", "frightened", "Frightened"),
    term("condition:grappled", "condition/grappled", "grappled", "Grappled"),
    term("condition:incapacitated", "condition/incapacitated", "incapacitated", "Incapacitated"),
    term("condition:invisible", "condition/invisible", "invisible", "Invisible"),
    term("condition:paralyzed", "condition/paralyzed", "paralyzed", "Paralyzed"),
    term("condition:petrified", "condition/petrified", "petrified", "Petrified"),
    term("condition:poisoned", "condition/poisoned", "poisoned", "Poisoned"),
    term("condition:prone", "condition/prone", "prone", "Prone"),
    term("condition:restrained", "condition/restrained", "restrained", "Restrained"),
    term("condition:stunned", "condition/stunned", "stunned", "Stunned"),
    term("condition:unconscious", "condition/unconscious", "unconscious", "Unconscious"),
    term("damage:acid", "rule-term/damage-types", "acid"),
    term("damage:bludgeoning", "rule-term/damage-types", "bludgeoning"),
    term("damage:cold", "rule-term/damage-types", "cold"),
    term("damage:fire", "rule-term/damage-types", "fire"),
    term("damage:force", "rule-term/damage-types", "force"),
    term("damage:lightning", "rule-term/damage-types", "lightning"),
    term("damage:necrotic", "rule-term/damage-types", "necrotic"),
    term("damage:piercing", "rule-term/damage-types", "piercing"),
    term("damage:poison", "rule-term/damage-types", "poison"),
    term("damage:psychic", "rule-term/damage-types", "psychic"),
    term("damage:radiant", "rule-term/damage-types", "radiant"),
    term("damage:slashing", "rule-term/damage-types", "slashing"),
    term("damage:thunder", "rule-term/damage-types", "thunder"),
    term("action:dash", "action/dash", "Dash", "dashing", "Dashing"),
    term("action:disengage", "action/disengage", "Disengage", "disengaging", "Disengaging"),
    term("action:dodge", "action/dodge", "Dodge", "dodging", "Dodging"),
    term("action:help", "action/help", "Help"),
    term("action:hide", "action/hide", "Hide", "hidden", "Hidden"),
    term("action:ready", "action/ready", "Ready", "ready to strike", "Ready to strike"),
    term("action:search", "action/search", "Search"),
    term("action:study", "action/study", "Study"),
    term("action:influence", "action/influence", "Influence"),
    term("action:utilize", "action/utilize", "Utilize"),
    term("action:grapple", "rule-term/grappling", "Grapple"),
    term("action:shove", "rule-term/unarmed-strike", "Shove", "Unarmed Strike"),
    term("mastery:cleave", "weapon-mastery/cleave", "Cleave"),
    term("mastery:graze", "weapon-mastery/graze", "Graze"),
    term("mastery:nick", "weapon-mastery/nick", "Nick"),
    term("mastery:sap", "weapon-mastery/sap", "Sap"),
    term("mastery:slow", "weapon-mastery/slow", "slowed", "Slowed"),
    term("mastery:topple", "weapon-mastery/topple", "Topple"),
    term("mastery:vex", "weapon-mastery/vex", "Vex"),
    term("property:ammunition", "weapon-property/ammunition", "Ammunition"),
    term("property:finesse", "weapon-property/finesse", "Finesse"),
    term("property:loading", "weapon-property/loading", "Loading"),
    term("property:thrown", "weapon-property/thrown", "Thrown"),
    term("property:two-handed", "weapon-property/two-handed", "Two Handed", "Two-Handed"),
    term("property:versatile", "weapon-property/versatile", "Versatile"),
    term("rule:advantage", "rule-term/advantage", "advantage", "Advantage"),
    term("rule:disadvantage", "rule-term/disadvantage", "disadvantage", "Disadvantage"),
    term(
        "rule:opportunity-attack", "rule-term/opportunity-attacks",
        "opportunity attacks", "Opportunity attacks", "opportunity attack", "Opportunity attack", "Opportunity Attacks",
        "Opportunity Attack",
    ),
    term(
        "rule:saving-throw", "rule-term/saving-throw",
        "saving throws", "Saving throws", "saving throw", "Saving throw", "save", "Save", "saves", "Saves",
        "Saving Throws", "Saving Throw",
    ),
    term(
        "rule:death-saving-throw", "rule-term/death-saving-throw",
        "death saving throw", "Death saving throw", "death save", "Death save", "dying", "Dying", "Death Saving Throw",
    ),
    term("rule:bonus-action", "rule-term/bonus-action", "bonus action", "Bonus action", "Bonus Action"),
    term("rule:reaction", "rule-term/reaction", "reaction", "Reaction"),
    term(
        "rule:concentration", "rule-term/concentration",
        "concentration", "Concentration", "concentrating", "Concentrating",
    ),
    term(
        "rule:cover", "rule-term/cover",
        "half cover", "Half cover", "three-quarters cover", "Three-quarters cover", "total cover", "Total cover",
    ),
    term(
        "rule:difficult-terrain", "rule-term/difficult-terrain",
        "difficult terrain", "Difficult terrain", "Difficult Terrain",
    ),
    term("rule:critical-hit", "rule-term/critical-hit", "critical hit", "Critical hit", "Critical Hit"),
    term(
        "rule:temporary-hit-points", "rule-term/temporary-hit-points",
        "temporary hit points", "Temporary hit points", "temp HP", "Temp HP", "Temporary Hit Points", "Temp HP",
    ),
    term(
        "rule:resistance", "rule-term/resistance",
        "resistance", "Resistance", "resists", "Resists", "resistant", "Resistant",
    ),
    term("rule:vulnerability", "rule-term/vulnerability", "vulnerability", "Vulnerability", "vulnerable", "Vulnerable"),
    term("rule:immunity", "rule-term/immunity", "immunity", "Immunity", "immune", "Immune"),
    term("rule:bloodied", "rule-term/bloodied", "bloodied", "Bloodied"),
    term("rule:stable", "rule-term/stable", "stable", "Stable", "stabilized", "Stabilized"),
    term("rule:dead", "rule-term/dead", "dead", "Dead"),
    term("rule:initiative", "rule-term/initiative", "initiative", "Initiative"),
    term("rule:exhaustion", "condition/exhaustion", "exhaustion", "Exhaustion", "exhausted", "Exhausted"),
    term("rule:armor-class", "rule-term/armor-class", "Armor Class"),
    term("rule:hit-points", "rule-term/hit-points", "Hit Points", "hit points"),
    term("rule:surprise", "rule-term/surprise", "surprised", "Surprised"),
    term("rule:darkvision", "sense/darkvision", "darkvision", "Darkvision"),
    term("rule:speed", "rule-term/speed", "Speed"),
    term("rule:reach", "rule-term/reach", "reach", "Reach"),
    term(
        "rule:heroic-inspiration", "rule-term/heroic-inspiration",
        "heroic inspiration", "Heroic inspiration", "Heroic Inspiration",
    ),
    term("rule:short-rest", "rule-term/short-rest", "short rest", "Short rest", "Short Rest"),
    term("rule:long-rest", "rule-term/long-rest", "long rest", "Long rest", "Long Rest"),
    term("rule:hit-point-dice", "rule-term/hit-point-dice", "Hit Dice", "Hit Point Dice", "hit dice"),
    term("rule:proficiency", "rule-term/proficiency", "Proficiency"),
    term("creature-type:aberration", "rule-term/creature-type", "Aberration", "Aberrations", books = MONSTER_MANUAL),
    term("creature-type:beast", "rule-term/creature-type", "Beast", "Beasts", books = MONSTER_MANUAL),
    term("creature-type:celestial", "rule-term/creature-type", "Celestial", "Celestials", books = MONSTER_MANUAL),
    term("creature-type:construct", "rule-term/creature-type", "Construct", "Constructs", books = MONSTER_MANUAL),
    term("creature-type:dragon", "rule-term/creature-type", "Dragon", "Dragons", books = MONSTER_MANUAL),
    term("creature-type:elemental", "rule-term/creature-type", "Elemental", "Elementals", books = MONSTER_MANUAL),
    term("creature-type:fey", "rule-term/creature-type", "Fey", books = MONSTER_MANUAL),
    term("creature-type:fiend", "rule-term/creature-type", "Fiend", "Fiends", books = MONSTER_MANUAL),
    term("creature-type:giant", "rule-term/creature-type", "Giant", "Giants", books = MONSTER_MANUAL),
    term("creature-type:humanoid", "rule-term/creature-type", "Humanoid", "Humanoids", books = MONSTER_MANUAL),
    term(
        "creature-type:monstrosity", "rule-term/creature-type",
        "Monstrosity", "Monstrosities", books = MONSTER_MANUAL,
    ),
    term("creature-type:ooze", "rule-term/creature-type", "Ooze", "Oozes", books = MONSTER_MANUAL),
    term("creature-type:plant", "rule-term/creature-type", "Plant", "Plants", books = MONSTER_MANUAL),
    term("creature-type:undead", "rule-term/creature-type", "Undead", books = MONSTER_MANUAL),
    term("skill:acrobatics", "skill/acrobatics", "Acrobatics"),
    term("skill:animalHandling", "skill/animal-handling", "Animal Handling"),
    term("skill:arcana", "skill/arcana", "Arcana"),
    term("skill:athletics", "skill/athletics", "Athletics"),
    term("skill:deception", "skill/deception", "Deception"),
    term("skill:history", "skill/history", "History"),
    term("skill:insight", "skill/insight", "Insight"),
    term("skill:intimidation", "skill/intimidation", "Intimidation"),
    term("skill:investigation", "skill/investigation", "Investigation"),
    term("skill:medicine", "skill/medicine", "Medicine"),
    term("skill:nature", "skill/nature", "Nature"),
    term("skill:perception", "skill/perception", "Perception"),
    term("skill:performance", "skill/performance", "Performance"),
    term("skill:persuasion", "skill/persuasion", "Persuasion"),
    term("skill:religion", "skill/religion", "Religion"),
    term("skill:sleightOfHand", "skill/sleight-of-hand", "Sleight of Hand"),
    term("skill:stealth", "skill/stealth", "Stealth"),
    term("skill:survival", "skill/survival", "Survival"),
)
