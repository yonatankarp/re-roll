package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.grid.ground.LightSensitivity
import com.yonatankarp.reroll.dnd.grid.ground.Passage
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

// A stat block's size limits what pushes, shoves and grapples it (#351), and a Tiny, Huge or Gargantuan one is told as
// well: every size takes a Medium creature's space, so such a creature is moved through and dragged as one (#238 D40).
private val SIZE = Values.oneOf(Words.sizeOf).toldFor(Words.unplayedSizes)

/**
 * A stat block read from its file into the monster the rules play: its Armor Class, Hit Points, walking speed, ability
 * scores, proficiency bonus, saving throw proficiencies, Initiative, creature type where it prints one, damage
 * defences, condition immunities, Bonus Action tactics, dice dealt besides with Advantage, its sensitivity to light,
 * Multiattack, actions, the
 * Rampage it prints ([rampageOf]) and printed text, what it breathes (`breathes`: air, water or both, air alone unless
 * written), how long it holds its breath (`holdBreath`, in minutes), and whether water harms it (`waterSusceptible`). A shape-changer
 * keeps every action with the shapes it is printed for and the shapes it prints ([SHAPE]), and starts in the first.
 * Its size limits what pushes, shoves and grapples it, a size the rules do not play whole told as well; its other speeds and its challenge rating (`cr`) are kept to be read, and play nothing yet. Its Legendary Resistance plays, and its Legendary Actions that make a printed attack ([legendaryOf]); its features, the rest of its legendary actions, its lair actions, and every passive
 * and action the rules do not play are told. An attack plays without its riders on a hit or a miss, each
 * told, as they only add to what it does. An action left out keeps its place, so the actions after it are known by
 * theirs, and a stat block plays the actions it can, with the rest told. One printing actions of which none plays is
 * fielded with nothing to do but move and take the actions any creature takes, so it is told whole besides. It plays
 * wholly where nothing of it is told.
 */
internal fun readMonster(item: Yaml): Decoded<MonsterEntry> = Keys.entry(item) {
    val toldBefore = told
    val (id, replaces, library) = base()
    val name = required("name", Values.words)
    val armorClass = required("ac", Values.whole())
    val hp = required("hp", Values.whole(least = 1))
    val speed = required("speed", Values.whole())
    val speeds = optional("speeds", SPEEDS).orEmpty()
    val size = optional("size", SIZE)
    val challenge = optional("cr", CHALLENGE)
    val abilities = required("abilities", ABILITY_SCORES)
    val proficiency = required("proficiency", Values.whole())
    val saves = optional("saves", Values.list(Values.oneOf(Words.abilities))).orEmpty()
    val initiative = required("initiative", Values.whole())
    val creatureType = optional("creatureType", CREATURE_TYPE)
    notPlayed("features")
    val traits = optional("passives", Values.list(MONSTER_PASSIVE)).orEmpty()
    val multiattack = optional("multiattack", Values.whole(least = 1)) ?: 1
    val shapes = optional("shapes", Values.list(SHAPE, atLeastOne = true)).orEmpty()
    val printed = optional("actions", Values.list(printedAction(shapes.map { it.name }, attacksOf(written("actions"))))).orEmpty()
    val actions = printed.map { it.printed }
    val rampage = rampageOf(printed)
    val legendaryResistance = optional("legendaryResistance", LEGENDARY_RESISTANCE)
    val legendary = optional("legendary", legendaryOf(printed))
    notPlayed("lairActions")
    val text = optional("text", Values.text)
    val breathes = optional("breathes", BREATHES)
    val holdBreath = optional("holdBreath", HOLD_BREATH)
    val waterSusceptible = optional("waterSusceptible", Values.trueOrFalse) ?: false
    if (actions.isNotEmpty() && actions.none { it is Monster.Action }) tellWhole("monster")
    val defences = Defences().apply { traits.forEach { take(it) } }
    if (defences.advantageDamage.size > 1) tellAt("passives", "extraDamage")
    if (
        id != null && name != null && armorClass != null && hp != null && speed != null && abilities != null &&
        proficiency != null && initiative != null && (creatureType != null || !has("creatureType")) &&
        (breathes != null || !has("breathes")) && (holdBreath != null || !has("holdBreath"))
    ) {
        val monster = Monster(
            armorClass, hp, abilities, proficiency, multiattack, actions, text,
            initiative = initiative,
            speed = speed,
            damageResponse = defences.response(),
            advantageDamage = defences.advantageDamage.firstOrNull(),
            bonusTactics = defences.tactics,
            creatureType = creatureType,
            saves = saves.toSet(),
            conditionImmunities = defences.conditionImmunities,
            lightSensitivity = defences.lightSensitivity,
            rampage = rampage,
            immuneToExhaustion = defences.immuneToExhaustion,
            speeds = speeds,
            size = size,
            breathesWater = breathes?.any { it } == true,
            holdBreath = holdBreath,
            waterSusceptible = waterSusceptible,
            legendaryResistance = legendaryResistance,
            legendary = legendary,
            magicResistance = defences.magicResistance,
            challenge = challenge,
            packTactics = defences.packTactics,
            passage = defences.passage,
            shapes = shapes,
            printedFor = printed.withIndex().mapNotNull { (place, it) -> it.shapes?.let { shapes -> place to shapes } }.toMap(),
            wholly = told == toldBefore,
            undeadFortitude = defences.undeadFortitude,
            regeneration = defences.regeneration,
        )
        MonsterEntry(id, replaces, library, name, monster, printed.withIndex().filter { it.value.unmarked }.map { it.index }.toSet())
    } else {
        null
    }
}

// A shape a shape-changer prints, named, with its size, walking speed, other speeds and whether it makes its
// Multiattack, where it prints them; its passives are told, as it plays its stat block's own in every shape.
// shortcut: shape-passives: a shape's own passives (a weretiger's Prowl) are told and its stat block's play in it
// (weaker where a shape adds one); upgrade when a shape's passives replace its stat block's.
private val SHAPE: Reads<Monster.Shape> = Keys.map {
    val name = required("name", PRINTED_NAME)
    val size = optional("size", SIZE)
    val speed = optional("speed", Values.whole())
    val speeds = optional("speeds", SPEEDS)
    val multiattack = optional("multiattack", Values.trueOrFalse) ?: true
    if ((written("passives") as? Yaml.Sequence)?.items.orEmpty().isNotEmpty()) tellAt("passives", "passives")
    leaveTheRest()
    name?.let { Monster.Shape(it, size, speed, speeds, multiattack) }
}

// Legendary Resistance's uses a day, and its higher count in the monster's lair, no fewer, which plays in a fight its
// encounter says is fought in that lair.
private val LEGENDARY_RESISTANCE: Reads<Monster.LegendaryResistance> = Keys.map {
    val perDay = required("perDay", Values.whole(least = 1))
    val inLair = optional("inLair", Values.whole(least = perDay ?: 1))
    perDay?.let { Monster.LegendaryResistance(it, inLair) }
}

// What a stat block breathes, air, water or both, written as a list: each breath read as whether it is water's.
private val BREATHES: Reads<List<Boolean>> =
    Values.list(Values.oneOf(mapOf("air" to false, "water" to true)), atLeastOne = true)

// The minutes a stat block holds its breath, as a crocodile's hour.
private val HOLD_BREATH: Reads<Int> = Keys.map { required("minutes", Values.whole(least = 1)) }

// A walking speed is the stat block's own; its other speeds are kept to be read, and a Swim Speed plays in deep water.
// shortcut: a flier, climber or burrower moves as a walker; upgrade with #238 D40.
internal val SPEEDS: Reads<Map<Monster.Movement, Int>> = Keys.map {
    required("walk", Values.whole())
    Monster.Movement.entries.mapNotNull { movement ->
        optional(movement.name.lowercase(), Values.whole())?.let { movement to it }
    }.toMap()
}

// A creature type, written in any case.
internal val CREATURE_TYPE: Reads<CreatureType> = { value, at, found ->
    Values.text(value, at, found)?.let { written ->
        Words.creatureTypes[written.lowercase()]
            ?: null.also { found.flaws += Flaw(at, Problem.NotOneOf(Words.creatureTypes.keys.toList())) }
    }
}

// What a stat block's passives give it together, each defence counted once, in the order written.
private class Defences {
    private val resistances = mutableSetOf<DamageType>()
    private val vulnerabilities = mutableSetOf<DamageType>()
    private val immunities = mutableSetOf<DamageType>()
    private val absorbs = mutableSetOf<DamageType>()
    private val nonmagicalResistances = mutableSetOf<DamageType>()
    private val nonmagicalImmunities = mutableSetOf<DamageType>()
    val conditionImmunities = mutableSetOf<Condition>()
    var immuneToExhaustion = false
    val tactics = mutableSetOf<Tactic>()
    val advantageDamage = mutableListOf<DiceExpression>()
    var lightSensitivity: LightSensitivity? = null
    var magicResistance = false
    var packTactics = false
    var passage: Passage? = null
    var undeadFortitude = false
    var regeneration: Monster.Regeneration? = null

    fun take(trait: MonsterTrait) {
        when (trait) {
            is MonsterTrait.Resists -> (if (trait.nonmagicalOnly) nonmagicalResistances else resistances) += trait.type
            is MonsterTrait.VulnerableTo -> vulnerabilities += trait.type
            is MonsterTrait.ImmuneTo -> (if (trait.nonmagicalOnly) nonmagicalImmunities else immunities) += trait.type
            is MonsterTrait.Absorbs -> absorbs += trait.types
            is MonsterTrait.ImmuneToCondition -> conditionImmunities += trait.condition
            MonsterTrait.ImmuneToExhaustion -> immuneToExhaustion = true
            is MonsterTrait.BonusTactics -> tactics += trait.tactics
            is MonsterTrait.AdvantageDamage -> advantageDamage += trait.dice
            is MonsterTrait.LightSensitive -> lightSensitivity = trait.sensitivity
            MonsterTrait.MagicResistance -> magicResistance = true
            MonsterTrait.PackTactics -> packTactics = true
            is MonsterTrait.MovesThrough -> passage = trait.passage
            MonsterTrait.UndeadFortitude -> undeadFortitude = true
            is MonsterTrait.Regenerates -> regeneration = trait.regeneration
        }
    }

    fun response() = DamageResponse(emptyList(), resistances, vulnerabilities, immunities, absorbs, nonmagicalResistances, nonmagicalImmunities)
}

// The places of the actions written as attacks, by their names, so a Reaction may make one of them by name.
private fun attacksOf(actions: Yaml?): Map<String, Int> =
    (actions as? Yaml.Sequence)?.items.orEmpty().withIndex().mapNotNull { (place, action) ->
        val written = action as? Yaml.Mapping
        val resolution = (written?.get("activation") as? Yaml.Mapping)?.get("resolution") as? Yaml.Mapping
        val name = (written?.get("name") as? Yaml.Text)?.text
        name?.takeIf { (resolution?.get("kind") as? Yaml.Text)?.text == "attack" }?.let { it to place }
    }.toMap()
