package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.grid.ground.LightSensitivity
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

// The sizes the rules play as they play a Medium creature among Medium ones, and those they do not play yet: a Tiny,
// Huge or Gargantuan creature is moved through, shoved and dragged otherwise.
private val PLAYED_SIZES = Words.sizes.slice(Words.sizes.indexOf("small")..Words.sizes.indexOf("large")).associateWith { }
private val UNPLAYED_SIZES = Words.sizes.toSet() - PLAYED_SIZES.keys

/**
 * A stat block read from its file into the monster the rules play: its Armor Class, Hit Points, walking speed, ability
 * scores, proficiency bonus, saving throw proficiencies, Initiative, creature type where it prints one, damage
 * defences, condition immunities, Bonus Action tactics, dice dealt besides with Advantage, its sensitivity to light,
 * Multiattack, actions and printed text. A shape-changer plays the actions of the first shape it prints, as it starts in that one and keeps it.
 * Its other speeds, a size the rules do not play, its features, shapes, legendary and lair actions, and every passive
 * and action the rules do not play are told. An attack plays without its riders on a hit or a miss, each
 * told, as they only add to what it does. An action left out keeps its place, so the actions after it are known by
 * theirs, and a stat block plays the actions it can, with the rest told. One printing actions of which none plays is
 * fielded with nothing to do but move and take the actions any creature takes, so it is told whole besides.
 */
internal fun readMonster(item: Yaml): Decoded<MonsterEntry> = Keys.entry(item) {
    val (id, replaces) = base()
    val name = required("name", Values.words)
    val armorClass = required("ac", Values.whole())
    val hp = required("hp", Values.whole(least = 1))
    val speed = required("speed", Values.whole())
    optional("speeds", SPEEDS)
    optional("size", Values.oneOf(PLAYED_SIZES, UNPLAYED_SIZES))
    val abilities = required("abilities", ABILITY_SCORES)
    val proficiency = required("proficiency", Values.whole())
    val saves = optional("saves", Values.list(Values.oneOf(Words.abilities))).orEmpty()
    val initiative = required("initiative", Values.whole())
    val creatureType = optional("creatureType", CREATURE_TYPE)
    notPlayed("features")
    val traits = optional("passives", Values.list(MONSTER_PASSIVE)).orEmpty()
    val multiattack = optional("multiattack", Values.whole(least = 1)) ?: 1
    val actions = optional("actions", Values.list(printedAction(Shapes.of(written("shapes"))))).orEmpty()
    optional("shapes", Values.list(SHAPE, atLeastOne = true))?.let { tellAt("shapes", "shapes") }
    notPlayed("legendary", "legendaryResistance", "lairActions")
    val text = optional("text", Values.text)
    if (actions.isNotEmpty() && actions.none { it is Monster.Action }) tellWhole("monster")
    val defences = Defences().apply { traits.forEach { take(it) } }
    if (defences.advantageDamage.size > 1) tellAt("passives", "extraDamage")
    if (
        id != null && name != null && armorClass != null && hp != null && speed != null && abilities != null &&
        proficiency != null && initiative != null && (creatureType != null || !has("creatureType"))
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
        )
        MonsterEntry(id, replaces, name, monster)
    } else {
        null
    }
}

// A shape a shape-changer prints, named; what it changes is the first shape's alone, as it never takes another, so the
// shapes are told whole.
private val SHAPE: Reads<Unit> = Keys.map {
    required("name", PRINTED_NAME)
    leaveTheRest()
}

// A walking speed is the stat block's own; its other speeds are not played yet.
private val SPEEDS: Reads<Unit> = Keys.map {
    required("walk", Values.whole())
    notPlayed("fly", "swim", "climb", "burrow")
}

// A creature type, written in any case.
private val CREATURE_TYPE: Reads<Monster.CreatureType> = { value, at, found ->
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
    val conditionImmunities = mutableSetOf<Condition>()
    val tactics = mutableSetOf<Tactic>()
    val advantageDamage = mutableListOf<DiceExpression>()
    var lightSensitivity: LightSensitivity? = null

    fun take(trait: MonsterTrait) {
        when (trait) {
            is MonsterTrait.Resists -> resistances += trait.type
            is MonsterTrait.VulnerableTo -> vulnerabilities += trait.type
            is MonsterTrait.ImmuneTo -> immunities += trait.type
            is MonsterTrait.Absorbs -> absorbs += trait.types
            is MonsterTrait.ImmuneToCondition -> conditionImmunities += trait.condition
            is MonsterTrait.BonusTactics -> tactics += trait.tactics
            is MonsterTrait.AdvantageDamage -> advantageDamage += trait.dice
            is MonsterTrait.LightSensitive -> lightSensitivity = trait.sensitivity
        }
    }

    fun response() = DamageResponse(emptyList(), resistances, vulnerabilities, immunities, absorbs)
}
