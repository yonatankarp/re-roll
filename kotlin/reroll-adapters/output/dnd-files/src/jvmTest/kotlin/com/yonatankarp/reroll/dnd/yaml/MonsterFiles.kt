package com.yonatankarp.reroll.dnd.yaml

/** A claw attack that costs the action, at a foe within 5 feet, +4 to hit for 1d6 + 2 Slashing damage. */
const val A_CLAW = "{ name: Claw, activation: { cost: [action], targeting: { creatures: 1, range: 5, side: enemy }, " +
    "resolution: { kind: attack, attack: { type: weapon, flatBonus: 4 }, damage: [{ amount: { dice: 1d6, bonus: { base: 2 } }, type: slashing }] } } }"

/** A bite attack that costs the action, at a foe within 5 feet, +5 to hit for 2d4 Piercing damage. */
const val A_BITE = "{ name: Bite, activation: { cost: [action], targeting: { creatures: 1, range: 5, side: enemy }, " +
    "resolution: { kind: attack, attack: { type: weapon, flatBonus: 5 }, damage: [{ amount: { dice: 2d4 }, type: piercing }] } } }"

/** A roar that costs the action and frightens each foe within 30 feet that fails a Wisdom save. */
const val A_ROAR = "{ name: Roar, activation: { cost: [action], targeting: { creatures: 1, range: 30, side: enemy }, " +
    "resolution: { kind: save, ability: wis, dc: { base: 12 }, onFail: [{ kind: applyCondition, condition: frightened, duration: { minutes: 1 } }] } } }"

/** An attack named [name], written with [activation] in place of a plain claw's. */
fun anAttack(name: String = "Claw", activation: String) = "{ name: $name, activation: $activation }"

/** A plain claw's activation with [resolution] in place of its own. */
fun clawResolvedBy(resolution: String) =
    "{ cost: [action], targeting: { creatures: 1, range: 5, side: enemy }, resolution: $resolution }"

/**
 * The stat block a:monster/x of the adventure a, Armor Class 12, 10 Hit Points, speed 30, Dexterity 14, proficiency 2,
 * Initiative 2, a [creatureType], with [keys] written after the rest.
 */
fun aStatBlock(keys: String = "", creatureType: String = "beast") =
    "{ id: 'a:monster/x', name: X, ac: 12, hp: 10, speed: 30, " +
        "abilities: { str: 10, dex: 14, con: 12, int: 3, wis: 10, cha: 5 }, proficiency: 2, initiative: 2, " +
        "creatureType: $creatureType${if (keys.isEmpty()) "" else ", $keys"} }"

/** The stat block a:monster/x, as [aStatBlock] writes it with [keys], as D&D reads it. */
fun aMonsterWith(keys: String = "", creatureType: String = "beast"): MonsterEntry =
    readOf("monsters/m.yaml", "a:monster/x", aStatBlock(keys, creatureType))

/** What the author of the adventure a is told of the stat block a:monster/x written with [keys]. */
fun toldOfAMonsterWith(keys: String = "", creatureType: String = "beast"): List<String> =
    toldOf("monsters/m.yaml", aStatBlock(keys, creatureType))
