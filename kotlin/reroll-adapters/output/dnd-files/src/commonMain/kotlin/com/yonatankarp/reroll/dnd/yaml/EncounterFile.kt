package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.encounter.Break
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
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
 * wins, each monster with what the fight does with it as it goes on ([fielded]). Fought in a lair, it is not played yet and its lair's actions are left off; fought in sunlight, it is told and
 * plays, as sunlight changes rolls only through what a creature has in sunlight (a stat block's sensitivity to it, an
 * activation only in it), which the rules do not play and tell where it is written. Once its keys read well, what the
 * rules find wrong with the encounter as a whole is told at the key it is about.
 */
internal fun readEncounter(encounter: Yaml.Mapping): Decoded<DndEncounter> {
    val found = Found()
    val read = Keys.map {
        val id = required("id", Values.words)?.let(Encounter::Id)
        val map = optional("battlemap", battlemap)
        val lines = required("monsters", Values.list(line, atLeastOne = true))
        val monsters = lines?.let { fieldedOf(it, map?.leftOut.orEmpty(), found) }
        val spoils = optional("loot", loot)
        notPlayedWhenTrue("lair")
        optional("sunlight", sunlight)
        val wellWritten = (map != null || !has("battlemap")) && (spoils != null || !has("loot"))
        if (id != null && monsters != null && wellWritten) Written(id, monsters, map, spoils) else null
    }(encounter, "", found)
    return decoded(read?.let { encounterOf(it, found) }, found)
}

// An encounter's keys as they read, before the rules look at it as a whole.
private class Written(
    val id: Encounter.Id,
    val monsters: List<DndEncounter.Fielded>,
    val map: MapRead?,
    val loot: DndEncounter.Loot?,
)

/**
 * So many of one monster, by its id: 1 unless written, there from the start unless it `arrives` in a round, 2 or later,
 * and with what makes it flee or surrender and how many of it falling wins the fight, 1 to all of them. One that
 * arrives `later`, in no round written, or flees `unnumbered`, at no point written, is told and left out of the fight,
 * as it would play stronger fielded, and so is one whose break waits on its fall ([fieldedOf]).
 */
private val fielded: Reads<DndEncounter.Fielded> = Keys.map {
    val monster = required("monster", Values.contentId)
    val count = optional("count", Values.whole(least = 1)) ?: 1.takeUnless { has("count") }
    val arrives = optional("arrives", arrival)
    val flees = optional("flees", breaking(UNNUMBERED))
    val surrenders = optional("surrenders", breaking(null))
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
 * line left out, or on an object destroyed that is [leftOut] of the map, is itself told and left out, so it never fights
 * on past the point it would give up.
 */
private fun fieldedOf(lines: List<Line>, leftOut: Set<MapObject.Id>, found: Found): List<DndEncounter.Fielded> {
    var left = lines.filterIsInstance<Line.LeftOut>().map { it.monster }.toSet()
    var kept = lines.filterIsInstance<Line.Fielded>()
    val onObjects = kept.filter { each ->
        listOfNotNull(each.fielded.flees, each.fielded.surrenders).filterIsInstance<Break.Destroyed>()
            .any { destroyed -> destroyed.objects.any { it in leftOut } }
    }
    onObjects.forEach { found.notPlayed += NotPlayedYet(it.at, "a break on an object left out") }
    left = left + onObjects.map { it.fielded.monster }
    kept = kept - onObjects.toSet()
    while (true) {
        val counts = kept.groupBy { it.fielded.monster }.mapValues { (_, each) -> each.sumOf { it.fielded.count } }
        val waiting = kept.filter { each ->
            listOfNotNull(each.fielded.flees, each.fielded.surrenders).filterIsInstance<Break.Falls>().any { falls ->
                falls.monsters.any { it in left && falls.count > (counts[it] ?: 0) }
            }
        }
        if (waiting.isEmpty()) return kept.map { it.fielded }
        waiting.forEach { found.notPlayed += NotPlayedYet(it.at, "a break on a monster left out") }
        left = left + waiting.map { it.fielded.monster }
        kept = kept - waiting.toSet()
    }
}

private const val LATER = "later"
private const val UNNUMBERED = "unnumbered"

// The round a monster arrives in, 2 or later, as `{ round: N }`; `later`, in a round not written, is told.
private val arrival: Reads<Int> = { value, at, found ->
    if (value is Yaml.Text && value.text == LATER) {
        null.also { found.notPlayed += NotPlayedYet(at, "arrives $LATER") }
    } else {
        Keys.map { required("round", Values.whole(least = 2)) }(value, at, found)
    }
}

// How many of a line falling wins the fight, as `{ falls: N }`, 1 or more.
private val falling: Reads<Int> = Keys.map { required("falls", Values.whole(least = 1)) }

/**
 * When a monster gives up: `bloodied`, or a map of one of `bloodied: true`, `hp: N`, at N Hit Points or fewer, 1 or
 * more, `falls: <monster id>`, or a list of them, with a `count`, 1 unless written, once so many creatures of each of
 * them are down, and `destroyed: <object id>`, or a list of them, each once, with a `count`, 1 unless written and no
 * more than are listed, once so many of them are destroyed, each with `group: true` when any of its line meeting it
 * gives up the whole line; the [unwritten] word, at no point written, is told.
 */
private fun breaking(unwritten: String?): Reads<Break> = { value, at, found ->
    when (value) {
        is Yaml.Text -> when (value.text) {
            BLOODIED -> Break.Bloodied()
            unwritten -> null.also { found.notPlayed += NotPlayedYet(at, "flees $unwritten") }
            else -> null.also { found.flaws += Flaw(at, Problem.NotOneOf(listOfNotNull(BLOODIED, unwritten))) }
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

// Fought in sunlight: written only as true, which is not played yet and is told.
private val sunlight: Reads<Unit> = { value, at, found ->
    when (Values.trueOrFalse(value, at, found)) {
        true -> null.also { found.notPlayed += NotPlayedYet(at, "sunlight") }
        false -> null.also { found.flaws += Flaw(at, Problem.InvalidInput) }
        null -> null
    }
}

private fun encounterOf(written: Written, found: Found): DndEncounter? =
    when (val result = DndEncounter.of(written.id, written.monsters, written.map?.battlemap, written.loot)) {
        is DndEncounter.Result.Built -> result.encounter
        is DndEncounter.Result.Refused -> null.also { found.flaws += result.findings.map(::flawOf) }
    }

private fun flawOf(finding: DndEncounter.Finding): Flaw = when (finding) {
    DndEncounter.Finding.NoMonsters -> Flaw("monsters", Problem.TooFew(1))
    is DndEncounter.Finding.NameFieldedTwice -> Flaw("monsters", Problem.InvalidInput)
    is DndEncounter.Finding.TooFewStarts ->
        Flaw("battlemap.monsters", Problem.TooFew(finding.monsters.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()))
    is DndEncounter.Finding.FallsBeyondFielded -> Flaw("monsters", Problem.InvalidInput)
    is DndEncounter.Finding.DestroyedBeyondMap -> Flaw("monsters", Problem.InvalidInput)
}
