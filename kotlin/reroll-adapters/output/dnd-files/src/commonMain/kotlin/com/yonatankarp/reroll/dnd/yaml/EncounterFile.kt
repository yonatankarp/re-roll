package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.encounter.Break
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap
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
        val monsters = required("monsters", Values.list(fielded, atLeastOne = true))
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
    val map: Battlemap?,
    val loot: DndEncounter.Loot?,
)

// shortcut: these keys are read and kept but the fight does not play them yet, so each is told where it is written;
// each piece of #348 that plays one takes it off.
private val NOT_PLAYED_YET = listOf("arrives")

/**
 * So many of one monster, by its id: 1 unless written, there from the start unless it `arrives` in a round, 2 or later,
 * and with what makes it flee or surrender and how many of it falling wins the fight, 1 to all of them. One that
 * arrives `later`, in no round written, or flees `unnumbered`, at no point written, is told and left out of the fight,
 * as it would play stronger fielded.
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
        NOT_PLAYED_YET.filter(::has).forEach { tellAt(it, it) }
        DndEncounter.Fielded(monster, count, arrives, flees, surrenders, endsFight)
    } else {
        null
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
 * more, and `falls: <monster id>`, or a list of them, with a `count`, 1 unless written, once so many creatures of
 * each of them are down, each with `group: true` when any of its line meeting it gives up the whole line; the
 * [unwritten] word, at no point written, is told.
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
            val count = optional("count", Values.whole(least = 1))
            val group = optional("group", Values.trueOrFalse) ?: false
            when {
                listOf(has(BLOODIED), has("hp"), has("falls")).count { it } != 1 -> refuseWhole(Problem.InvalidInput)
                has("count") && !has("falls") -> refuse("count", Problem.InvalidInput)
                bloodied == false -> refuse(BLOODIED, Problem.InvalidInput)
                bloodied == true -> Break.Bloodied(group)
                hp != null -> Break.AtHp(hp, group)
                falls != null && (count != null || !has("count")) -> Break.Falls(falls, count ?: 1, group)
                else -> null
            }
        }(value, at, found)
        null, is Yaml.Sequence, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
            null.also { found.flaws += Flaw(at, Problem.WrongShape(Shape.Map, value?.shape ?: Shape.Absent)) }
    }
}

private const val BLOODIED = "bloodied"

// The monsters a break waits on the fall of: one id, or a list of one or more.
private val fallen: Reads<List<ContentId>> = { value, at, found ->
    if (value is Yaml.Sequence) Values.list(Values.contentId, atLeastOne = true)(value, at, found) else Values.contentId(value, at, found)?.let(::listOf)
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
    when (val result = DndEncounter.of(written.id, written.monsters, written.map, written.loot)) {
        is DndEncounter.Result.Built -> result.encounter
        is DndEncounter.Result.Refused -> null.also { found.flaws += result.findings.map(::flawOf) }
    }

private fun flawOf(finding: DndEncounter.Finding): Flaw = when (finding) {
    DndEncounter.Finding.NoMonsters -> Flaw("monsters", Problem.TooFew(1))
    is DndEncounter.Finding.NameFieldedTwice -> Flaw("monsters", Problem.InvalidInput)
    is DndEncounter.Finding.TooFewStarts ->
        Flaw("battlemap.monsters", Problem.TooFew(finding.monsters.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()))
    is DndEncounter.Finding.FallsBeyondFielded -> Flaw("monsters", Problem.InvalidInput)
}
