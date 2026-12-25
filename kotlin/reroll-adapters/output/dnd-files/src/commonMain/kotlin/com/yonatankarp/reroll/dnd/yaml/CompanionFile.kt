package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A companion, a creature whose numbers come from whoever brings it, as a summoned spirit, which the rules do not play
 * yet: its name, size, Armor Class, Hit Points and Speed as printed, its ability scores, its text and how a spell that
 * summons it would play it (`play`), checked, kept by its id and told whole as not played yet.
 */
internal fun readCompanion(item: Yaml): Decoded<UnplayedEntry> = Keys.entry(item) {
    val (id, replaces, library) = base()
    val read = listOf(
        required("name", Values.words),
        required("ac", Values.words),
        required("hp", Values.words),
        required("speed", Values.words),
        required("abilities", ABILITY_SCORES),
        required("text", Values.words),
    )
    optional("size", Values.oneOf(Words.sizes.associateWith { }))
    optional("play", PLAY)
    id?.takeIf { read.all { it != null } }?.let {
        tellWhole(it.kind)
        UnplayedEntry(it, replaces, library)
    }
}

// Its numbers as printed for the spell's own level and what each level above adds, its stat block's pieces as a
// monster's are written, the forms the caster picks from, and its numbers worked out from its owner's.
private val PLAY: Reads<Unit> = Keys.map {
    val read = listOf(
        required("level", Values.whole(least = 1, most = 9)),
        required("ac", Values.whole()),
        required("hp", Values.whole(least = 1)),
        required("speed", Values.whole()),
    )
    optional("speeds", SPEEDS)
    optional("saves", Values.list(Values.oneOf(Words.abilities)))
    optional("creatureType", CREATURE_TYPE)
    optional("passives", Values.checked(Values.list(MONSTER_PASSIVE)))
    optional("multiattack", Values.whole(least = 1))
    optional("actions", Values.list(ACTION))
    optional("acPerLevel", Values.whole())
    optional("hpPerLevel", Values.whole())
    optional("halfLevelAttacks", Values.trueOrFalse)
    val forms = optional("forms", Values.list(FORM))
    if (forms != null && forms.size < 2) refuse("forms", Problem.TooFew(2))
    optional("owner", OWNER)
    if (read.all { it != null }) Unit else null
}

// A form the caster picks as it casts, with the numbers it changes and its own traits.
private val FORM: Reads<Unit> = Keys.map {
    val name = required("name", Values.words)
    optional("ac", Values.whole())
    optional("hp", Values.whole())
    optional("speed", Values.whole())
    optional("speeds", SPEEDS)
    optional("passives", Values.checked(Values.list(PASSIVE)))
    name?.let { }
}

// A lasting companion's Hit Points, and its Armor Class, from its owner's numbers.
private val OWNER: Reads<Unit> = Keys.map {
    val hp = required("hp", FORMULA)
    optional("ac", FORMULA)
    hp?.let { }
}

// An action of its stat block: its name and what it does, as a feature's activation is written, since its attacks and
// save DCs are the caster's, with its recharge, its uses a day and the forms it is used in.
private val ACTION: Reads<Unit> = Keys.map {
    val name = required("name", Values.words)
    val activation = required("activation", Values.checked(ACTIVATION))
    optional("recharge", Values.whole(least = 2, most = 6))
    optional("perDay", Values.whole(least = 1))
    optional("shapes", Values.list(Values.words, atLeastOne = true))
    if (name != null && activation != null) Unit else null
}
