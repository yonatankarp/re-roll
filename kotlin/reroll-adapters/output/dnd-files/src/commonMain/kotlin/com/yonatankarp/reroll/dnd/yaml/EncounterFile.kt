package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Found
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * An encounter of an adventure, all but what the story does when it ends: its `id`, the `battlemap` it is fought on, if
 * any, the `monsters` it fields, each by id and so many of it, 1 unless written, and the `loot` the party finds if it
 * wins, and whether it is fought in `sunlight`, written only as true. Fought in a lair, it is not played yet and its lair's
 * actions are left off. Once its keys read well, what the rules find wrong with the encounter as a whole is told at the
 * key it is about.
 */
internal fun readEncounter(encounter: Yaml.Mapping): Decoded<DndEncounter> {
    val found = Found()
    val read = Keys.map {
        val id = required("id", Values.words)?.let(Encounter::Id)
        val map = optional("battlemap", battlemap)
        val monsters = required("monsters", Values.list(fielded, atLeastOne = true))
        val spoils = optional("loot", loot)
        notPlayedWhenTrue("lair")
        val sunlight = optional("sunlight", sunlight)
        val wellWritten = (map != null || !has("battlemap")) && (spoils != null || !has("loot")) &&
            (sunlight != null || !has("sunlight"))
        if (id != null && monsters != null && wellWritten) Written(id, monsters, map, spoils, sunlight == true) else null
    }(encounter, "", found)
    return decoded(read?.let { encounterOf(it, found) }, found)
}

// An encounter's keys as they read, before the rules look at it as a whole.
private class Written(
    val id: Encounter.Id,
    val monsters: List<DndEncounter.Fielded>,
    val map: Battlemap?,
    val loot: DndEncounter.Loot?,
    val sunlight: Boolean,
)

// So many of one monster, by its id: 1 unless written.
private val fielded: Reads<DndEncounter.Fielded> = Keys.map {
    val monster = required("monster", Values.contentId)
    val count = optional("count", Values.whole(least = 1)) ?: 1.takeUnless { has("count") }
    if (monster != null && count != null) DndEncounter.Fielded(monster, count) else null
}

// Fought in sunlight: written only as true.
private val sunlight: Reads<Boolean> = { value, at, found ->
    when (Values.trueOrFalse(value, at, found)) {
        true -> true
        false -> null.also { found.flaws += Flaw(at, Problem.InvalidInput) }
        null -> null
    }
}

private fun encounterOf(written: Written, found: Found): DndEncounter? =
    when (val result = DndEncounter.of(written.id, written.monsters, written.map, written.loot, written.sunlight)) {
        is DndEncounter.Result.Built -> result.encounter
        is DndEncounter.Result.Refused -> null.also { found.flaws += result.findings.map(::flawOf) }
    }

private fun flawOf(finding: DndEncounter.Finding): Flaw = when (finding) {
    DndEncounter.Finding.NoMonsters -> Flaw("monsters", Problem.TooFew(1))
    is DndEncounter.Finding.NameFieldedTwice -> Flaw("monsters", Problem.InvalidInput)
    is DndEncounter.Finding.TooFewStarts ->
        Flaw("battlemap.monsters", Problem.TooFew(finding.monsters.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()))
}
