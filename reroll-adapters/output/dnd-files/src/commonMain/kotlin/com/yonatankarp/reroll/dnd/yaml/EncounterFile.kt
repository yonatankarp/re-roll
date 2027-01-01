package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.encounter.Arrives
import com.yonatankarp.reroll.dnd.encounter.Break
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Shape
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Found
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * An encounter of an adventure, all but what the story does when it ends: its `id`, the `battlemap` it is fought on, if
 * any, the `monsters` it fields, each by id and so many of it, 1 unless written, and the `loot` the party finds if it
 * wins, each monster with what the fight does with it as it goes on ([fielded]), and whether it is fought in
 * `sunlight` or wholly `underwater`, each written only as true; in sunlight its map's fixed lights are told, lighting
 * no square brighter than Dim. Its `lair` is whose lair it is fought in: `true` for the one legendary creature it
 * fields, the id of a monster it fields, whose first creature it is, or `false` for no one's. An encounter marked
 * `apart: true` is fought by those the story set apart from the party alone, and one not marked is the fight of those
 * not apart; a marked one must say what happens if they lose, which the rulebook holds it to. Once its keys read
 * well, what the rules find wrong with the encounter as a whole is told at the key it is about.
 */
internal fun readEncounter(encounter: Yaml.Mapping): Decoded<DndEncounter> {
    val found = Found()
    val read = Keys.map {
        val id = required("id", Values.words)?.let(Encounter::Id)
        val map = optional("battlemap", battlemap)
        val lines = required("monsters", Values.list(line, atLeastOne = true))
        val monsters = lines?.let { fieldedOf(it, found) }
        val spoils = optional("loot", loot)
        val lair = optional("lair", lairOf)
        val sunlight = optional("sunlight", onlyTrue)
        val underwater = optional("underwater", onlyTrue)
        val apart = optional("apart", Values.trueOrFalse)
        // shortcut: a map's fixed lights under the sky in daylight light no square brighter than Dim, as nothing keeps
        // their light apart from the sun's (weaker: less light); upgrade when the ground does.
        if (sunlight == true && map?.lights.orEmpty().isNotEmpty()) tellAt("battlemap", "lights")
        val wellWritten = (map != null || !has("battlemap")) && (spoils != null || !has("loot")) &&
            (sunlight != null || !has("sunlight")) && (underwater != null || !has("underwater")) &&
            (lair != null || !has("lair")) && (apart != null || !has("apart"))
        if (id != null && monsters != null && wellWritten) {
            Written(id, monsters, map, spoils, sunlight == true, underwater == true, lair?.lair, apart == true)
        } else {
            null
        }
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
    val underwater: Boolean,
    val lair: DndEncounter.Lair?,
    val apart: Boolean,
)

/**
 * So many of one monster, by its id: 1 unless written, there from the start unless it `arrives` in a round, 2 or later, or at an Initiative count in one,
 * or once a creature of another line's monster is Bloodied, and with what makes it flee or surrender and how many of it
 * falling wins the fight, 1 to all of them. One that flees or surrenders `unnumbered`, at no point written, is told and
 * left out of the fight, as it would play stronger fielded, and so is one whose break or arrival waits on a monster left
 * out ([fieldedOf]).
 */
private val fielded: Reads<DndEncounter.Fielded> = Keys.map {
    val monster = required("monster", Values.contentId)
    val count = optional("count", Values.whole(least = 1)) ?: 1.takeUnless { has("count") }
    val arrives = optional("arrives", arrival)
    val flees = optional("flees", breaking("flees"))
    val surrenders = optional("surrenders", breaking("surrenders"))
    val endsFight = optional("endsFight", falling)
    val tooMany = endsFight != null && count != null && endsFight > count
    if (tooMany) refuse("endsFight", Problem.TooBig(count))
    // A key read as nothing was told or refused where it is written, and leaves the monster out.
    val wellWritten = (arrives != null || !has("arrives")) && (flees != null || !has("flees")) &&
        (surrenders != null || !has("surrenders")) && (endsFight != null || !has("endsFight")) && !tooMany
    if (monster != null && count != null && wellWritten) {
        DndEncounter.Fielded(monster, count, arrives, flees, surrenders, endsFight)
    } else {
        null
    }
}

// A line as read: fielded, or left out of the fight with its monster named.
private sealed interface Line {
    class Fielded(val at: String, val fielded: DndEncounter.Fielded) : Line

    class LeftOut(val monster: ContentId) : Line
}

// A line read well is fielded or, read as nothing without a flaw, left out; one with a flaw is nothing.
private val line: Reads<Line> = { value, at, found ->
    val before = found.flaws.size
    fielded(value, at, found)?.let { Line.Fielded(at, it) }
        ?: (value as? Yaml.Mapping)?.get("monster")?.let { Values.contentId(it, "$at.monster", Found()) }
            ?.takeIf { found.flaws.size == before }?.let(Line::LeftOut)
}

/**
 * The lines fielded, once each whose break waits on more of a monster falling than is fielded, as some of it is on a
 * line left out, is itself told and left out, so it never fights on past the point it would give up, and each that
 * arrives once a monster only on lines left out is Bloodied, as it would never come.
 */
private fun fieldedOf(lines: List<Line>, found: Found): List<DndEncounter.Fielded> {
    var left = lines.filterIsInstance<Line.LeftOut>().map { it.monster }.toSet()
    var kept = lines.filterIsInstance<Line.Fielded>()
    while (true) {
        val counts = kept.groupBy { it.fielded.monster }.mapValues { (_, each) -> each.sumOf { it.fielded.count } }
        val breaking = kept.filter { each ->
            listOfNotNull(each.fielded.flees, each.fielded.surrenders).filterIsInstance<Break.Falls>().any { falls ->
                falls.monsters.any { it in left && falls.count > (counts[it] ?: 0) }
            }
        }
        val arriving = kept.filter { each ->
            (each.fielded.arrives as? Arrives.Bloodied)?.monster in left
        }
        if (breaking.isEmpty() && arriving.isEmpty()) return kept.map { it.fielded }
        breaking.forEach { found.notPlayed += NotPlayedYet(it.at, "a break on a monster left out") }
        (arriving - breaking.toSet()).forEach { found.notPlayed += NotPlayedYet(it.at, "an arrival on a monster left out") }
        val waiting = (breaking + arriving).toSet()
        left = left + waiting.map { it.fielded.monster }
        kept = kept - waiting
    }
}

private const val UNNUMBERED = "unnumbered"

private const val COUNT = "count"

/**
 * When a monster arrives: in a round, 2 or later, as `{ round: N }`, as an Initiative count comes up in it, as
 * `{ round: N, count: C }`, or once a creature of a monster is Bloodied, as `{ bloodied: <monster id> }`.
 */
private val arrival: Reads<Arrives> = Keys.map {
    val round = optional("round", Values.whole(least = 2))
    val count = optional(COUNT, Values.whole())
    val bloodied = optional(BLOODIED, Values.contentId)
    when {
        has("round") == has(BLOODIED) || (has(COUNT) && !has("round")) -> refuseWhole(Problem.InvalidInput)
        round != null && count != null -> Arrives.Count(round, count)
        round != null && !has(COUNT) -> Arrives.Round(round)
        bloodied != null -> Arrives.Bloodied(bloodied)
        else -> null
    }
}

// How many of a line falling wins the fight, as `{ falls: N }`, 1 or more.
private val falling: Reads<Int> = Keys.map { required("falls", Values.whole(least = 1)) }

/**
 * When a monster gives up: `bloodied`, or a map of one of `bloodied: true`, `hp: N`, at N Hit Points or fewer, 1 or
 * more, `falls: <monster id>`, or a list of them, with a `count`, 1 unless written, once so many creatures of each of
 * them are down, and `destroyed: <object id>`, or a list of them, each once, with a `count`, 1 unless written and no
 * more than are listed, once so many of them are destroyed, each with `group: true` when any of its line meeting it
 * gives up the whole line; `unnumbered`, at no point written, is told under the [key] it is written at.
 */
private fun breaking(key: String): Reads<Break> = { value, at, found ->
    when (value) {
        is Yaml.Text -> when (value.text) {
            BLOODIED -> Break.Bloodied()
            UNNUMBERED -> null.also { found.notPlayed += NotPlayedYet(at, "$key $UNNUMBERED") }
            else -> null.also { found.flaws += Flaw(at, Problem.NotOneOf(listOf(BLOODIED, UNNUMBERED))) }
        }
        is Yaml.Mapping -> Keys.map {
            val bloodied = optional(BLOODIED, Values.trueOrFalse)
            val hp = optional("hp", Values.whole(least = 1))
            val falls = optional("falls", fallen)
            val destroyed = optional(DESTROYED, broken)
            val count = optional("count", Values.whole(least = 1))
            val group = optional("group", Values.trueOrFalse) ?: false
            when {
                listOf(has(BLOODIED), has("hp"), has("falls"), has(DESTROYED)).count { it } != 1 ->
                    refuseWhole(Problem.InvalidInput)
                has("count") && !has("falls") && !has(DESTROYED) -> refuse("count", Problem.InvalidInput)
                destroyed != null && count != null && count > destroyed.size -> refuse("count", Problem.TooBig(destroyed.size))
                bloodied == false -> refuse(BLOODIED, Problem.InvalidInput)
                bloodied == true -> Break.Bloodied(group)
                hp != null -> Break.AtHp(hp, group)
                falls != null && (count != null || !has("count")) -> Break.Falls(falls, count ?: 1, group)
                destroyed != null && (count != null || !has("count")) -> Break.Destroyed(destroyed, count ?: 1, group)
                else -> null
            }
        }(value, at, found)
        null, is Yaml.Sequence, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
            null.also { found.flaws += Flaw(at, Problem.WrongShape(Shape.Map, value?.shape ?: Shape.Absent)) }
    }
}

private const val BLOODIED = "bloodied"
private const val DESTROYED = "destroyed"

// The monsters a break waits on the fall of: one id, or a list of one or more.
private val fallen: Reads<List<ContentId>> = { value, at, found ->
    if (value is Yaml.Sequence) Values.list(Values.contentId, atLeastOne = true)(value, at, found) else Values.contentId(value, at, found)?.let(::listOf)
}

// The objects a break waits on the destruction of: one id, or a list of one or more, each once.
private val broken: Reads<List<MapObject.Id>> = { value, at, found ->
    val ids = if (value is Yaml.Sequence) {
        Values.list(Values.words, atLeastOne = true)(value, at, found)
    } else {
        Values.words(value, at, found)?.let(::listOf)
    }
    when {
        ids == null -> null
        ids.distinct().size != ids.size -> null.also { found.flaws += Flaw(at, Problem.InvalidInput) }
        else -> ids.map(MapObject::Id)
    }
}

// Whose lair the fight is fought in, if anyone's: true for its one legendary creature, a monster's id, or false for
// no one's.
private class LairRead(val lair: DndEncounter.Lair?)

private val lairOf: Reads<LairRead> = { value, at, found ->
    if (value is Yaml.TrueOrFalse) {
        LairRead(DndEncounter.Lair.OfItsLegend.takeIf { value.value })
    } else {
        Values.contentId(value, at, found)?.let { LairRead(DndEncounter.Lair.Of(it)) }
    }
}

// A way the fight is fought, as in sunlight: written only as true.
private val onlyTrue: Reads<Boolean> = { value, at, found ->
    when (Values.trueOrFalse(value, at, found)) {
        true -> true
        false -> null.also { found.flaws += Flaw(at, Problem.InvalidInput) }
        null -> null
    }
}

private fun encounterOf(written: Written, found: Found): DndEncounter? =
    when (val result = DndEncounter.of(written.id, written.monsters, written.map, written.loot, written.sunlight, written.underwater, written.lair, written.apart)) {
        is DndEncounter.Result.Built -> result.encounter
        is DndEncounter.Result.Refused -> null.also { found.flaws += result.findings.map(::flawOf) }
    }

private fun flawOf(finding: DndEncounter.Finding): Flaw = when (finding) {
    DndEncounter.Finding.NoMonsters -> Flaw("monsters", Problem.TooFew(1))
    is DndEncounter.Finding.NameFieldedTwice -> Flaw("monsters", Problem.InvalidInput)
    is DndEncounter.Finding.TooFewStarts ->
        Flaw("battlemap.monsters", Problem.TooFew(finding.monsters.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()))
    is DndEncounter.Finding.FallsBeyondFielded -> Flaw("monsters", Problem.InvalidInput)
    is DndEncounter.Finding.WatchesUnfielded -> Flaw("monsters", Problem.InvalidInput)
    is DndEncounter.Finding.DestroyedBeyondMap -> Flaw("monsters", Problem.InvalidInput)
    is DndEncounter.Finding.LairUnfielded -> Flaw("lair", Problem.InvalidInput)
}
