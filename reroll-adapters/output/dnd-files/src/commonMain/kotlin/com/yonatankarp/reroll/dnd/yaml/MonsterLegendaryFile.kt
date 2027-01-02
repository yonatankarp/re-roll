package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A stat block's Legendary Actions, read beside its [printed] actions: how many it takes between two of its own turns
 * (`uses`), its higher count in its lair, no fewer, which plays in a fight its encounter says is fought in that lair,
 * and its options, each at its place. An option plays where it costs one use (`cost: 1`), says
 * whether it is taken only once between two of its own turns (`oncePerRound`) and may say whether it moves first
 * (`moves`, up to half its Speed; not where it says nothing), and makes one action (`makes`, one name) the stat block
 * prints by that name, plays and can use every turn: an attack, each of its projectiles its own attack roll, or a save
 * it forces, as a dragon's Mind Jolt casts the Mind Spike its Spellcasting prints. `spell` says whether it casts a
 * spell: where written it must say what the action it makes is, a spell or not, as the action is played as it is
 * printed, so an option that casts a spell is never played as one that does not. A teleport of so many feet before the
 * attack (`teleport`) is told, and the attack plays alone.
 *
 * Every other option is told, each piece the rules do not play told, and keeps its place: one costing other than one
 * use, or not saying, or not saying whether it is taken once a round, one making several actions or none, or an
 * action printed under no such name, of limited use or told, and one written inline (`activation`), whatever it casts. Legendary
 * Actions none of whose options play are told whole, and the stat block plays without them.
 */
internal fun legendaryOf(printed: List<PrintedRead>): Reads<Monster.Legendary> = Keys.map {
    val uses = required("uses", Values.whole(least = 1))
    val usesInLair = optional("usesInLair", Values.whole(least = uses ?: 1))
    val options = required("actions", Values.list(legendaryOption(printed), atLeastOne = true))
    if (options != null && options.none { it is Monster.Legendary.Option.Makes }) tellWhole("legendary")
    uses?.let { options?.takeIf { it.any { option -> option is Monster.Legendary.Option.Makes } }?.let { Monster.Legendary(uses, it, usesInLair) } }
}

// One legendary option, as [legendaryOf] says, against the stat block's [printed] actions.
private fun legendaryOption(printed: List<PrintedRead>): Reads<Monster.Legendary.Option> = Keys.map {
    val toldBefore = told
    val name = required("name", PRINTED_NAME)
    val cost = optional("cost", Values.whole(least = 1))
    if (cost == null && !has("cost") || cost != null && cost != 1) tellAt("cost", "cost")
    val oncePerRound = optional("oncePerRound", Values.trueOrFalse)
    if (!has("oncePerRound")) tellAt("oncePerRound", "oncePerRound")
    val moves = optional("moves", Values.trueOrFalse) ?: false
    val spell = optional("spell", Values.trueOrFalse)
    val teleport = optional("teleport", Values.whole(least = 1))
    notPlayed("activation")
    val makes = optional("makes", Values.list(PRINTED_NAME, atLeastOne = true))
    if (makes == null && !has("activation") || makes != null && makes.size != 1) tellAt("makes", "makes")
    val place = makes?.singleOrNull()?.let { named ->
        printed.indexOfFirst { read ->
            when (val action = read.printed) {
                is Monster.Action -> action.name == named && action.uses == null
                // A save Reaction is set off by its trigger alone, never made as a Legendary Action.
                is Monster.SaveAction -> action.name == named && action.uses == null && action.reaction == null
                // shortcut: a legendary option that makes a sure action is told, weaker than printed; upgrade when
                // legendary actions play one.
                is Monster.SureAction, is Monster.Told, is Monster.Parry, is Monster.DamageCut, is Monster.Redirect -> false
            }
        }.takeIf { it >= 0 } ?: tellAt("makes", "makes")
    }
    val made = place?.let { printed[it].printed }?.let { (it as? Monster.Action)?.spell ?: (it as? Monster.SaveAction)?.spell }
    if (spell != null && made != null && spell != made) tellAt("spell", "spell")
    val plays = place != null && oncePerRound != null && told == toldBefore
    // shortcut: the teleport printed before the attack is told, and the attack plays alone, weaker than printed.
    if (teleport != null) tellAt("teleport", "teleport")
    name?.let {
        if (plays) {
            Monster.Legendary.Option.Makes(it, place, oncePerRound, moves)
        } else {
            Monster.Legendary.Option.Told
        }
    }
}
