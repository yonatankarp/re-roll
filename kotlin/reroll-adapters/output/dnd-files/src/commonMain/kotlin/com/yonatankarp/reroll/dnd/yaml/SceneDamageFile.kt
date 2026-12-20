package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.system.DndEffect.SceneDamage
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A trap's or a hazard's damage outside a fight: its dice, a bonus to each hit (none unless written), how many hits
 * (one unless written), its type, whom it catches (the player's character unless written) and the save each makes, if
 * any. That it is a trap's, which a Thief's Thimble would take, is told.
 */
internal val sceneDamage: Reads<SceneDamage> = Keys.map {
    val dice = required("dice", DICE)
    val bonus = optional("bonus", Values.whole()) ?: 0.takeUnless { has("bonus") }
    val hits = optional("times", HITS) ?: SceneDamage.Hits.Fixed(1).takeUnless { has("times") }
    val type = required("type", Values.oneOf(Words.damageTypes))
    val whom = optional("who", Values.oneOf(WHOM)) ?: SceneDamage.Whom.Player.takeUnless { has("who") }
    when (optional("trap", Values.trueOrFalse)) {
        true -> tellAt("trap", "trap")
        false -> refuse("trap", Problem.InvalidInput)
        null -> Unit
    }
    val save = optional("save", SAVE)
    val wellWritten = save != null || !has("save")
    if (dice != null && bonus != null && hits != null && type != null && whom != null && wellWritten) {
        SceneDamage(dice, bonus, hits, type, whom, save)
    } else {
        null
    }
}

private val WHOM = mapOf("player" to SceneDamage.Whom.Player, "party" to SceneDamage.Whom.Party)

// A number of hits from 1, or dice of any sides rolled for it, as 1d3.
private val HITS: Reads<SceneDamage.Hits> = { value, at, found ->
    when (value) {
        is Yaml.Text -> ROLLED.matchEntire(value.text)?.destructured?.let { (count, sides) ->
            val counted = count.toIntOrNull()
            val sided = sides.toIntOrNull()
            if (counted != null && sided != null) SceneDamage.Hits.Rolled(counted, sided) else null
        } ?: null.also { found.flaws += Flaw(at, Problem.InvalidInput) }
        null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
            Values.whole(least = 1)(value, at, found)?.let(SceneDamage.Hits::Fixed)
    }
}

private val ROLLED = Regex("([1-9][0-9]*)d([1-9][0-9]*)")

// The save: its ability, a DC of 1 or more, and half the damage on a success unless it says none.
private val SAVE: Reads<SceneDamage.Save> = Keys.map {
    val ability = required("ability", Values.oneOf(Words.abilities))
    val dc = required("dc", difficulty)
    val half = optional("onSuccess", Values.oneOf(ON_SUCCESS)) ?: true.takeUnless { has("onSuccess") }
    if (ability != null && dc != null && half != null) SceneDamage.Save(ability, dc, half) else null
}

private val ON_SUCCESS = mapOf("half" to true, "none" to false)
