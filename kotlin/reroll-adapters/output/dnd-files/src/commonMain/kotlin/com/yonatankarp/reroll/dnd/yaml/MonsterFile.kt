package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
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
private val PLAYED_SIZES = mapOf("small" to Unit, "medium" to Unit, "large" to Unit)
private val UNPLAYED_SIZES = setOf("tiny", "huge", "gargantuan")

private val CREATURE_TYPES = Monster.CreatureType.entries.associateBy { it.name.lowercase() }

/**
 * A stat block read from its file into the monster the rules play: its Armor Class, Hit Points, walking speed, ability
 * scores, proficiency bonus, saving throw proficiencies, Initiative, creature type where it prints one, damage
 * defences, condition immunities, Bonus Action tactics, dice dealt besides with Advantage, Multiattack, actions and
 * printed text. Its other speeds, a size the rules do not play, its features, shapes, legendary and lair actions, and
 * every passive and action the rules do not play are told. An attack plays without its riders on a hit or a miss, each
 * told, as they only add to what it does. An action left out shifts the place every later one is known by, and an
 * attack left out changes what a Multiattack makes, so a stat block with either is told whole and plays nothing, as is
 * one printing actions of which none plays, which would otherwise be fielded with nothing to do. A stat block plays
 * when every action left out follows those that play, no attack costing the action is left out, and it plays an action
 * or prints none.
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
    val actions = optional("actions", Values.list(PRINTED_ACTION)).orEmpty()
    notPlayed("shapes", "legendary", "legendaryResistance", "lairActions")
    val text = optional("text", Values.text)
    val played = actions.takeWhile { it.played != null }.mapNotNull { it.played }
    val leftOut = actions.drop(played.size)
    val keepsPlaces = leftOut.all { it.played == null }
    val keepsAttacks = leftOut.none { it.attackWithTheAction }
    val acts = played.isNotEmpty() || actions.isEmpty()
    if (!keepsPlaces || !keepsAttacks || !acts) tellWhole("monster")
    val defences = Defences().apply { traits.forEach { take(it) } }
    if (defences.advantageDamage.size > 1) tellAt("passives", "extraDamage")
    val monster = if (
        keepsPlaces && keepsAttacks && acts && armorClass != null && hp != null && speed != null && abilities != null &&
        proficiency != null && initiative != null && (creatureType != null || !has("creatureType"))
    ) {
        Monster(
            armorClass, hp, abilities, proficiency, multiattack, played, text,
            initiative = initiative,
            speed = speed,
            damageResponse = defences.response(),
            advantageDamage = defences.advantageDamage.firstOrNull(),
            bonusTactics = defences.tactics,
            creatureType = creatureType,
            saves = saves.toSet(),
            conditionImmunities = defences.conditionImmunities,
        )
    } else {
        null
    }
    if (id != null && name != null) MonsterEntry(id, replaces, name, monster) else null
}

// A walking speed is the stat block's own; its other speeds are not played yet.
private val SPEEDS: Reads<Unit> = Keys.map {
    required("walk", Values.whole())
    notPlayed("fly", "swim", "climb", "burrow")
}

// A creature type, written in any case.
private val CREATURE_TYPE: Reads<Monster.CreatureType> = { value, at, found ->
    Values.text(value, at, found)?.let { written ->
        CREATURE_TYPES[written.lowercase()]
            ?: null.also { found.flaws += Flaw(at, Problem.NotOneOf(CREATURE_TYPES.keys.toList())) }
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

    fun take(trait: MonsterTrait) {
        when (trait) {
            is MonsterTrait.Resists -> resistances += trait.type
            is MonsterTrait.VulnerableTo -> vulnerabilities += trait.type
            is MonsterTrait.ImmuneTo -> immunities += trait.type
            is MonsterTrait.Absorbs -> absorbs += trait.types
            is MonsterTrait.ImmuneToCondition -> conditionImmunities += trait.condition
            is MonsterTrait.BonusTactics -> tactics += trait.tactics
            is MonsterTrait.AdvantageDamage -> advantageDamage += trait.dice
        }
    }

    fun response() = DamageResponse(emptyList(), resistances, vulnerabilities, immunities, absorbs)
}
